package com.quranapp.android.utils.miscellenous

const val DASH: String = "–"
const val VERTICAL_BAR: String = "│"
const val HYPHEN: String = "—"

fun Char.isRTL(): Boolean {
    return when (directionality) {
        CharDirectionality.RIGHT_TO_LEFT,
        CharDirectionality.RIGHT_TO_LEFT_ARABIC,
        CharDirectionality.RIGHT_TO_LEFT_EMBEDDING,
        CharDirectionality.RIGHT_TO_LEFT_OVERRIDE -> true

        else -> false
    }
}


private val HTML_TAG_REGEX = Regex("<.*?>(.*?)<.*?>")
private val LANG_SEPARATORS = charArrayOf('_', '-')
private val RTL_LANG_CODES = setOf(
    "ar",
    "fa",
    "ur",
    "ps",
    "sd",
    "ug",
    "dv",
    "he",
    "yi",
    "ku",
    "syr",
    "az-arab",
    "ckb",
)

fun String.isRtlLanguageCode(): Boolean {
    if (isEmpty()) {
        return false
    }

    val sepIndex = indexOfAny(LANG_SEPARATORS)
    val code = if (sepIndex == -1) this else substring(0, sepIndex)
    if (code.isEmpty()) {
        return false
    }

    return code.lowercase() in RTL_LANG_CODES
}

fun String.stripHtmlTags(preserveContent: Boolean): String {
    return replace(HTML_TAG_REGEX, if (preserveContent) "$1" else "")
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unitIndex = 0

    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }

    if (unitIndex == 0) return "$bytes B"
    val roundedTenths = kotlin.math.round(value * 10.0).toLong()
    val whole = roundedTenths / 10L
    val frac = roundedTenths % 10L

    return if (frac == 0L) "$whole ${units[unitIndex]}" else "$whole.$frac ${units[unitIndex]}"
}

fun String.htmlToPlainText(): String {
    if (isEmpty()) return ""

    val out = StringBuilder(length)
    var i = 0
    while (i < length) {
        val c = this[i]
        when {
            c == '<' -> {
                val close = indexOf('>', i + 1)
                if (close == -1) {
                    out.append(c)
                    i++
                } else {
                    val tag = substring(i + 1, close).trim().lowercase()
                    when {
                        tag == "br" || tag == "br/" || tag.startsWith("br ") -> out.append('\n')
                        tag == "/p" || tag == "/div" || tag == "/li" -> out.append('\n')
                    }
                    i = close + 1
                }
            }

            c == '&' -> {
                val semi = indexOf(';', i + 1)
                if (semi != -1 && semi - i <= 12) {
                    val decoded = decodeHtmlEntity(substring(i + 1, semi))
                    if (decoded != null) {
                        out.append(decoded)
                        i = semi + 1
                    } else {
                        out.append(c)
                        i++
                    }
                } else {
                    out.append(c)
                    i++
                }
            }

            else -> {
                out.append(c)
                i++
            }
        }
    }

    return out.toString()
}

private fun decodeHtmlEntity(entity: String): String? = when (entity) {
    "amp" -> "&"
    "lt" -> "<"
    "gt" -> ">"
    "quot" -> "\""
    "apos" -> "'"
    "nbsp" -> "\u00A0"
    "ndash" -> "–"
    "mdash" -> "—"
    "hellip" -> "…"
    else -> if (entity.startsWith("#")) {
        val code = if (entity.startsWith("#x") || entity.startsWith("#X")) {
            entity.substring(2).toIntOrNull(16)
        } else {
            entity.substring(1).toIntOrNull()
        }
        code?.takeIf { it in 0..Char.MAX_VALUE.code }?.toChar()?.toString()
    } else {
        null
    }
}
