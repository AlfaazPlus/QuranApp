package com.quranapp.android.utils.translation

import com.quranapp.android.utils.importing.ImportException
import com.quranapp.android.utils.importing.ImportFailure

private val versesPattern =
    Regex("^\\d+(?:-\\d+)?(?:,\\d+(?:-\\d+)?)*$")

private const val MAX_MARKUP_LENGTH = 100_000

/**
 * Validates translation markup in commonMain.
 *
 * Supported elements:
 * - <fn index="1">...</fn>
 * - <reference chapter="2" verses="1-5"/>
 *
 * This is a lightweight markup validator, not a general-purpose XML parser.
 */
fun requireValidTranslationMarkup(
    text: String,
    chapterNo: Int,
    verseNo: Int,
    field: String,
) {
    val issue = markupIssue(text) ?: return

    throw ImportException(
        ImportFailure.INVALID,
        "Chapter $chapterNo verse $verseNo, $field: $issue",
    )
}

private fun markupIssue(text: String): String? {
    if (!containsMarkup(text)) return null

    return try {
        MarkupValidator(text).validate()
    } catch (error: Exception) {
        error.message ?: error.toString()
    }
}

private fun containsMarkup(text: String): Boolean {
    for (char in text) {
        if (char == '<' || char == '&') return true

        if (char < ' ' && char != '\t' && char != '\n' && char != '\r') {
            return true
        }
    }

    return false
}

private class MarkupValidator(private val text: String) {
    private val stack = mutableListOf<String>()
    private val seenAttributes = HashSet<String>(4)
    private var index = 0

    fun validate(): String? {
        if (text.length > MAX_MARKUP_LENGTH) {
            return "Markup is too large."
        }

        while (index < text.length) {
            when {
                text[index] == '<' -> parseTag()
                else -> parseText()
            }
        }

        if (stack.isNotEmpty()) {
            return "Unclosed tag <${stack.last()}>."
        }

        return null
    }

    private fun parseTag() {
        when {
            startsWith("<!--") -> parseComment()
            startsWith("<![CDATA[") -> parseCdata()
            startsWith("<?") -> parseProcessingInstruction()
            startsWith("</") -> parseClosingTag()
            startsWith("<!") -> fail("Unsupported XML declaration.")
            else -> parseOpeningTag()
        }
    }

    private fun parseOpeningTag() {
        index++ // <

        val name = readName()
        validateTagName(name)

        seenAttributes.clear()
        var selfClosing = false
        var needAttrWhitespace = false
        var fnIndex: String? = null
        var refChapter: String? = null
        var refVerses: String? = null

        while (true) {
            val skippedWhitespace = skipWhitespace()

            when {
                index >= text.length -> fail("Unexpected end of input.")

                text[index] == '>' -> {
                    index++
                    break
                }

                text[index] == '/' -> {
                    index++

                    if (index >= text.length || text[index] != '>') {
                        fail("Expected />.")
                    }

                    index++
                    selfClosing = true
                    break
                }

                else -> {
                    if (needAttrWhitespace && !skippedWhitespace) {
                        fail("Expected whitespace between attributes in <$name>.")
                    }

                    val attributeName = readName()
                    if (!seenAttributes.add(attributeName)) {
                        fail("Duplicate attribute \"$attributeName\" on <$name>.")
                    }

                    val value = parseAttribute(attributeName)
                    needAttrWhitespace = true

                    when (name) {
                        "fn" -> if (attributeName == "index") fnIndex = value
                        "reference" -> when (attributeName) {
                            "chapter" -> refChapter = value
                            "verses" -> refVerses = value
                        }
                    }
                }
            }
        }

        when (name) {
            "fn" -> validateFn(fnIndex)
            "reference" -> validateReference(refChapter, refVerses)
        }

        if (!selfClosing) {
            stack.add(name)
        }
    }

    private fun parseAttribute(attributeName: String): String {
        skipWhitespace()

        if (index >= text.length || text[index] != '=') {
            fail("Attribute \"$attributeName\" must have a value.")
        }

        index++
        skipWhitespace()

        if (index >= text.length) {
            fail("Missing value for attribute \"$attributeName\".")
        }

        val quote = text[index]

        if (quote != '"' && quote != '\'') {
            fail("Attribute \"$attributeName\" must use quoted values.")
        }

        index++

        val start = index

        while (index < text.length && text[index] != quote) {
            if (text[index] == '<') {
                fail("Unexpected < in attribute \"$attributeName\".")
            }

            index++
        }

        if (index >= text.length) {
            fail("Unterminated attribute \"$attributeName\".")
        }

        val value = text.substring(start, index)
        index++ // closing quote

        return validateAndDecodeEntities(value)
    }

    private fun parseClosingTag() {
        index += 2 // </

        val name = readName()
        skipWhitespace()

        if (index >= text.length || text[index] != '>') {
            fail("Expected >.")
        }

        index++

        if (stack.isEmpty()) {
            fail("Unexpected closing tag </$name>.")
        }

        val expected = stack.removeAt(stack.lastIndex)

        if (expected != name) {
            fail("Expected </$expected> but found </$name>.")
        }
    }

    private fun parseText() {
        val start = index

        while (index < text.length && text[index] != '<') {
            val char = text[index]

            if (char < ' ' && char != '\t' && char != '\n' && char != '\r') {
                fail("Invalid XML character.")
            }

            index++
        }

        validateEntities(text.substring(start, index))
    }

