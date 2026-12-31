package com.quranapp.android.learn

/** One spoken part. [names] is what a learner says while spelling, [sound] is the result. */
data class Syllable(val arabic: String, val names: Txt, val sound: Txt, val hue: Hue)

/**
 * Spells a vowelled word the way a qaida teacher does: letter names, mark name, then the sound.
 * For example "বা যবর বা". The sounds in Latin and Bangla letters are approximate reading aids.
 */
object Speller {
    private class Letter(val name: Txt, val en: String, val bn: String)
    private class Cluster(val text: String) {
        val base = text[0]
        fun has(c: Char) = c in text
        val shadda get() = has('\u0651')
        val sukun get() = has('\u0652')
        val vowel: Char? get() = text.firstOrNull { it in VOWELS }
        val bare get() = !shadda && !sukun && vowel == null
    }

    private const val VOWELS = "\u064B\u064C\u064D\u064E\u064F\u0650\u0656\u0657\u0670"

    private fun l(en: String, bn: String, soundEn: String, soundBn: String) = Letter(Txt(en, bn), soundEn, soundBn)
    private val hamzah = l("hamzah", "হামযা", "", "")
    private val letters = mapOf(
        'ا' to l("alif", "আলিফ", "", ""), 'أ' to hamzah, 'إ' to hamzah, 'ء' to hamzah, 'ؤ' to hamzah, 'ئ' to hamzah, 'آ' to hamzah,
        'ب' to l("bā", "বা", "b", "ব"), 'ت' to l("tā", "তা", "t", "ত"), 'ث' to l("thā", "ছা", "th", "ছ"),
        'ج' to l("jīm", "জীম", "j", "জ"), 'ح' to l("ḥā", "বড় হা", "ḥ", "হ"), 'خ' to l("khā", "খা", "kh", "খ"),
        'د' to l("dāl", "দাল", "d", "দ"), 'ذ' to l("dhāl", "যাল", "dh", "য"), 'ر' to l("rā", "রা", "r", "র"),
        'ز' to l("zāy", "যায়", "z", "য"), 'س' to l("sīn", "সীন", "s", "স"), 'ش' to l("shīn", "শীন", "sh", "শ"),
        'ص' to l("ṣād", "সোয়াদ", "ṣ", "স"), 'ض' to l("ḍād", "দোয়াদ", "ḍ", "দ"), 'ط' to l("ṭā", "ত্বোয়া", "ṭ", "ত্ব"),
        'ظ' to l("ẓā", "যোয়া", "ẓ", "য"), 'ع' to l("ʿayn", "আইন", "ʿ", ""), 'غ' to l("ghayn", "গাইন", "gh", "গ"),
        'ف' to l("fā", "ফা", "f", "ফ"), 'ق' to l("qāf", "ক্বাফ", "q", "ক্ব"), 'ك' to l("kāf", "কাফ", "k", "ক"),
        'ل' to l("lām", "লাম", "l", "ল"), 'م' to l("mīm", "মীম", "m", "ম"), 'ن' to l("nūn", "নূন", "n", "ন"),
        'ه' to l("hā", "ছোট হা", "h", "হ"), 'ة' to l("round tā", "গোল তা", "t", "ত"), 'و' to l("wāw", "ওয়াও", "w", "ওয়"),
        'ي' to l("yā", "ইয়া", "y", "ইয়"), 'ى' to l("alif", "আলিফ", "", ""),
    )

    private fun start(base: Char, vowel: Char, bn: Boolean): String {
        val sound = letters.getValue(base)
        if (!bn) return sound.en + when (vowel) { 'a' -> "a"; 'i' -> "i"; else -> "u" }
        if (sound.bn.isEmpty()) return when (vowel) { 'a' -> "আ"; 'i' -> "ই"; else -> "উ" }
        return sound.bn + when (vowel) { 'a' -> "া"; 'i' -> "ি"; else -> "ু" }
    }

    private fun close(base: Char, bn: Boolean): String {
        val sound = letters.getValue(base)
        if (!bn) return sound.en.ifEmpty { "ʾ" }
        return if (sound.bn.isEmpty()) "’" else sound.bn + "্"
    }