    private fun parseComment() {
        index += 4 // <!--

        val end = text.indexOf("-->", index)

        if (end == -1) {
            fail("Unterminated comment.")
        }

        val comment = text.substring(index, end)

        if ("--" in comment) {
            fail("Invalid comment.")
        }

        index = end + 3
    }

    private fun parseCdata() {
        index += 9 // <![CDATA[

        val end = text.indexOf("]]>", index)

        if (end == -1) {
            fail("Unterminated CDATA section.")
        }

        index = end + 3
    }

    private fun parseProcessingInstruction() {
        index += 2 // <?

        val end = text.indexOf("?>", index)

        if (end == -1) {
            fail("Unterminated processing instruction.")
        }

        index = end + 2
    }

    private fun validateTagName(name: String) {
        if (name != "fn" && name != "reference") {
            fail("Unsupported tag <$name>. Only <fn> and <reference> are allowed.")
        }
    }

    private fun validateFn(indexAttr: String?) {
        if (indexAttr == null) {
            fail("<fn> is missing index.")
        }

        val parsed = indexAttr.trim().toIntOrNull()
        if (parsed == null || parsed <= 0) {
            fail("<fn> index must be a positive integer.")
        }
    }

    private fun validateReference(chapterAttr: String?, versesAttr: String?) {
        if (chapterAttr == null) {
            fail("<reference> is missing chapter.")
        }

        val parsed = chapterAttr.trim().toIntOrNull()
        if (parsed == null || parsed <= 0) {
            fail("<reference> chapter must be a positive integer.")
        }

        if (!versesAttr.isNullOrEmpty() && !versesPattern.matches(versesAttr)) {
            fail("<reference> verses \"$versesAttr\" is not a valid range. Use \"12\", \"12-15\", or \"12,15,18-20\".")
        }
    }

    private fun readName(): String {
        val start = index

        while (index < text.length) {
            val char = text[index]

            if (
                char.isLetterOrDigit() ||
                char == '_' ||
                char == '-' ||
                char == ':' ||
                char == '.'
            ) {
                index++
            } else {
                break
            }
        }

        if (start == index) {
            fail("Expected a tag or attribute name.")
        }

        return text.substring(start, index)
    }

    private fun skipWhitespace(): Boolean {
        val start = index
        while (index < text.length && text[index].isWhitespace()) {
            index++
        }
        return index > start
    }

    private fun validateEntities(value: String) {
        if ('&' !in value) return
        processEntities(value, decode = false)
    }

    private fun validateAndDecodeEntities(value: String): String {
        if ('&' !in value) return value
        return processEntities(value, decode = true)
    }

    private fun processEntities(value: String, decode: Boolean): String {
        val out = if (decode) StringBuilder(value.length) else null
        var i = 0

        while (i < value.length) {
            val ch = value[i]
            if (ch != '&') {
                out?.append(ch)
                i++
                continue
            }

            val end = value.indexOf(';', i + 1)

            if (end == -1) {
                fail("Unterminated entity.")
            }

            val entity = value.substring(i + 1, end)

            when {
                entity == "amp" -> out?.append('&')
                entity == "lt" -> out?.append('<')
                entity == "gt" -> out?.append('>')
                entity == "apos" -> out?.append('\'')
                entity == "quot" -> out?.append('"')

                entity.startsWith("#x") -> {
                    if (!isAsciiHexDigits(entity, start = 2)) {
                        fail("Invalid numeric entity.")
                    }

                    val code = entity.substring(2).toIntOrNull(16)
                        ?: fail("Invalid numeric entity.")

                    validateXmlCodePoint(code)
                    if (out != null) appendCodePoint(out, code)
                }

                entity.startsWith("#") -> {
                    if (!isAsciiDigits(entity, start = 1)) {
                        fail("Invalid numeric entity.")
                    }

                    val code = entity.substring(1).toIntOrNull()
                        ?: fail("Invalid numeric entity.")

                    validateXmlCodePoint(code)
                    if (out != null) appendCodePoint(out, code)
                }

                else -> fail("Unknown entity &$entity;.")
            }

            i = end + 1
        }

        return out?.toString() ?: value
    }

    private fun isAsciiDigits(value: String, start: Int): Boolean {
        if (start >= value.length) return false
        for (i in start until value.length) {
            if (value[i] !in '0'..'9') return false
        }
        return true
    }

    private fun isAsciiHexDigits(value: String, start: Int): Boolean {
        if (start >= value.length) return false
        for (i in start until value.length) {
            val c = value[i]
            val isHex = c in '0'..'9' || c in 'a'..'f' || c in 'A'..'F'
            if (!isHex) return false
        }
        return true
    }

    private fun appendCodePoint(out: StringBuilder, code: Int) {
        if (code <= 0xFFFF) {
            out.append(code.toChar())
        } else {
            val adjusted = code - 0x10000
            out.append((0xD800 + (adjusted shr 10)).toChar())
            out.append((0xDC00 + (adjusted and 0x3FF)).toChar())
        }
    }

    private fun validateXmlCodePoint(code: Int) {
        val valid = code == 0x9 ||
                code == 0xA ||
                code == 0xD ||
                code in 0x20..0xD7FF ||
                code in 0xE000..0xFFFD ||
                code in 0x10000..0x10FFFF

        if (!valid) {
            fail("Invalid XML character reference.")
        }
    }

    private fun startsWith(value: String): Boolean =
        text.startsWith(value, index)

    private fun fail(message: String): Nothing =
        throw IllegalArgumentException(message)
}