    /** Avoids a doubled ই when yā closes a sound that already ends in ই. */
    private fun closeAfter(vowel: Char, base: Char) = if (vowel == 'i' && base == 'ي') "য়্" else close(base, true)

    private fun lengthen(short: String, bn: Boolean) =
        if (bn) "$short–" else short.dropLast(1) + when (short.last()) { 'a' -> "ā"; 'i' -> "ī"; else -> "ū" }

    /** Null when the text has something this simple method does not cover. */
    fun spell(word: String): List<Syllable>? {
        val parts = mutableListOf<Cluster>()
        var i = 0
        while (i < word.length) {
            if (word[i] !in letters) return null
            var end = i + 1
            while (end < word.length && word[end] !in letters) end++
            parts += Cluster(word.substring(i, end))
            i = end
        }
        val out = mutableListOf<Syllable>()
        i = 0
        while (i < parts.size) {
            val c = parts[i]
            val mark = c.vowel ?: return null
            val v = when (mark) { '\u064B', '\u064E', '\u0670' -> 'a'; '\u064D', '\u0650', '\u0656' -> 'i'; else -> 'u' }
            val hue = when (v) { 'a' -> Hue.FATHA; 'i' -> Hue.KASRA; else -> Hue.DAMMA }
            val markName = when (mark) {
                '\u064E' -> if (c.has('\u0670')) Txt("standing zabar", "খাড়া যবর") else Txt("zabar", "যবর")
                '\u0650' -> Txt("zer", "যের")
                '\u064F' -> Txt("pesh", "পেশ")
                '\u064B' -> Txt("two zabar", "দুই যবর")
                '\u064D' -> Txt("two zer", "দুই যের")
                '\u064C' -> Txt("two pesh", "দুই পেশ")
                '\u0670' -> Txt("standing zabar", "খাড়া যবর")
                '\u0656' -> Txt("standing zer", "খাড়া যের")
                else -> Txt("reversed pesh", "উল্টা পেশ")
            }
            var en = start(c.base, v, false)
            var bn = start(c.base, v, true)
            val used = mutableListOf(c)
            var next = parts.getOrNull(i + 1)
            fun take() { used += next!!; i++; next = parts.getOrNull(i + 1) }

            if (mark in "\u064B\u064C\u064D") {
                en += "n"; bn += "ন্"
                if (mark == '\u064B' && next?.bare == true && next!!.base in "اى") {
                    // The alif after two zabar is only a seat, so it is not named.
                    val seat = next!!.text
                    i++
                    out += Syllable(c.text + seat, names(listOf(c), markName), Txt(en, bn), hue)
                    i++
                    continue
                }
            } else {
                val standing = c.has('\u0670') || mark in "\u0656\u0657"
                val n = next
                if (standing) { en = lengthen(en, false); bn = lengthen(bn, true) }
                else if (n != null && n.vowel == null && !n.shadda &&
                    (v == 'a' && n.base in "اىآ" || v == 'i' && n.base == 'ي' || v == 'u' && n.base == 'و')) {
                    en = lengthen(en, false); bn = lengthen(bn, true); take()
                } else if (n != null && n.sukun && v == 'a' && n.base in "وي") {
                    en += if (n.base == 'و') "w" else "y"; bn += if (n.base == 'و') "ও" else "ই"; take()
                }
                val after = next
                if (after != null && after.sukun && used.size == 1 && !standing) {
                    en += close(after.base, false); bn += closeAfter(v, after.base); take()
                } else if (after != null && after.shadda) {
                    en += close(after.base, false); bn += closeAfter(v, after.base)
                    out += Syllable(used.joinToString("") { it.text }, names(used + after, markName), Txt(en, bn), hue)
                    i++
                    continue
                }
            }
            out += Syllable(used.joinToString("") { it.text }, names(used, markName), Txt(en, bn), hue)
            i++
        }
        return out
    }

    fun sound(word: String): Txt? = spell(word)?.let { all ->
        Txt(all.joinToString("-") { it.sound.en }, all.joinToString(" ") { it.sound.bn })
    }

    private fun names(used: List<Cluster>, mark: Txt) = Txt(
        (used.map { letters.getValue(it.base).name.en } + mark.en).joinToString(" "),
        (used.map { letters.getValue(it.base).name.bn } + mark.bn).joinToString(" "),
    )
}
