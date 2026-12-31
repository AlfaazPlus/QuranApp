package com.quranapp.android.learn.content

import com.quranapp.android.learn.*

/** One tajweed color: what to look for, what to do, and real words that show it. */
data class RuleInfo(val hue: Hue, val title: Txt, val see: Txt, val doThis: Txt, val examples: List<Example>)

private val tjVowelBeforeShaddah = Regex("([\u064B-\u0650])\u0651")

/** Matches the word data exactly: shaddah before its vowel, and alif + maddah as two characters. */
private fun tjN(ar: String) =
    tjVowelBeforeShaddah.replace(ar.replace("\u0622", "\u0627\u0653")) { "\u0651" + it.groupValues[1] }

private fun tjSpans(spans: List<Span>) = spans.map { it.copy(text = tjN(it.text)) }

// Compact builders. English always comes before Bangla.

private fun tjE(ar: String, word: String?, en: String, bn: String, vararg spans: Span) =
    Example(tjN(ar), Txt(en, bn), tjSpans(spans.toList()), word)

private fun tjO(en: String, bn: String, whyEn: String, whyBn: String) = Option(Txt(en, bn), Txt(whyEn, whyBn))

/** An Arabic option, shown the same in both languages. */
private fun tjA(ar: String, whyEn: String, whyBn: String) = Option(Txt(tjN(ar), tjN(ar)), Txt(whyEn, whyBn))

private fun tjTeach(
    titleEn: String, titleBn: String, bodyEn: String, bodyBn: String,
    ar: String? = null, word: String? = null, spans: List<Span> = emptyList(),
    examples: List<Example> = emptyList(), place: Place? = null,
): Step = Teach(Txt(titleEn, titleBn), Txt(bodyEn, bodyBn), ar?.let(::tjN), tjSpans(spans), word, examples, place)

private fun tjPick(
    en: String, bn: String, correct: Int, options: List<Option>,
    ar: String? = null, word: String? = null, spans: List<Span> = emptyList(),
): Step = Choose(Txt(en, bn), options, correct, ar?.let(::tjN), tjSpans(spans), word)

private fun tjListen(correct: Int, whyEn: String, whyBn: String, vararg options: Example): Step =
    Listen(options.toList(), correct, Txt(whyEn, whyBn))

private fun tjMatch(en: String, bn: String, vararg pairs: Example): Step = Match(Txt(en, bn), pairs.toList())

private fun tjTap(en: String, bn: String, ar: String, whyEn: String, whyBn: String, vararg targets: Span): Step =
    Tap(Txt(en, bn), tjN(ar), tjSpans(targets.toList()), Txt(whyEn, whyBn))

private fun tjBuild(whyEn: String, whyBn: String, vararg parts: String): Step =
    Build(Txt("Put the words in reading order.", "শব্দগুলো পড়ার ক্রমে সাজান।"), parts.map(::tjN), Txt(whyEn, whyBn))

private fun tjSpeak(ar: String, word: String?, en: String, bn: String, vararg spans: Span): Step =
    Speak(tjN(ar), Txt(en, bn), word, tjSpans(spans.toList()))

private fun tjLesson(id: String, en: String, bn: String, goalEn: String, goalBn: String, vararg steps: Step) =
    Lesson(id, Txt(en, bn), Txt(goalEn, goalBn), steps.toList())

// The color key

val ruleTable: List<RuleInfo> by lazy { tjSoundRules() + tjLengthRules() }

private fun tjSoundRules() = listOf(
    RuleInfo(
        Hue.GHUNNAH, Txt("Ghunnah", "গুন্নাহ"),
        Txt("Nūn or mīm with a shaddah: نّ مّ", "শাদ্দাযুক্ত নূন বা মীম: نّ مّ"),
        Txt("Hold the sound in your nose for 2 counts.", "ধ্বনিটি নাকে ২ হরকত ধরে রাখুন।"),
        listOf(
            tjE("إِنَّ", "103:2:1", "Hold n: inn-na", "ন ধরে রাখুন: ইন্না", Span("نَّ", Hue.GHUNNAH)),
            tjE("ثُمَّ", "102:4:1", "Hold m: thumm-ma", "ম ধরে রাখুন: ছুম্মা", Span("مَّ", Hue.GHUNNAH)),
        ),
    ),
    RuleInfo(
        Hue.IKHFA, Txt("Ikhfāʾ", "ইখফা"),
        Txt("Vowel-free nūn or tanwīn before one of 15 letters, such as ت س ك. Also vowel-free mīm before ب.", "নূন সাকিন বা তানবীনের পরে ১৫টি হরফের একটি, যেমন ت س ك। মীম সাকিনের পরে ب এলেও।"),
        Txt("Do not press the n shut. Hum through the nose for 2 counts, then say the next letter.", "জিহ্বা চেপে নূন বন্ধ করবেন না। নাকে ২ হরকত গুন্নাহ করে পরের হরফ পড়ুন।"),
        listOf(
            tjE("عَنكَ", "94:2:2", "Hidden n before kāf", "কাফের আগে নূন গোপন", Span("ن", Hue.IKHFA)),
            tjE("أَنتَ", "88:21:3", "Hidden n before tāʾ", "তা-এর আগে নূন গোপন", Span("ن", Hue.IKHFA)),
            tjE("تَرْمِيهِم بِحِجَارَةٍ", null, "Hidden m before bāʾ", "বা-এর আগে মীম গোপন", Span("م", Hue.IKHFA, 1)),
        ),
    ),
    RuleInfo(
        Hue.IDGHAM, Txt("Idghām", "ইদগাম"),
        Txt("A word ends in vowel-free nūn or tanwīn. The next word starts with ي ن م و ل ر.", "শব্দের শেষে নূন সাকিন বা তানবীন। পরের শব্দের শুরুতে ي ن م و ل ر।"),
        Txt("Skip the n and go into the next letter. Hold in the nose for ي ن م و. Do not hold for ل ر.", "নূন না পড়ে পরের হরফে মিলিয়ে দিন। ي ن م و হলে গুন্নাহ করুন। ل ر হলে গুন্নাহ নেই।"),
        listOf(
            tjE("فَمَن يَعْمَلْ", null, "Merge into y, with ghunnah", "ইয়াতে ইদগাম, গুন্নাহসহ", Span("ن", Hue.IDGHAM), Span("يَ", Hue.IDGHAM)),
            tjE("يَكُن لَّهُۥ", null, "Merge into l, no ghunnah", "লামে ইদগাম, গুন্নাহ ছাড়া", Span("ن", Hue.IDGHAM), Span("لَّ", Hue.IDGHAM)),
        ),
    ),
    RuleInfo(
        Hue.IQLAB, Txt("Iqlāb", "ইকলাব"),
        Txt("Vowel-free nūn or tanwīn before ب. A tiny mīm marks it.", "নূন সাকিন বা তানবীনের পরে ب। ছোট একটি মীম লেখা থাকে।"),
        Txt("Change the n to m. Rest the lips together lightly and hold for 2 counts.", "নূনকে মীম করে পড়ুন। ঠোঁট আলতো মিলিয়ে ২ হরকত গুন্নাহ করুন।"),
        listOf(
            tjE("ٱنۢبَعَثَ", "91:12:2", "n becomes m: imbaʿatha", "ন হয়ে যায় ম: ইম্বাআছা", Span("نۢ", Hue.IQLAB)),
            tjE("مِنۢ بَعْدِ", null, "n becomes m: mim baʿdi", "ন হয়ে যায় ম: মিম বা‘দি", Span("نۢ", Hue.IQLAB)),
        ),
    ),
    RuleInfo(
        Hue.IZHAR, Txt("Iẓhār", "ইযহার"),
        Txt("Vowel-free nūn or tanwīn before a throat letter: ء ه ع ح غ خ.", "নূন সাকিন বা তানবীনের পরে গলার হরফ: ء ه ع ح غ خ।"),
        Txt("Say a short, clear n. Do not hold it.", "নূন স্পষ্ট ও ছোট করে পড়ুন। ধরে রাখবেন না।"),
        listOf(
            tjE("أَنْعَمْتَ", "1:7:3", "Clear n before ʿayn", "আইনের আগে স্পষ্ট নূন", Span("نْ", Hue.IZHAR)),
            tjE("عَنْهُ", "111:2:3", "Clear n before hāʾ", "হা-এর আগে স্পষ্ট নূন", Span("نْ", Hue.IZHAR)),
        ),
    ),
    RuleInfo(
        Hue.QALQALAH, Txt("Qalqalah", "কলকলাহ"),
        Txt("One of ق ط ب ج د with sukūn, or at the end when you stop.", "ق ط ب ج د-এর কোনোটিতে সুকূন, অথবা থামার সময় শেষে।"),
        Txt("Close on the letter, then release it with a small bounce. Add no vowel.", "হরফে বন্ধ করে হালকা প্রতিধ্বনি দিয়ে ছাড়ুন। কোনো স্বর যোগ করবেন না।"),
        listOf(
            tjE("يَجْعَلْ", "105:2:2", "Small bounce on jīm", "জীমে হালকা প্রতিধ্বনি", Span("جْ", Hue.QALQALAH)),
            tjE("يَلِدْ", "112:3:2", "Bounce on dāl", "দালে প্রতিধ্বনি", Span("دْ", Hue.QALQALAH)),
        ),
    ),
)

private fun tjLengthRules() = listOf(
    RuleInfo(
        Hue.MADD_2, Txt("Natural stretch", "মাদে তবয়ি (স্বাভাবিক মাদ)"),
        Txt("Fatḥah then ا, kasrah then ي, ḍammah then و, or a small ٰ. No hamzah or sukūn comes after.", "যবরের পরে ا, যেরের পরে ي, পেশের পরে و, অথবা ছোট ٰ। এর পরে হামযা বা সুকূন নেই।"),
        Txt("Hold the vowel for 2 counts.", "স্বরটি ২ হরকত টানুন।"),
        listOf(
            tjE("فِيهَا", "97:4:4", "Two stretches: fī, hā", "দুটি মাদ: ফী, হা", Span("ي", Hue.MADD_2), Span("ا", Hue.MADD_2)),
            tjE("مَٰلِكِ", "1:4:1", "Small alif: mā", "খাড়া যবর: মা", Span("مَٰ", Hue.MADD_2)),
            tjE("أَعُوذُ", "113:1:2", "Long ū: ʿū", "দীর্ঘ উ", Span("و", Hue.MADD_2)),
        ),
    ),
    RuleInfo(
        Hue.MADD_LONG, Txt("Stretch before hamzah", "হামযার আগের মাদ"),
        Txt("A wave ٓ over the stretch letter, with a hamzah after it.", "মাদের হরফের ওপরে ঢেউ ٓ, আর তার পরে হামযা।"),
        Txt("Hold for 4 or 5 counts. Use the length your teacher uses, and keep it the same.", "৪ বা ৫ হরকত টানুন। শিক্ষক যেটি পড়ান সেটিই সব জায়গায় সমান রাখুন।"),
        listOf(
            tjE("جَآءَ", "110:1:2", "Same word: connected", "একই শব্দে: মুত্তাসিল", Span("آ", Hue.MADD_LONG)),
            tjE("لَآ أَعْبُدُ", null, "Next word: separated", "পরের শব্দে: মুনফাসিল", Span("آ", Hue.MADD_LONG)),
        ),
    ),
    RuleInfo(
        Hue.MADD_6, Txt("Necessary stretch", "মাদে লাযিম"),
        Txt("A wave ٓ, then a letter with shaddah or a fixed sukūn.", "ঢেউ ٓ, তারপর শাদ্দা বা স্থায়ী সুকূনের হরফ।"),
        Txt("Hold for 6 counts, then press into the next letter.", "৬ হরকত টানুন, তারপর পরের হরফে চাপ দিন।"),
        listOf(
            tjE("ٱلضَّآلِّينَ", "1:7:9", "6 counts, then double l", "৬ হরকত, তারপর দ্বিগুণ লাম", Span("آ", Hue.MADD_6)),
            tjE("ٱلطَّآمَّةُ", "79:34:3", "6 counts, then double m", "৬ হরকত, তারপর দ্বিগুণ মীম", Span("آ", Hue.MADD_6)),
        ),
    ),
    RuleInfo(
        Hue.HEAVY, Txt("Heavy sound", "মোটা উচ্চারণ (পোর)"),
        Txt("Rāʾ with fatḥah or ḍammah. The lām of Allah after fatḥah or ḍammah.", "যবর বা পেশযুক্ত রা। যবর বা পেশের পরে আল্লাহ শব্দের লাম।"),
        Txt("Raise the back of the tongue so the sound is full.", "জিহ্বার গোড়া উঁচু করে ভরাট ধ্বনি করুন।"),
        listOf(
            tjE("رَبِّ", "1:2:3", "Heavy rāʾ: it has fatḥah", "মোটা রা: যবর আছে", Span("رَ", Hue.HEAVY)),
            tjE("هُوَ ٱللَّهُ", null, "Heavy lām: fatḥah comes before", "মোটা লাম: আগে যবর", Span("للَّ", Hue.HEAVY)),
        ),
    ),
    RuleInfo(
        Hue.LIGHT, Txt("Light sound", "চিকন উচ্চারণ (বারিক)"),
        Txt("Rāʾ with kasrah. The lām of Allah after kasrah.", "যেরযুক্ত রা। যেরের পরে আল্লাহ শব্দের লাম।"),
        Txt("Keep the tongue low and flat so the sound is thin.", "জিহ্বা নিচু ও সমান রেখে পাতলা ধ্বনি করুন।"),
        listOf(
            tjE("رِحْلَةَ", "106:2:2", "Light rāʾ: it has kasrah", "চিকন রা: যের আছে", Span("رِ", Hue.LIGHT)),
            tjE("بِٱللَّهِ", "85:8:7", "Light lām: kasrah comes before", "চিকন লাম: আগে যের", Span("للَّ", Hue.LIGHT)),
        ),
    ),
    RuleInfo(
        Hue.SILENT, Txt("Written, not read", "লেখা আছে, পড়া হয় না"),
        Txt("The lām of ال before a sun letter. The linking hamzah ٱ when a sound comes before it.", "সূর্য হরফের আগে ال-এর লাম। আগে কোনো ধ্বনি থাকলে হামযাতুল ওয়াসল ٱ।"),
        Txt("Skip it and go to the next sounded letter.", "এটি বাদ দিয়ে পরের উচ্চারিত হরফে যান।"),
        listOf(
            tjE("وَٱلشَّمْسِ", "91:1:1", "Skip ٱ and ل: wash-shamsi", "ٱ ও ل বাদ: ওয়াশ-শামসি", Span("ٱ", Hue.SILENT), Span("ل", Hue.SILENT)),
            tjE("وَٱنْحَرْ", "108:2:3", "Skip ٱ: wan-ḥar", "ٱ বাদ: ওয়ান-হার", Span("ٱ", Hue.SILENT)),
        ),
    ),
)

// Stages

val tajweedStages: List<Stage> by lazy {
    listOf(
        Stage(
            "ghunnah", Txt("Nose sounds: nūn and mīm", "নাকের ধ্বনি: নূন ও মীম"),
            Txt("Know when to hold, hide, merge or say n and m clearly.", "নূন ও মীম কখন ধরে রাখবেন, গোপন করবেন, মেলাবেন বা স্পষ্ট পড়বেন তা শিখুন।"),
            listOf(tjGhunnah1(), tjGhunnah2(), tjGhunnah3(), tjGhunnah4(), tjGhunnah5(), tjGhunnah6(), tjGhunnah7(), tjGhunnah8()),
        ),
        Stage(
            "tajweed", Txt("Bounce, lām and rāʾ", "কলকলাহ, লাম ও রা"),
            Txt("Read bouncing letters, silent letters, and heavy or light sounds.", "প্রতিধ্বনির হরফ, উহ্য হরফ এবং মোটা ও চিকন ধ্বনি পড়ুন।"),
            listOf(tjTajweed1(), tjTajweed2(), tjTajweed3(), tjTajweed4(), tjTajweed5(), tjTajweed6(), tjTajweed7(), tjTajweed8()),
        ),
        Stage(
            "stretch", Txt("Stretching and stopping", "মাদ ও ওয়াকফ"),
            Txt("Count each stretch, then stop correctly at the end.", "প্রতিটি মাদের হরকত গুনুন এবং ঠিকভাবে থামুন।"),
            listOf(tjStretch1(), tjStretch2(), tjStretch3(), tjStretch4(), tjStretch5(), tjStretch6()),
        ),
    )
}

// Stage 1: ghunnah

private fun tjGhunnah1() = tjLesson(
    "ghunnah-1", "The nose sound", "নাকের ধ্বনি", "Hold doubled nūn and mīm for 2 counts.", "শাদ্দাযুক্ত নূন ও মীমে ২ হরকত গুন্নাহ করা।",
    tjTeach(
        "Feel it first", "আগে অনুভব করুন",
        "Close your lips and say “mmm”. Now pinch your nose: the sound stops. That nose sound is ghunnah.",
        "ঠোঁট বন্ধ করে “ম্‌ম্‌ম্‌” বলুন। এবার নাক চেপে ধরুন: ধ্বনি থেমে যায়। নাকের এই ধ্বনিই গুন্নাহ।",
        place = Place.LIPS,
    ),
    tjTeach(
        "Doubled nūn", "শাদ্দাযুক্ত নূন",
        "See the shaddah on nūn. Press the tongue tip to the gum ridge and hold for 2 counts. It sounds like inn-na.",
        "নূনের ওপর শাদ্দা দেখুন। জিহ্বার ডগা ওপরের মাড়িতে লাগিয়ে ২ হরকত ধরে রাখুন। শোনাবে ইন্‌-না।",
        "إِنَّ", "103:2:1", listOf(Span("نَّ", Hue.GHUNNAH)), place = Place.TONGUE_TIP_GUM,
    ),
    tjTeach(
        "Doubled mīm", "শাদ্দাযুক্ত মীম",
        "See the shaddah on mīm. Close your lips and hold for 2 counts. It sounds like thumm-ma.",
        "মীমের ওপর শাদ্দা দেখুন। দুই ঠোঁট মিলিয়ে ২ হরকত ধরে রাখুন। শোনাবে ছুম্‌-মা।",
        "ثُمَّ", "102:4:1", listOf(Span("مَّ", Hue.GHUNNAH)), place = Place.LIPS,
    ),
    tjPick(
        "You hold a sound and pinch your nose. Which result shows ghunnah?", "একটি ধ্বনি ধরে রেখে নাক চাপলেন। কোনটি হলে বুঝবেন এটি গুন্নাহ?", 1,
        listOf(
            tjO("The sound goes on", "ধ্বনি চলতে থাকে", "Then the air leaves through the mouth, so it is not ghunnah.", "তাহলে বাতাস মুখ দিয়ে বের হচ্ছে, তাই এটি গুন্নাহ নয়।"),
            tjO("The sound stops", "ধ্বনি থেমে যায়", "Right. The sound was leaving through the nose.", "ঠিক। ধ্বনিটি নাক দিয়ে বের হচ্ছিল।"),
            tjO("The sound gets louder", "ধ্বনি জোরে হয়", "Loudness is about force. Ghunnah is about the nose.", "জোর মানে চাপ। গুন্নাহ হলো নাকের ধ্বনি।"),
        ),
    ),
    tjTap(
        "Tap both letters you hold in the nose.", "যে দুটি হরফ নাকে ধরে রাখবেন সেগুলোতে চাপ দিন।", "ٱلْجِنَّةِ وَٱلنَّاسِ",
        "Each word has a nūn with shaddah. Hold each one for 2 counts.", "দুটি শব্দেই শাদ্দাযুক্ত নূন আছে। প্রতিটিতে ২ হরকত গুন্নাহ করুন।",
        Span("نَّ", Hue.GHUNNAH), Span("نَّ", Hue.GHUNNAH, 1),
    ),
    tjPick(
        "All three have a shaddah. Which one has ghunnah?", "তিনটিতেই শাদ্দা আছে। কোনটিতে গুন্নাহ হবে?", 2,
        listOf(
            tjA("رَبِّ", "The shaddah is on bāʾ. Bāʾ has no nose sound.", "শাদ্দা বা-এর ওপর। বা-তে নাকের ধ্বনি নেই।"),
            tjA("تَبَّتْ", "This is also a doubled bāʾ. Press the lips, but do not hum.", "এটিও দ্বিগুণ বা। ঠোঁট চাপুন, গুন্নাহ করবেন না।"),
            tjA("عَمَّ", "Right. The shaddah is on mīm, so hold it in the nose.", "ঠিক। শাদ্দা মীমের ওপর, তাই নাকে ধরে রাখুন।"),
        ),
    ),
    tjListen(
        1, "You hear a held n between i and a: inn-na.", "ই ও আ-এর মাঝে ধরে রাখা ন শোনা যায়: ইন্‌-না।",
        tjE("ثُمَّ", "102:4:1", "Held m", "ধরে রাখা ম"),
        tjE("إِنَّ", "103:2:1", "Held n", "ধরে রাখা ন"),
        tjE("تَبَّتْ", "111:1:1", "Doubled b", "দ্বিগুণ ব"),
    ),
    tjMatch(
        "Match each word to what you do.", "প্রতিটি শব্দের সঙ্গে কাজটি মেলান।",
        tjE("ٱلنَّاسِ", "114:1:4", "Hold n for 2 counts", "ন ২ হরকত ধরে রাখি", Span("نَّ", Hue.GHUNNAH)),
        tjE("عَمَّ", "78:1:1", "Hold m for 2 counts", "ম ২ হরকত ধরে রাখি", Span("مَّ", Hue.GHUNNAH)),
        tjE("رَبِّ", "1:2:3", "Double it, no nose sound", "দ্বিগুণ করি, গুন্নাহ নেই"),
    ),
    tjSpeak(
        "ٱلْجِنَّةِ", "114:6:2", "Hold the n for 2 counts, then open into a.", "ন ২ হরকত ধরে রেখে তারপর আ পড়ুন।", Span("نَّ", Hue.GHUNNAH),
    ),
)

private fun tjGhunnah2() = tjLesson(
    "ghunnah-2", "Iẓhār: clear n", "ইযহার: স্পষ্ট নূন", "Say n clearly before the six throat letters.", "গলার ছয় হরফের আগে নূন স্পষ্ট পড়া।",
    tjTeach(
        "Two ways to write n", "ন লেখার দুই উপায়",
        "Nūn with no vowel ends in n: this is nūn sākinah. A doubled vowel mark also ends in n: this is tanwīn. The next letter tells you how to read that n.",
        "স্বর ছাড়া নূনে ন্‌ শোনা যায়: এটি নূন সাকিন। দুই যবর, দুই যের বা দুই পেশেও ন্‌ শোনা যায়: এটি তানবীন। এই ন কীভাবে পড়বেন তা পরের হরফ বলে দেয়।",
        examples = listOf(
            tjE("مِنْ", "96:2:3", "Nūn sākinah: min", "নূন সাকিন: মিন", Span("نْ", Hue.FOCUS)),
            tjE("أَحَدٌ", "112:1:4", "Tanwīn: aḥadun", "তানবীন: আহাদুন", Span("دٌ", Hue.FOCUS)),
        ),
    ),
    tjTeach(
        "Six throat letters", "গলার ছয়টি হরফ",
        "See ء ه ع ح غ خ after the n. Touch the tongue for n and let go at once. It sounds short and clear, with no hum.",
        "ন-এর পরে ء ه ع ح غ خ দেখুন। ন-এর জন্য জিহ্বা লাগিয়ে সঙ্গে সঙ্গে ছাড়ুন। শোনাবে ছোট ও স্পষ্ট, টান ছাড়া।",
        examples = listOf(
            tjE("أَنْعَمْتَ", "1:7:3", "Before ʿayn: an-ʿamta", "আইনের আগে: আন-আমতা", Span("نْ", Hue.IZHAR)),
            tjE("عَنْهُ", "111:2:3", "Before hāʾ: ʿan-hu", "হা-এর আগে: আন-হু", Span("نْ", Hue.IZHAR)),
            tjE("وَٱنْحَرْ", "108:2:3", "Before ḥāʾ: wan-ḥar", "হা (ح)-এর আগে: ওয়ান-হার", Span("نْ", Hue.IZHAR)),
        ),
    ),
    tjTeach(
        "Across two words", "দুই শব্দের মাঝে",
        "The throat letter can start the next word. Say the n clearly, then move on. Look at nūn: here a clear nūn keeps its sukūn mark.",
        "গলার হরফটি পরের শব্দের শুরুতেও থাকতে পারে। ন স্পষ্ট পড়ে এগিয়ে যান। নূন দেখুন: এই লেখায় স্পষ্ট নূনের ওপর সুকূন থাকে।",
        examples = listOf(
            tjE("مِنْ أَهْلِ", null, "Before hamzah: min ahli", "হামযার আগে: মিন আহলি", Span("نْ", Hue.IZHAR)),
            tjE("مَنْ خَفَّتْ", null, "Before khāʾ: man khaffat", "খা-এর আগে: মান খাফফাত", Span("نْ", Hue.IZHAR)),
            tjE("أَجْرٌ غَيْرُ", null, "Tanwīn before ghayn: ajrun ghayru", "গাইনের আগে তানবীন: আজরুন গাইরু", Span("رٌ", Hue.IZHAR)),
        ),
    ),
    tjPick(
        "Which letter makes this n clear?", "কোন হরফের জন্য এখানে ন স্পষ্ট?", 0,
        listOf(
            tjA("ع", "Right. ʿAyn comes straight after the n, and it is a throat letter.", "ঠিক। আইন ন-এর ঠিক পরে, আর এটি গলার হরফ।"),
            tjA("م", "Mīm comes later. Only the letter straight after the n matters.", "মীম আরও পরে। শুধু ন-এর ঠিক পরের হরফ দেখতে হয়।"),
            tjA("أ", "Hamzah is a throat letter, but here it comes before the n.", "হামযা গলার হরফ, কিন্তু এখানে এটি ন-এর আগে।"),
        ),
        "أَنْعَمْتَ", "1:7:3", listOf(Span("نْ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the ending that has a clear n sound.", "যে শেষ অংশে স্পষ্ট ন শোনা যায় সেখানে চাপ দিন।", "سَلَٰمٌ هِيَ",
        "Tanwīn on mīm sounds like mun. Hāʾ follows, so the n is clear: salāmun hiya.", "মীমের তানবীনে মুন শোনা যায়। পরে হা, তাই ন স্পষ্ট: সালামুন হিয়া।",
        Span("مٌ", Hue.IZHAR),
    ),
    tjPick(
        "How do you read the n here?", "এখানে ন কীভাবে পড়বেন?", 1,
        listOf(
            tjO("Hold it for 2 counts", "২ হরকত ধরে রাখি", "Holding is for ghunnah. Khāʾ is a throat letter, so do not hold.", "ধরে রাখা হয় গুন্নাহতে। খা গলার হরফ, তাই ধরে রাখবেন না।"),
            tjO("Short and clear", "ছোট ও স্পষ্ট", "Right. Khāʾ is one of the six throat letters.", "ঠিক। খা গলার ছয় হরফের একটি।"),
            tjO("Skip it", "বাদ দিই", "The n is skipped when it merges. It never merges into khāʾ.", "ইদগামে ন বাদ পড়ে। খা-তে ইদগাম হয় না।"),
        ),
        "مَنْ خَفَّتْ", spans = listOf(Span("نْ", Hue.FOCUS)),
    ),
    tjListen(
        2, "The word starts with mi, and the n is short and clear: min-hum.", "শব্দটি মি দিয়ে শুরু, আর ন ছোট ও স্পষ্ট: মিন-হুম।",
        tjE("عَنْهُ", "111:2:3", "ʿan-hu", "আন-হু"),
        tjE("أَنْعَمْتَ", "1:7:3", "an-ʿamta", "আন-আমতা"),
        tjE("مِنْهُمْ", "85:8:3", "min-hum", "মিন-হুম"),
    ),
    tjMatch(
        "Which throat letter follows the n?", "ন-এর পরে গলার কোন হরফ?",
        tjE("وَٱنْحَرْ", "108:2:3", "Ḥāʾ ح", "হা ح", Span("نْ", Hue.IZHAR)),
        tjE("أَنْعَمْتَ", "1:7:3", "ʿAyn ع", "আইন ع", Span("نْ", Hue.IZHAR)),
        tjE("مِنْهُمْ", "85:8:3", "Hāʾ ه", "হা ه", Span("نْ", Hue.IZHAR)),
    ),
    tjSpeak("أَنْعَمْتَ", "1:7:3", "Keep the n short. Move straight to ʿayn.", "ন ছোট রাখুন। সরাসরি আইনে যান।", Span("نْ", Hue.IZHAR)),
)

private fun tjGhunnah3() = tjLesson(
    "ghunnah-3", "Idghām with ghunnah", "গুন্নাহসহ ইদগাম", "Merge n into ي ن م و and hold.", "নূনকে ي ن م و হরফে মিলিয়ে গুন্নাহ করা।",
    tjTeach(
        "n slides into the next word", "ন পরের শব্দে মিশে যায়",
        "A word ends in n, and the next word starts with ي ن م و. Skip the n and hold the next letter in the nose for 2 counts. It sounds like fa-may-yaʿmal.",
        "শব্দের শেষে ন, পরের শব্দের শুরুতে ي ن م و। ন না পড়ে পরের হরফে ২ হরকত গুন্নাহ করুন। শোনাবে ফামাই-ইয়া‘মাল।",
        "فَمَن يَعْمَلْ", spans = listOf(Span("ن", Hue.IDGHAM), Span("يَ", Hue.IDGHAM)),
    ),
    tjTeach(
        "The same with the others", "বাকি হরফেও একই নিয়ম",
        "Look at the first letter of the second word. Go into it and hold for 2 counts. Tanwīn follows the same rule.",
        "দ্বিতীয় শব্দের প্রথম হরফ দেখুন। তাতে মিলিয়ে ২ হরকত গুন্নাহ করুন। তানবীনেও একই নিয়ম।",
        examples = listOf(
            tjE("مِن نِّعْمَةٍ", null, "Into nūn: min-niʿmah", "নূনে: মিন-নি‘মাহ", Span("ن", Hue.IDGHAM), Span("نِّ", Hue.IDGHAM)),
            tjE("مِن مَّآءٍ", null, "Into mīm: mim-māʾ", "মীমে: মিম-মা", Span("ن", Hue.IDGHAM), Span("مَّ", Hue.IDGHAM)),
            tjE("وَنَفْسٍ وَمَا", null, "Tanwīn into wāw: wa-nafsiw-wamā", "তানবীন থেকে ওয়াও: ওয়া নাফসিউ-ওয়ামা", Span("سٍ", Hue.IDGHAM), Span("وَ", Hue.IDGHAM, 1)),
        ),
    ),
    tjTeach(
        "One word? No merging", "এক শব্দে ইদগাম নেই",
        "Here nūn and yāʾ are inside one word. Say a clear n: ad-dun-yā. The words bunyān, ṣinwān and qinwān also keep a clear n.",
        "এখানে নূন ও ইয়া একই শব্দে। ন স্পষ্ট পড়ুন: আদ-দুন-ইয়া। বুনইয়ান, সিনওয়ান ও কিনওয়ান শব্দেও ন স্পষ্ট থাকে।",
        "ٱلدُّنْيَا", "87:16:4", listOf(Span("نْ", Hue.IZHAR)),
    ),
    tjPick(
        "How do these two words sound together?", "শব্দ দুটি মিলিয়ে কেমন শোনায়?", 1,
        listOf(
            tjO("fa-man yaʿmal", "ফামান ইয়া‘মাল", "This keeps a clear n. Before yāʾ in a new word, n merges.", "এতে ন স্পষ্ট থেকে গেছে। নতুন শব্দের ইয়ার আগে ন মিশে যায়।"),
            tjO("fa-may-yaʿmal, held", "ফামাই-ইয়া‘মাল, গুন্নাহসহ", "Right. The n becomes y, and you hold it in the nose.", "ঠিক। ন ইয়া হয়ে যায় এবং গুন্নাহ হয়।"),
            tjO("fa-ma yaʿmal, not held", "ফামা ইয়া‘মাল, গুন্নাহ ছাড়া", "The n is dropped here with no hold. Yāʾ needs 2 counts of ghunnah.", "এতে ন বাদ গেছে, গুন্নাহ হয়নি। ইয়াতে ২ হরকত গুন্নাহ লাগে।"),
        ),
        "فَمَن يَعْمَلْ", spans = listOf(Span("ن", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the n that is not read as n.", "যে নূনটি ন হিসেবে পড়া হয় না সেটিতে চাপ দিন।", "مِن مَّآءٍ دَافِقٍ",
        "Nūn meets mīm in the next word, so it becomes part of a held m: mim-māʾ.", "নূনের পরে নতুন শব্দে মীম, তাই এটি গুন্নাহসহ মীমে মিশে যায়: মিম-মা।",
        Span("ن", Hue.IDGHAM),
    ),
    tjPick(
        "Why is the n clear in this word?", "এই শব্দে ন স্পষ্ট কেন?", 0,
        listOf(
            tjO("n and y are in one word", "ন ও ইয়া একই শব্দে", "Right. This merge needs two words.", "ঠিক। এই ইদগামের জন্য দুটি শব্দ লাগে।"),
            tjO("Yāʾ is a throat letter", "ইয়া গলার হরফ", "The throat letters are ء ه ع ح غ خ. Yāʾ is not one of them.", "গলার হরফ ء ه ع ح غ خ। ইয়া এর মধ্যে নেই।"),
            tjO("The word ends in alif", "শব্দের শেষে আলিফ", "The last letter has no effect on n. Look straight after the n.", "শেষের হরফ ন-এর ওপর প্রভাব ফেলে না। ন-এর ঠিক পরে দেখুন।"),
        ),
        "ٱلدُّنْيَا", "87:16:4", listOf(Span("نْ", Hue.FOCUS)),
    ),
    tjMatch(
        "Which letter does the n merge into?", "ন কোন হরফে মিশে যায়?",
        tjE("فَمَن يَعْمَلْ", null, "Yāʾ ي", "ইয়া ي", Span("ن", Hue.IDGHAM)),
        tjE("مِن نِّعْمَةٍ", null, "Nūn ن", "নূন ن", Span("ن", Hue.IDGHAM)),
        tjE("صُورَةٍ مَّا", null, "Mīm م", "মীম م", Span("ةٍ", Hue.IDGHAM)),
        tjE("مِن وَرَآئِهِم", null, "Wāw و", "ওয়াও و", Span("ن", Hue.IDGHAM)),
    ),
    tjPick(
        "Which one merges with ghunnah?", "কোনটিতে গুন্নাহসহ ইদগাম হয়?", 2,
        listOf(
            tjA("مِنْ أَهْلِ", "Hamzah is a throat letter, so this n is clear.", "হামযা গলার হরফ, তাই এখানে ন স্পষ্ট।"),
            tjA("ٱلدُّنْيَا", "Yāʾ is in the same word, so there is no merge.", "ইয়া একই শব্দে, তাই ইদগাম নেই।"),
            tjA("يَوْمَئِذٍ يَصْدُرُ", "Right. Tanwīn meets yāʾ in the next word: yawma-idhiy-yaṣduru.", "ঠিক। তানবীনের পরে নতুন শব্দে ইয়া: ইয়াওমাইযিই-ইয়াসদুরু।"),
        ),
    ),
    tjBuild(
        "Read it as fa-may-yaʿmal mithqāla dharrah. This is the start of 99:7.", "পড়ুন ফামাই-ইয়া‘মাল মিছকালা যাররাহ। এটি ৯৯:৭ আয়াতের শুরু।",
        "فَمَن", "يَعْمَلْ", "مِثْقَالَ", "ذَرَّةٍ",
    ),
    tjSpeak(
        "فَمَن يَعْمَلْ", null, "Go from ma into y. Hold the y in your nose for 2 counts.", "মা থেকে সরাসরি ইয়াতে যান। ইয়া নাকে ২ হরকত ধরে রাখুন।",
        Span("ن", Hue.IDGHAM), Span("يَ", Hue.IDGHAM),
    ),
)

private fun tjGhunnah4() = tjLesson(
    "ghunnah-4", "Idghām without ghunnah", "গুন্নাহ ছাড়া ইদগাম", "Merge n into ل and ر with no nose sound.", "গুন্নাহ ছাড়া নূনকে ل ও ر হরফে মেলানো।",
    tjTeach(
        "n before lām", "লামের আগে ন",
        "A word ends in n, and the next word starts with ل. Skip the n and press straight into l. It sounds like yakul-lahū, with no hum.",
        "শব্দের শেষে ন, পরের শব্দের শুরুতে ل। ন না পড়ে সরাসরি লামে চাপ দিন। শোনাবে ইয়াকুল-লাহূ, গুন্নাহ নেই।",
        "يَكُن لَّهُۥ", spans = listOf(Span("ن", Hue.IDGHAM), Span("لَّ", Hue.IDGHAM)),
    ),
    tjTeach(
        "n before rāʾ", "রা-এর আগে ন",
        "The next word starts with ر. Skip the n and press straight into r. Tanwīn does the same.",
        "পরের শব্দের শুরুতে ر। ন না পড়ে সরাসরি রা-তে চাপ দিন। তানবীনেও একই নিয়ম।",
        examples = listOf(
            tjE("أَن رَّءَاهُ", null, "n into r: ar-raʾāhu", "ন থেকে রা: আর-রাআহু", Span("ن", Hue.IDGHAM), Span("رَّ", Hue.IDGHAM)),
            tjE("عِيشَةٍ رَّاضِيَةٍ", null, "Tanwīn into r: ʿīshatir-rāḍiyah", "তানবীন থেকে রা: ঈশাতির-রাদিয়াহ", Span("ةٍ", Hue.IDGHAM), Span("رَّ", Hue.IDGHAM)),
        ),
    ),
    tjTeach(
        "Check with your nose", "নাক চেপে যাচাই করুন",
        "Pinch your nose and read each pair. With ل ر the sound goes on. With ي ن م و it gets blocked.",
        "নাক চেপে প্রতিটি জোড়া পড়ুন। ل ر হলে ধ্বনি চলতে থাকে। ي ن م و হলে আটকে যায়।",
        examples = listOf(
            tjE("هُمَزَةٍ لُّمَزَةٍ", null, "No ghunnah: humazatil-lumazah", "গুন্নাহ নেই: হুমাযাতিল-লুমাযাহ", Span("ةٍ", Hue.IDGHAM), Span("لُّ", Hue.IDGHAM)),
            tjE("مِن نِّعْمَةٍ", null, "Ghunnah: min-niʿmah", "গুন্নাহ আছে: মিন-নি‘মাহ", Span("نِّ", Hue.GHUNNAH)),
        ),
    ),
    tjPick(
        "How do these words sound together?", "শব্দ দুটি মিলিয়ে কেমন শোনায়?", 2,
        listOf(
            tjO("yakun lahū", "ইয়াকুন লাহূ", "This keeps the n. Before lām, the n is not heard.", "এতে ন রয়ে গেছে। লামের আগে ন শোনা যায় না।"),
            tjO("yakul-lahū with a hum", "ইয়াকুল-লাহূ, গুন্নাহসহ", "The merge is right, but lām takes no ghunnah.", "মেলানো ঠিক, কিন্তু লামে গুন্নাহ হয় না।"),
            tjO("yakul-lahū with no hum", "ইয়াকুল-লাহূ, গুন্নাহ ছাড়া", "Right. The n becomes a plain double l.", "ঠিক। ন সাধারণ দ্বিগুণ লাম হয়ে যায়।"),
        ),
        "يَكُن لَّهُۥ", spans = listOf(Span("ن", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the letter that takes in the n.", "ন যে হরফে মিশে যায় সেটিতে চাপ দিন।", "أَن لَّمْ يَرَهُۥٓ",
        "Lām follows the n and has a shaddah. Read al-lam yarahū.", "ন-এর পরে লাম, আর তাতে শাদ্দা আছে। পড়ুন আল-লাম ইয়ারাহূ।",
        Span("لَّ", Hue.IDGHAM),
    ),
    tjPick(
        "Which one merges without ghunnah?", "কোনটিতে গুন্নাহ ছাড়া ইদগাম হয়?", 0,
        listOf(
            tjA("أَن رَّءَاهُ", "Right. The n goes into rāʾ, so there is no hum.", "ঠিক। ন রা-তে মিশে যায়, তাই গুন্নাহ নেই।"),
            tjA("مِن مَّآءٍ", "The n goes into mīm. Mīm needs a 2-count hold.", "ন মীমে মিশে যায়। মীমে ২ হরকত গুন্নাহ লাগে।"),
            tjA("وَنَفْسٍ وَمَا", "Tanwīn goes into wāw. Wāw takes ghunnah.", "তানবীন ওয়াওয়ে মিশে যায়। ওয়াওয়ে গুন্নাহ হয়।"),
        ),
    ),
    tjMatch(
        "Match each pair to its reading.", "প্রতিটি জোড়ার সঙ্গে পড়ার নিয়ম মেলান।",
        tjE("أَن لَّمْ", null, "Into l, no ghunnah", "লামে, গুন্নাহ ছাড়া", Span("ن", Hue.IDGHAM)),
        tjE("مِن رَّبِّهِمْ", null, "Into r, no ghunnah", "রা-তে, গুন্নাহ ছাড়া", Span("ن", Hue.IDGHAM)),
        tjE("فَمَن يَعْمَلْ", null, "Into y, with ghunnah", "ইয়াতে, গুন্নাহসহ", Span("ن", Hue.IDGHAM)),
        tjE("مِنْ عَلَقٍ", null, "No merge, clear n", "ইদগাম নেই, স্পষ্ট ন", Span("نْ", Hue.IZHAR)),
    ),
    tjBuild(
        "Read walam yakul-lahū kufuwan. This is most of 112:4.", "পড়ুন ওয়ালাম ইয়াকুল-লাহূ কুফুওয়ান। এটি ১১২:৪ আয়াতের বেশির ভাগ।",
        "وَلَمْ", "يَكُن", "لَّهُۥ", "كُفُوًا",
    ),
    tjSpeak(
        "هُمَزَةٍ لُّمَزَةٍ", null, "Say humazatil, then press into lu. Keep your nose out of it.", "হুমাযাতিল বলে লু-তে চাপ দিন। নাকে ধ্বনি আনবেন না।",
        Span("ةٍ", Hue.IDGHAM), Span("لُّ", Hue.IDGHAM),
    ),
)

private fun tjGhunnah5() = tjLesson(
    "ghunnah-5", "Iqlāb: n becomes m", "ইকলাব: ন হয় ম", "Read n as a held m before ب.", "ب-এর আগে নূনকে গুন্নাহসহ মীম পড়া।",
    tjTeach(
        "Look for the tiny mīm", "ছোট মীমটি খুঁজুন",
        "See the tiny mīm on nūn, with ب after it. Rest the lips together lightly and hum for 2 counts. It sounds like im-baʿatha.",
        "নূনের ওপর ছোট মীম আর পরে ب দেখুন। দুই ঠোঁট আলতো মিলিয়ে ২ হরকত গুন্নাহ করুন। শোনাবে ইম-বাআছা।",
        "ٱنۢبَعَثَ", "91:12:2", listOf(Span("نۢ", Hue.IQLAB)), place = Place.LIPS,
    ),
    tjTeach(
        "Across two words", "দুই শব্দের মাঝে",
        "Bāʾ can start the next word. Change the n to m and hold for 2 counts.",
        "বা পরের শব্দের শুরুতেও থাকতে পারে। ন-কে ম করে ২ হরকত গুন্নাহ করুন।",
        examples = listOf(
            tjE("مِنۢ بَعْدِ", null, "mim baʿdi", "মিম বা‘দি", Span("نۢ", Hue.IQLAB)),
            tjE("مَنۢ بَخِلَ", null, "mam bakhila", "মাম বাখিলা", Span("نۢ", Hue.IQLAB)),
        ),
    ),
    tjTeach(
        "Tanwīn does it too", "তানবীনেও হয়",
        "Here one vowel mark and a tiny mīm stand for tanwīn. Read the vowel, then a held m. It sounds like kirāmim bararah.",
        "এখানে একটি স্বরচিহ্ন ও ছোট মীম মিলে তানবীন বোঝায়। স্বর পড়ে তারপর গুন্নাহসহ ম পড়ুন। শোনাবে কিরামিম বারারাহ।",
        "كِرَامِۭ بَرَرَةٍ", spans = listOf(Span("مِۭ", Hue.IQLAB)),
    ),
    tjPick(
        "What does the tiny mīm tell you?", "ছোট মীমটি কী বোঝায়?", 1,
        listOf(
            tjO("Stop here", "এখানে থামুন", "A stop sign sits above the end of a word. This mīm belongs to the n sound.", "থামার চিহ্ন শব্দের শেষে ওপরে থাকে। এই মীম ন ধ্বনির সঙ্গে যুক্ত।"),
            tjO("Read n as a held m", "ন-কে গুন্নাহসহ ম পড়ুন", "Right. Bāʾ comes next, so n changes to m.", "ঠিক। পরে বা আছে, তাই ন বদলে ম হয়।"),
            tjO("Say n, then m", "ন পড়ে তারপর ম", "The m takes the place of the n. You do not say both.", "ন-এর জায়গায় ম আসে। দুটি একসঙ্গে পড়া হয় না।"),
        ),
        "مِنۢ بَعْدِ", spans = listOf(Span("نۢ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the nūn that sounds like m.", "যে নূন ম-এর মতো শোনায় সেটিতে চাপ দিন।", "وَأَمَّا مَنۢ بَخِلَ",
        "Nūn comes before bāʾ and carries the tiny mīm: mam bakhila.", "নূনের পরে বা, আর তার ওপরে ছোট মীম: মাম বাখিলা।",
        Span("نۢ", Hue.IQLAB),
    ),
    tjListen(
        0, "You hear a held m before b: im-baʿatha.", "ব-এর আগে গুন্নাহসহ ম শোনা যায়: ইম-বাআছা।",
        tjE("ٱنۢبَعَثَ", "91:12:2", "n read as m", "ন পড়া হয় ম"),
        tjE("أَنْعَمْتَ", "1:7:3", "Clear n", "স্পষ্ট ন"),
        tjE("أَنقَضَ", "94:3:2", "n before q", "ক্বাফের আগে ন"),
    ),
    tjPick(
        "Which one has iqlāb?", "কোনটিতে ইকলাব হয়?", 2,
        listOf(
            tjA("مِنْ عَلَقٍ", "ʿAyn is a throat letter, so this n is clear.", "আইন গলার হরফ, তাই এই ন স্পষ্ট।"),
            tjA("يَكُن لَّهُۥ", "Lām follows, so this n merges into l.", "পরে লাম, তাই এই ন লামে মিশে যায়।"),
            tjA("حِلُّۢ بِهَٰذَا", "Right. Tanwīn meets bāʾ: ḥillum bihādhā.", "ঠিক। তানবীনের পরে বা: হিল্লুম বিহাযা।"),
        ),
    ),
    tjMatch(
        "Match the Arabic to its sound.", "আরবির সঙ্গে উচ্চারণ মেলান।",
        tjE("مِنۢ بَعْدِ", null, "mim baʿdi", "মিম বা‘দি", Span("نۢ", Hue.IQLAB)),
        tjE("مَنۢ بَخِلَ", null, "mam bakhila", "মাম বাখিলা", Span("نۢ", Hue.IQLAB)),
        tjE("كِرَامِۭ بَرَرَةٍ", null, "kirāmim bararah", "কিরামিম বারারাহ", Span("مِۭ", Hue.IQLAB)),
    ),
    tjSpeak(
        "ٱنۢبَعَثَ", "91:12:2", "Start with i. Hold m lightly for 2 counts, then open into b.", "ই দিয়ে শুরু করুন। ম আলতো করে ২ হরকত ধরে ব পড়ুন।",
        Span("نۢ", Hue.IQLAB),
    ),
)

private fun tjGhunnah6() = tjLesson(
    "ghunnah-6", "Ikhfāʾ: hidden n", "ইখফা: গোপন নূন", "Hide n before 15 letters and hum for 2 counts.", "১৫টি হরফের আগে নূন গোপন করে ২ হরকত গুন্নাহ করা।",
    tjTeach(
        "Hide the n", "নূন গোপন করুন",
        "Nūn has no mark, and a letter like ك follows. Do not press the tongue for n. Hum for 2 counts with the mouth ready for the next letter.",
        "নূনের ওপর কোনো চিহ্ন নেই, পরে ك-এর মতো হরফ। ন-এর জন্য জিহ্বা চাপবেন না। পরের হরফের জন্য মুখ তৈরি রেখে ২ হরকত গুন্নাহ করুন।",
        "عَنكَ", "94:2:2", listOf(Span("ن", Hue.IKHFA)),
    ),
    tjTeach(
        "Tongue near the teeth", "জিহ্বা দাঁতের কাছে",
        "Six of the 15 letters: ت د ط and ث ذ ظ. Hum first, then say the letter. The hum turns heavy before ط and ظ.",
        "১৫টির মধ্যে ছয়টি: ت د ط এবং ث ذ ظ। আগে গুন্নাহ, তারপর হরফ। ط ও ظ-এর আগে গুন্নাহ মোটা হয়।",
        examples = listOf(
            tjE("أَنتَ", "88:21:3", "Before ت", "ت-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("عِندَ", "81:20:3", "Before د", "د-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("عَن طَبَقٍ", null, "Before ط", "ط-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("وَٱلْأُنثَىٰٓ", "92:3:4", "Before ث", "ث-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("مُنذِرُ", "79:45:3", "Before ذ", "ذ-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("يَنظُرُونَ", "88:17:2", "Before ظ", "ظ-এর আগে", Span("ن", Hue.IKHFA)),
        ),
    ),
    tjTeach(
        "Hissing letters and ج ش ض", "শিসের হরফ এবং ج ش ض",
        "Six more: ز س ص and ج ش ض. Hum first, then say the letter. The hum turns heavy before ص and ض.",
        "আরও ছয়টি: ز س ص এবং ج ش ض। আগে গুন্নাহ, তারপর হরফ। ص ও ض-এর আগে গুন্নাহ মোটা হয়।",
        examples = listOf(
            tjE("أَنزَلْنَٰهُ", "97:1:2", "Before ز", "ز-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("ٱلْإِنسَٰنَ", "103:2:2", "Before س", "س-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("فَٱنصَبْ", "94:7:3", "Before ص", "ص-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("مِن جُوعٍ", null, "Before ج", "ج-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("مِن شَرِّ", null, "Before ش", "ش-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("مِن ضَرِيعٍ", null, "Before ض", "ض-এর আগে", Span("ن", Hue.IKHFA)),
        ),
    ),
    tjTeach(
        "Lip and back letters", "ঠোঁট ও পেছনের হরফ",
        "The last three: ف ق ك. Hum first, then say the letter. The hum turns heavy before ق.",
        "শেষ তিনটি: ف ق ك। আগে গুন্নাহ, তারপর হরফ। ق-এর আগে গুন্নাহ মোটা হয়।",
        examples = listOf(
            tjE("ٱلْمَنفُوشِ", "101:5:4", "Before ف", "ف-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("أَنقَضَ", "94:3:2", "Before ق", "ق-এর আগে", Span("ن", Hue.IKHFA)),
            tjE("مِنكُمْ", "81:28:3", "Before ك", "ك-এর আগে", Span("ن", Hue.IKHFA)),
        ),
    ),
    tjPick(
        "What does your tongue do for this n?", "এই ন পড়তে জিহ্বা কী করবে?", 1,
        listOf(
            tjO("Press hard on the gum ridge", "মাড়িতে জোরে চাপ দেবে", "That makes a clear n. Before dāl, the n is hidden.", "তাতে স্পষ্ট ন হয়। দালের আগে ন গোপন থাকে।"),
            tjO("Wait near the place of dāl", "দালের জায়গার কাছে থাকবে", "Right. Hum for 2 counts, then say dāl.", "ঠিক। ২ হরকত গুন্নাহ করে দাল পড়ুন।"),
            tjO("Nothing: skip the n and the hum", "কিছু না: ন ও গুন্নাহ দুটোই বাদ", "The n is hidden, but its hum stays for 2 counts.", "ন গোপন হলেও গুন্নাহ ২ হরকত থাকে।"),
        ),
        "عِندَ", "81:20:3", listOf(Span("ن", Hue.FOCUS)),
    ),
    tjTap(
        "Three nūns. Tap the hidden one.", "তিনটি নূন আছে। গোপন নূনটিতে চাপ দিন।", "إِنَّ ٱلْإِنسَٰنَ",
        "This nūn has no mark, and sīn follows. The first is doubled. The last has fatḥah.", "এই নূনে কোনো চিহ্ন নেই, পরে সীন। প্রথমটিতে শাদ্দা। শেষেরটিতে যবর।",
        Span("ن", Hue.IKHFA, 1),
    ),
    tjListen(
        2, "You hear a hum, then ta: an-ta.", "গুন্নাহ, তারপর তা শোনা যায়: আন-তা।",
        tjE("أَنقَضَ", "94:3:2", "n before q", "ক্বাফের আগে ন"),
        tjE("عَنكَ", "94:2:2", "n before k", "কাফের আগে ন"),
        tjE("أَنتَ", "88:21:3", "n before t", "তা-এর আগে ন"),
    ),
    tjPick(
        "Which one has a hidden n?", "কোনটিতে ন গোপন?", 0,
        listOf(
            tjA("يَوْمَئِذٍ تُحَدِّثُ", "Right. Tanwīn meets tāʾ, one of the 15 letters.", "ঠিক। তানবীনের পরে তা, যা ১৫ হরফের একটি।"),
            tjA("عَنْهُ", "Hāʾ is a throat letter, so this n is clear.", "হা গলার হরফ, তাই এই ন স্পষ্ট।"),
            tjA("مِنۢ بَعْدِ", "Bāʾ follows, so this n changes to m.", "পরে বা, তাই এই ন বদলে ম হয়।"),
        ),
    ),
    tjMatch(
        "Match each n to its rule.", "প্রতিটি ন-এর নিয়ম মেলান।",
        tjE("مِن شَرِّ", null, "Hidden", "ইখফা", Span("ن", Hue.IKHFA)),
        tjE("مِنْ عَلَقٍ", null, "Clear", "ইযহার", Span("نْ", Hue.IZHAR)),
        tjE("مِنۢ بَعْدِ", null, "Changed to m", "ইকলাব", Span("نۢ", Hue.IQLAB)),
        tjE("أَن لَّمْ", null, "Merged", "ইদগাম", Span("ن", Hue.IDGHAM)),
    ),
    tjSpeak(
        "مِن شَرِّ مَا خَلَقَ", null, "Hum after mi for 2 counts, then say sharri.", "মি-এর পরে ২ হরকত গুন্নাহ করে শাররি পড়ুন।",
        Span("ن", Hue.IKHFA),
    ),
)

private fun tjGhunnah7() = tjLesson(
    "ghunnah-7", "Vowel-free mīm", "মীম সাকিন", "Hide, merge or say m clearly.", "মীম সাকিনে ইখফা, ইদগাম ও ইযহার করা।",
    tjTeach(
        "Before ب: hide", "ب-এর আগে: ইখফা",
        "Mīm has no vowel, and ب starts the next word. Rest the lips together lightly and hum for 2 counts. It sounds like tarmīhim biḥijārah.",
        "মীমে স্বর নেই, পরের শব্দের শুরুতে ب। দুই ঠোঁট আলতো মিলিয়ে ২ হরকত গুন্নাহ করুন। শোনাবে তারমীহিম বিহিজারাহ।",
        "تَرْمِيهِم بِحِجَارَةٍ", spans = listOf(Span("م", Hue.IKHFA, 1)), place = Place.LIPS,
    ),
    tjTeach(
        "Before م: merge", "م-এর আগে: ইদগাম",
        "Mīm meets another mīm. Close the lips once and hold for 2 counts. It sounds like aṭʿamahum-min.",
        "মীমের পরে আরেকটি মীম। ঠোঁট একবার মিলিয়ে ২ হরকত ধরে রাখুন। শোনাবে আতআমাহুম-মিন।",
        "أَطْعَمَهُم مِّن", spans = listOf(Span("م", Hue.IDGHAM, 1), Span("مِّ", Hue.IDGHAM)),
    ),
    tjTeach(
        "Before all other letters: clear", "বাকি সব হরফের আগে: ইযহার",
        "Any other letter follows. Close the lips, say a short m, and move on. Take extra care before و and ف.",
        "পরে অন্য যেকোনো হরফ। ঠোঁট মিলিয়ে ছোট ম পড়ে এগিয়ে যান। و ও ف-এর আগে বেশি খেয়াল রাখুন।",
        examples = listOf(
            tjE("أَلَمْ تَرَ", null, "Clear before tāʾ", "তা-এর আগে স্পষ্ট", Span("مْ", Hue.IZHAR)),
            tjE("دِينُكُمْ وَلِيَ", null, "Clear before wāw", "ওয়াওয়ের আগে স্পষ্ট", Span("مْ", Hue.IZHAR)),
            tjE("ٱلْحَمْدُ", "1:2:1", "Inside a word: clear", "শব্দের ভেতরে: স্পষ্ট", Span("مْ", Hue.IZHAR)),
        ),
    ),
    tjPick(
        "How do you read this mīm?", "এই মীম কীভাবে পড়বেন?", 2,
        listOf(
            tjO("Short and clear", "ছোট ও স্পষ্ট", "That works before most letters, but bāʾ follows here.", "বেশির ভাগ হরফের আগে তাই হয়, কিন্তু এখানে পরে বা।"),
            tjO("Merge it into bāʾ", "বা-তে মিলিয়ে", "Vowel-free mīm merges only into another mīm.", "মীম সাকিন শুধু আরেকটি মীমে মিশে যায়।"),
            tjO("Light lips, 2-count hum", "আলতো ঠোঁটে ২ হরকত গুন্নাহ", "Right. Bāʾ comes after mīm, so hide it.", "ঠিক। মীমের পরে বা, তাই ইখফা হয়।"),
        ),
        "رَبَّهُم بِهِمْ", spans = listOf(Span("م", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the mīm that merges into the next word.", "যে মীম পরের শব্দে মিশে যায় সেটিতে চাপ দিন।", "أَطْعَمَهُم مِّن جُوعٍ",
        "The last mīm of the first word has no vowel, and mīm follows.", "প্রথম শব্দের শেষ মীমে স্বর নেই, আর পরেও মীম।",
        Span("م", Hue.IDGHAM, 1),
    ),
    tjMatch(
        "Match each mīm to its rule.", "প্রতিটি মীমের নিয়ম মেলান।",
        tjE("تَرْمِيهِم بِحِجَارَةٍ", null, "Hide with a hum", "ইখফা, গুন্নাহসহ", Span("م", Hue.IKHFA, 1)),
        tjE("وَءَامَنَهُم مِّنْ", null, "Merge with a hum", "ইদগাম, গুন্নাহসহ", Span("م", Hue.IDGHAM, 1)),
        tjE("لَكُمْ دِينُكُمْ", null, "Clear, no hold", "ইযহার, গুন্নাহ ছাড়া", Span("مْ", Hue.IZHAR)),
    ),
    tjPick(
        "Wāw follows this mīm. What do you do?", "এই মীমের পরে ওয়াও। কী করবেন?", 0,
        listOf(
            tjO("Say a clear m, then wa", "স্পষ্ট ম, তারপর ওয়া", "Right. Close the lips fully before opening into wāw.", "ঠিক। ঠোঁট পুরো মিলিয়ে তারপর ওয়াও পড়ুন।"),
            tjO("Merge m into wa", "ম-কে ওয়া-তে মেলাব", "n merges into wāw in a new word. Vowel-free m does not.", "নতুন শব্দের ওয়াওয়ে ন মিশে যায়। মীম সাকিন মেশে না।"),
            tjO("Hum for 2 counts", "২ হরকত গুন্নাহ", "The hum is for mīm before ب or م. Wāw is neither.", "মীমের পরে ب বা م এলে গুন্নাহ হয়। ওয়াও এর কোনোটি নয়।"),
        ),
        "دِينُكُمْ وَلِيَ", spans = listOf(Span("مْ", Hue.FOCUS)),
    ),
    tjBuild(
        "Both mīms are clear: lakum dīnukum waliya dīn. This is 109:6.", "দুটি মীমই স্পষ্ট: লাকুম দীনুকুম ওয়ালিয়া দীন। এটি ১০৯:৬ আয়াত।",
        "لَكُمْ", "دِينُكُمْ", "وَلِيَ", "دِينِ",
    ),
    tjSpeak(
        "أَلَمْ تَرَ كَيْفَ", null, "Close the lips for a short m. Do not hold it.", "ছোট ম-এর জন্য ঠোঁট মেলান। ধরে রাখবেন না।", Span("مْ", Hue.IZHAR),
    ),
)

private fun tjGhunnah8() = tjLesson(
    "ghunnah-8", "Choose the rule", "নিয়ম বেছে নিন", "Look at the letter after n and pick the rule.", "ন-এর পরের হরফ দেখে নিয়ম ঠিক করা।",
    tjTeach(
        "Step 1: find the n", "ধাপ ১: ন খুঁজুন",
        "Look for nūn with no vowel, or tanwīn. Nūn with its own vowel needs no rule. Nūn with shaddah always gets a 2-count hold.",
        "স্বর ছাড়া নূন বা তানবীন খুঁজুন। নূনের নিজের স্বর থাকলে এই নিয়ম লাগে না। শাদ্দাযুক্ত নূনে সব সময় ২ হরকত গুন্নাহ।",
    ),
    tjTeach(
        "Step 2: look one letter ahead", "ধাপ ২: পরের হরফ দেখুন",
        "Find the next letter in this list. It gives you the rule.",
        "পরের হরফটি এই তালিকায় খুঁজুন। সেটিই নিয়ম বলে দেয়।",
        examples = listOf(
            tjE("مِنْ عَلَقٍ", null, "ء ه ع ح غ خ: clear", "ء ه ع ح غ خ: ইযহার", Span("نْ", Hue.IZHAR)),
            tjE("فَمَن يَعْمَلْ", null, "ي ن م و: merge and hold", "ي ن م و: ইদগাম, গুন্নাহসহ", Span("ن", Hue.IDGHAM)),
            tjE("يَكُن لَّهُۥ", null, "ل ر: merge, no hold", "ل ر: ইদগাম, গুন্নাহ ছাড়া", Span("ن", Hue.IDGHAM)),
            tjE("مِنۢ بَعْدِ", null, "ب: change to m", "ب: ইকলাব", Span("نۢ", Hue.IQLAB)),
            tjE("مِن شَرِّ", null, "Any other letter: hide", "অন্য যেকোনো হরফ: ইখফা", Span("ن", Hue.IKHFA)),
        ),
    ),
    tjTeach(
        "The marks help you", "চিহ্ন দেখে বুঝুন",
        "Look on top of nūn. A sukūn mark means clear. A tiny mīm means change to m. No mark means merge or hide, so check the next letter.",
        "নূনের ওপরে দেখুন। সুকূন থাকলে ইযহার। ছোট মীম থাকলে ইকলাব। কিছু না থাকলে ইদগাম বা ইখফা, তাই পরের হরফ দেখুন।",
        examples = listOf(
            tjE("مِنْهُمْ", "85:8:3", "Sukūn mark: clear", "সুকূন আছে: ইযহার", Span("نْ", Hue.IZHAR)),
            tjE("لَيُنۢبَذَنَّ", "104:4:2", "Tiny mīm: change to m", "ছোট মীম: ইকলাব", Span("نۢ", Hue.IQLAB)),
            tjE("عَنكَ", "94:2:2", "No mark, then ك: hide", "চিহ্ন নেই, পরে ك: ইখফা", Span("ن", Hue.IKHFA)),
        ),
    ),
    tjPick(
        "Tanwīn, then hamzah. Which rule?", "তানবীন, তারপর হামযা। কোন নিয়ম?", 1,
        listOf(
            tjO("Hide", "ইখফা", "Hamzah is not one of the 15 hiding letters.", "হামযা ইখফার ১৫ হরফের মধ্যে নেই।"),
            tjO("Clear", "ইযহার", "Right. Hamzah is a throat letter: ghāsiqin idhā.", "ঠিক। হামযা গলার হরফ: গাসিকিন ইযা।"),
            tjO("Merge", "ইদগাম", "Merging needs ي ن م و ل ر. Hamzah is not in that group.", "ইদগামের হরফ ي ن م و ل ر। হামযা এতে নেই।"),
        ),
        "غَاسِقٍ إِذَا", spans = listOf(Span("قٍ", Hue.FOCUS)),
    ),
    tjPick(
        "Tanwīn, then kāf. Which rule?", "তানবীন, তারপর কাফ। কোন নিয়ম?", 2,
        listOf(
            tjO("Clear", "ইযহার", "Kāf is made with the back of the tongue. It is not a throat letter.", "কাফ জিহ্বার গোড়া থেকে আসে। এটি গলার হরফ নয়।"),
            tjO("Change to m", "ইকলাব", "Only bāʾ changes n to m.", "শুধু বা-এর আগে ন বদলে ম হয়।"),
            tjO("Hide", "ইখফা", "Right. Kāf is one of the 15 letters: hum for 2 counts.", "ঠিক। কাফ ১৫ হরফের একটি: ২ হরকত গুন্নাহ করুন।"),
        ),
        "نَاصِيَةٍ كَٰذِبَةٍ", spans = listOf(Span("ةٍ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap both places with a vowel-free n sound.", "যে দুই জায়গায় স্বর ছাড়া ন ধ্বনি আছে সেখানে চাপ দিন।", "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ",
        "Nūn before shīn is hidden. Tanwīn before hamzah is clear.", "শীনের আগে নূন গোপন। হামযার আগে তানবীন স্পষ্ট।",
        Span("ن", Hue.IKHFA), Span("قٍ", Hue.IZHAR),
    ),
    tjMatch(
        "Match each pair to its rule.", "প্রতিটি জোড়ার নিয়ম মেলান।",
        tjE("يَوْمَئِذٍ لَّخَبِيرُۢ", null, "Merge, no hold", "ইদগাম, গুন্নাহ ছাড়া", Span("ذٍ", Hue.IDGHAM)),
        tjE("يَوْمَئِذٍ يَصْدُرُ", null, "Merge and hold", "ইদগাম, গুন্নাহসহ", Span("ذٍ", Hue.IDGHAM)),
        tjE("يَوْمَئِذٍ تُحَدِّثُ", null, "Hide and hold", "ইখফা", Span("ذٍ", Hue.IKHFA)),
        tjE("يَوْمَئِذٍ عَنِ", null, "Clear", "ইযহার", Span("ذٍ", Hue.IZHAR)),
    ),
    tjPick(
        "Which one is read with a clear n?", "কোনটিতে ন স্পষ্ট পড়া হয়?", 0,
        listOf(
            tjA("ٱلدُّنْيَا", "Right. Nūn and yāʾ share one word, so nothing merges.", "ঠিক। নূন ও ইয়া একই শব্দে, তাই ইদগাম হয় না।"),
            tjA("يَوْمٍ ذِي", "Dhāl is a hiding letter, so hum for 2 counts.", "যাল ইখফার হরফ, তাই ২ হরকত গুন্নাহ করুন।"),
            tjA("مِن وَرَآئِهِم", "Wāw starts the next word, so n merges and is held.", "পরের শব্দের শুরুতে ওয়াও, তাই গুন্নাহসহ ইদগাম হয়।"),
        ),
    ),
    tjSpeak(
        "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", null, "Hum before sharri. Say a clear n before idhā.", "শাররি-এর আগে গুন্নাহ করুন। ইযা-এর আগে ন স্পষ্ট পড়ুন।",
        Span("ن", Hue.IKHFA), Span("قٍ", Hue.IZHAR),
    ),
)

// Stage 2: bounce, lām and rāʾ

private fun tjTajweed1() = tjLesson(
    "tajweed-1", "Qalqalah inside a word", "শব্দের ভেতরে কলকলাহ", "Add a small bounce to ق ط ب ج د.", "ق ط ب ج د হরফে হালকা প্রতিধ্বনি করা।",
    tjTeach(
        "Five bouncing letters", "কলকলাহর পাঁচ হরফ",
        "See ق ط ب ج د with sukūn. Close on the letter, then let it go. You hear a small bounce and no extra vowel.",
        "ق ط ب ج د-এর ওপর সুকূন দেখুন। হরফে বন্ধ করে ছেড়ে দিন। হালকা প্রতিধ্বনি শোনা যায়, বাড়তি স্বর নয়।",
        "يَجْعَلْ", "105:2:2", listOf(Span("جْ", Hue.QALQALAH)),
    ),
    tjTeach(
        "Minor qalqalah", "কলকলাহ সুগরা (ছোট)",
        "The letter sits in the middle and you read on. Keep the bounce small and quick.",
        "হরফটি মাঝখানে থাকে এবং আপনি পড়ে এগিয়ে যান। প্রতিধ্বনি ছোট ও দ্রুত রাখুন।",
        examples = listOf(
            tjE("ٱقْرَأْ", "96:1:1", "Bounce on qāf", "ক্বাফে প্রতিধ্বনি", Span("قْ", Hue.QALQALAH)),
            tjE("أَطْعَمَهُم", "106:4:2", "Bounce on ṭāʾ", "ত্বোয়াতে প্রতিধ্বনি", Span("طْ", Hue.QALQALAH)),
            tjE("ٱلْأَبْتَرُ", "108:3:4", "Bounce on bāʾ", "বা-তে প্রতিধ্বনি", Span("بْ", Hue.QALQALAH)),
            tjE("يَدْخُلُونَ", "110:2:3", "Bounce on dāl", "দালে প্রতিধ্বনি", Span("دْ", Hue.QALQALAH)),
        ),
    ),
    tjTeach(
        "A vowel means no bounce", "স্বর থাকলে কলকলাহ নেই",
        "Here qāf has ḍammah. Read qu as normal. There is nothing to bounce.",
        "এখানে ক্বাফে পেশ আছে। স্বাভাবিকভাবে কু পড়ুন। কলকলাহ হবে না।",
        "قُلْ", "112:1:1", listOf(Span("قُ", Hue.FOCUS)),
    ),
    tjPick(
        "Each letter has sukūn. Which one bounces?", "প্রতিটি হরফে সুকূন আছে। কোনটিতে কলকলাহ হবে?", 1,
        listOf(
            tjA("سْ", "Sīn is a long hiss. It is not in ق ط ب ج د.", "সীনে শিসের মতো ধ্বনি চলে। এটি ق ط ب ج د-এর মধ্যে নেই।"),
            tjA("طْ", "Right. Ṭāʾ is one of the five.", "ঠিক। ত্বোয়া পাঁচ হরফের একটি।"),
            tjA("لْ", "Lām flows past the tongue. It is not one of the five.", "লামের ধ্বনি জিহ্বার পাশ দিয়ে বয়ে যায়। এটি পাঁচটির মধ্যে নেই।"),
        ),
    ),
    tjTap(
        "Tap both letters that bounce.", "যে দুটি হরফে কলকলাহ হবে সেগুলোতে চাপ দিন।", "لَمْ يَلِدْ وَلَمْ يُولَدْ",
        "Dāl has sukūn twice. Mīm also has sukūn, but it does not bounce.", "দুই জায়গায় দালে সুকূন আছে। মীমেও সুকূন আছে, কিন্তু মীমে কলকলাহ নেই।",
        Span("دْ", Hue.QALQALAH), Span("دْ", Hue.QALQALAH, 1),
    ),
    tjPick(
        "How do you read جْ here?", "এখানে جْ কীভাবে পড়বেন?", 0,
        listOf(
            tjO("yaj with a tiny bounce", "ইয়াজ্‌, হালকা প্রতিধ্বনিসহ", "Right. Release jīm, then go to ʿa.", "ঠিক। জীম ছেড়ে দিয়ে আ-তে যান।"),
            tjO("yaja with a full vowel", "ইয়াজা, পুরো স্বরসহ", "This adds a fatḥah that is not written.", "এতে এমন যবর যোগ হয় যা লেখা নেই।"),
            tjO("yaj held in the nose", "ইয়াজ্‌, নাকে ধরে", "The nose sound belongs to nūn and mīm, not jīm.", "নাকের ধ্বনি নূন ও মীমের, জীমের নয়।"),
        ),
        "يَجْعَلْ", "105:2:2", listOf(Span("جْ", Hue.FOCUS)),
    ),
    tjListen(
        2, "You hear a bounce on d after ya: yad-khulūna.", "ইয়া-এর পরে দালে প্রতিধ্বনি শোনা যায়: ইয়াদ-খুলূনা।",
        tjE("أَطْعَمَهُم", "106:4:2", "Bounce on ṭ", "ত্বোয়াতে প্রতিধ্বনি"),
        tjE("يَجْعَلْ", "105:2:2", "Bounce on j", "জীমে প্রতিধ্বনি"),
        tjE("يَدْخُلُونَ", "110:2:3", "Bounce on d", "দালে প্রতিধ্বনি"),
    ),
    tjMatch(
        "Match each word to its bounce.", "প্রতিটি শব্দের কলকলাহ মেলান।",
        tjE("ٱلْأَبْتَرُ", "108:3:4", "Bounce on ب", "ب-তে কলকলাহ", Span("بْ", Hue.QALQALAH)),
        tjE("ٱقْرَأْ", "96:1:1", "Bounce on ق", "ق-তে কলকলাহ", Span("قْ", Hue.QALQALAH)),
        tjE("قُلْ", "112:1:1", "No bounce", "কলকলাহ নেই"),
    ),
    tjSpeak(
        "يَجْعَلْ", "105:2:2", "Release jīm lightly. Do not say yaja.", "জীম হালকাভাবে ছাড়ুন। ইয়াজা বলবেন না।", Span("جْ", Hue.QALQALAH),
    ),
)

private fun tjTajweed2() = tjLesson(
    "tajweed-2", "Qalqalah when you stop", "থামলে কলকলাহ", "Make a stronger bounce at the end.", "শেষে জোরালো প্রতিধ্বনি করা।",
    tjTeach(
        "Stopping creates sukūn", "থামলে সুকূন হয়",
        "The word ends in qāf with kasrah. When you stop, drop the i and close on qāf. It sounds like al-falaq, with a clear bounce.",
        "শব্দের শেষে যেরযুক্ত ক্বাফ। থামলে যের বাদ দিয়ে ক্বাফে বন্ধ করুন। শোনাবে আল-ফালাক্ব, স্পষ্ট প্রতিধ্বনিসহ।",
        "ٱلْفَلَقِ", spans = listOf(Span("قِ", Hue.QALQALAH)),
    ),
    tjTeach(
        "Major qalqalah", "কলকলাহ কুবরা (বড়)",
        "Look at the last letter where you stop. If it is ق ط ب ج د, make the bounce stronger than in the middle.",
        "যেখানে থামবেন সেখানে শেষ হরফ দেখুন। ق ط ب ج د হলে মাঝের চেয়ে জোরালো প্রতিধ্বনি করুন।",
        examples = listOf(
            tjE("أَحَدٌ", null, "Stop: aḥad", "থামলে: আহাদ", Span("دٌ", Hue.QALQALAH)),
            tjE("وَقَبَ", null, "Stop: waqab", "থামলে: ওয়াক্বাব", Span("بَ", Hue.QALQALAH)),
            tjE("ٱلْبُرُوجِ", null, "Stop: al-burūj", "থামলে: আল-বুরূজ", Span("جِ", Hue.QALQALAH)),
        ),
    ),
    tjTeach(
        "Doubled at the end", "শেষে শাদ্দা থাকলে",
        "The last bāʾ has a shaddah. Press the lips a little longer, then release. This is the strongest bounce.",
        "শেষের বা-তে শাদ্দা আছে। ঠোঁট একটু বেশি চেপে তারপর ছাড়ুন। এটি সবচেয়ে জোরালো কলকলাহ।",
        "وَتَبَّ", spans = listOf(Span("بَّ", Hue.QALQALAH)), place = Place.LIPS,
    ),
    tjPick(
        "You stop on this word. How does it end?", "এই শব্দে থামলেন। শেষটা কেমন হবে?", 2,
        listOf(
            tjO("aḥadun", "আহাদুন", "Un is heard when you read on. At a stop, tanwīn drops.", "না থেমে পড়লে উন শোনা যায়। থামলে তানবীন বাদ যায়।"),
            tjO("aḥadu", "আহাদু", "A short vowel is also dropped when you stop.", "থামলে ছোট স্বরও বাদ যায়।"),
            tjO("aḥad with a bounce", "আহাদ, প্রতিধ্বনিসহ", "Right. Close on dāl, then release it.", "ঠিক। দালে বন্ধ করে ছেড়ে দিন।"),
        ),
        "أَحَدٌ", "112:1:4", listOf(Span("دٌ", Hue.FOCUS)),
    ),
    tjTap(
        "You stop at the end. Tap the letter that bounces.", "শেষে থামবেন। যে হরফে কলকলাহ হবে তাতে চাপ দিন।", "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ",
        "The last qāf gets sukūn at the stop. The first qāf has ḍammah, so it does not bounce.", "থামলে শেষের ক্বাফে সুকূন হয়। প্রথম ক্বাফে পেশ আছে, তাই কলকলাহ হয় না।",
        Span("قِ", Hue.QALQALAH),
    ),
    tjPick(
        "You stop on each word. Which one has no bounce?", "প্রতিটি শব্দে থামলেন। কোনটিতে কলকলাহ নেই?", 1,
        listOf(
            tjA("ٱلصَّمَدُ", "It ends in dāl, one of the five. It bounces.", "শেষে দাল, পাঁচ হরফের একটি। কলকলাহ হবে।"),
            tjA("ٱلنَّاسِ", "Right. It ends in sīn, which is not one of the five.", "ঠিক। শেষে সীন, যা পাঁচ হরফের মধ্যে নেই।"),
            tjA("كَسَبَ", "It ends in bāʾ, one of the five. It bounces.", "শেষে বা, পাঁচ হরফের একটি। কলকলাহ হবে।"),
        ),
    ),
    tjMatch(
        "Match each word to the size of its bounce.", "প্রতিটি শব্দে কলকলাহ কতটা জোরালো মেলান।",
        tjE("يَجْعَلْ", "105:2:2", "Small: inside the word", "হালকা: শব্দের ভেতরে", Span("جْ", Hue.QALQALAH)),
        tjE("خَلَقَ", "113:2:4", "Strong: at the stop", "জোরালো: থামার জায়গায়", Span("قَ", Hue.QALQALAH)),
        tjE("وَتَبَّ", "111:1:5", "Strongest: doubled at the stop", "সবচেয়ে জোরালো: থামার জায়গায় শাদ্দা", Span("بَّ", Hue.QALQALAH)),
    ),
    tjBuild(
        "Stop on aḥad with a bounce. This is 112:1.", "আহাদ শব্দে প্রতিধ্বনি দিয়ে থামুন। এটি ১১২:১ আয়াত।",
        "قُلْ", "هُوَ", "ٱللَّهُ", "أَحَدٌ",
    ),
    tjSpeak(
        "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", null, "Stop on qāf. Drop the i and bounce.", "ক্বাফে থামুন। যের বাদ দিয়ে প্রতিধ্বনি করুন।", Span("قِ", Hue.QALQALAH),
    ),
)

private fun tjTajweed3() = tjLesson(
    "tajweed-3", "Moon letters: say the l", "চন্দ্র হরফ: লাম পড়ুন", "Read the lām of ال clearly.", "ال-এর লাম স্পষ্ট পড়া।",
    tjTeach(
        "Sukūn on lām", "লামে সুকূন",
        "See the sukūn mark on the lām of ال. Touch the tongue tip to the gum ridge and say l. It sounds like al-ḥamdu.",
        "ال-এর লামের ওপর সুকূন দেখুন। জিহ্বার ডগা ওপরের মাড়িতে লাগিয়ে ল্‌ পড়ুন। শোনাবে আল-হামদু।",
        "ٱلْحَمْدُ", "1:2:1", listOf(Span("لْ", Hue.IZHAR)), place = Place.TONGUE_TIP_GUM,
    ),
    tjTeach(
        "Fourteen moon letters", "চৌদ্দটি চন্দ্র হরফ",
        "The letters are ء ب غ ح ج ك و خ ف ع ق ي م ه. When one follows ال, say the l. You do not need to memorise them today: look for the sukūn.",
        "হরফগুলো ء ب غ ح ج ك و خ ف ع ق ي م ه। ال-এর পরে এর একটি এলে লাম পড়ুন। আজ মুখস্থ করতে হবে না: সুকূন খুঁজুন।",
    ),
    tjTeach(
        "Hear the l", "লাম শুনুন",
        "Find the sukūn on each lām. Say l, then the next letter.",
        "প্রতিটি লামে সুকূন খুঁজুন। আগে ল্‌, তারপর পরের হরফ পড়ুন।",
        examples = listOf(
            tjE("ٱلْفَلَقِ", "113:1:4", "Before fāʾ: al-falaqi", "ফা-এর আগে: আল-ফালাক্বি", Span("لْ", Hue.IZHAR)),
            tjE("ٱلْكَوْثَرَ", "108:1:3", "Before kāf: al-kawthara", "কাফের আগে: আল-কাওছারা", Span("لْ", Hue.IZHAR)),
            tjE("ٱلْبَيْتِ", "106:3:4", "Before bāʾ: al-bayti", "বা-এর আগে: আল-বাইতি", Span("لْ", Hue.IZHAR)),
        ),
    ),
    tjPick(
        "What do you hear before q?", "ক্বাফের আগে কী শোনা যায়?", 0,
        listOf(
            tjO("A clear l", "স্পষ্ট ল", "Right. Lām has sukūn: wal-qamari.", "ঠিক। লামে সুকূন আছে: ওয়াল-ক্বামারি।"),
            tjO("A doubled q", "দ্বিগুণ ক্ব", "Qāf has no shaddah here, so it is said once.", "এখানে ক্বাফে শাদ্দা নেই, তাই একবারই পড়া হয়।"),
            tjO("Nothing", "কিছুই না", "A silent lām has no mark. This one has sukūn.", "উহ্য লামে কোনো চিহ্ন থাকে না। এটিতে সুকূন আছে।"),
        ),
        "وَٱلْقَمَرِ", "91:2:1", listOf(Span("لْ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap both clear lāms with sukūn.", "সুকূনযুক্ত দুটি স্পষ্ট লামে চাপ দিন।", "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
        "Ḥāʾ and ʿayn are moon letters, so both lāms are read.", "হা (ح) ও আইন চন্দ্র হরফ, তাই দুটি লামই পড়া হয়।",
        Span("لْ", Hue.IZHAR), Span("لْ", Hue.IZHAR, 1),
    ),
    tjListen(
        1, "You hear l, then kaw: al-kawthara.", "ল্‌-এর পরে কাও শোনা যায়: আল-কাওছারা।",
        tjE("ٱلْفَلَقِ", "113:1:4", "al-falaqi", "আল-ফালাক্বি"),
        tjE("ٱلْكَوْثَرَ", "108:1:3", "al-kawthara", "আল-কাওছারা"),
        tjE("ٱلْبَيْتِ", "106:3:4", "al-bayti", "আল-বাইতি"),
    ),
    tjPick(
        "Which word has a clear l?", "কোন শব্দে লাম স্পষ্ট?", 2,
        listOf(
            tjA("ٱلدِّينِ", "Lām has no mark and dāl is doubled, so the l is silent.", "লামে চিহ্ন নেই আর দাল দ্বিগুণ, তাই লাম উহ্য।"),
            tjA("ٱلنَّاسِ", "Lām has no mark and nūn is doubled, so the l is silent.", "লামে চিহ্ন নেই আর নূন দ্বিগুণ, তাই লাম উহ্য।"),
            tjA("وَٱلْفَتْحُ", "Right. Lām has sukūn before fāʾ.", "ঠিক। ফা-এর আগে লামে সুকূন আছে।"),
        ),
    ),
    tjMatch(
        "Match each word to the letter after the l.", "লামের পরের হরফ মেলান।",
        tjE("ٱلْحَمْدُ", "1:2:1", "Ḥāʾ ح", "হা ح", Span("لْ", Hue.IZHAR)),
        tjE("ٱلْبَيْتِ", "106:3:4", "Bāʾ ب", "বা ب", Span("لْ", Hue.IZHAR)),
        tjE("ٱلْفَلَقِ", "113:1:4", "Fāʾ ف", "ফা ف", Span("لْ", Hue.IZHAR)),
    ),
    tjSpeak("ٱلْكَوْثَرَ", "108:1:3", "Say a clear l before kaw.", "কাও-এর আগে ল্‌ স্পষ্ট পড়ুন।", Span("لْ", Hue.IZHAR)),
)

private fun tjTajweed4() = tjLesson(
    "tajweed-4", "Sun letters: skip the l", "সূর্য হরফ: লাম বাদ", "Go straight to the doubled letter.", "সরাসরি শাদ্দাযুক্ত হরফে যাওয়া।",
    tjTeach(
        "No mark on lām", "লামে চিহ্ন নেই",
        "The lām of ال has no mark, and the next letter has a shaddah. Skip the l and double that letter. It sounds like ar-raḥmāni.",
        "ال-এর লামে কোনো চিহ্ন নেই, পরের হরফে শাদ্দা। লাম বাদ দিয়ে ওই হরফ দ্বিগুণ করুন। শোনাবে আর-রাহমানি।",
        "ٱلرَّحْمَٰنِ", "1:1:3", listOf(Span("ل", Hue.SILENT), Span("رَّ", Hue.IDGHAM)),
    ),
    tjTeach(
        "Fourteen sun letters", "চৌদ্দটি সূর্য হরফ",
        "The letters are ط ث ص ر ت ض ذ ن د س ظ ز ش ل. When one follows ال, skip the l. The shaddah shows you where to press.",
        "হরফগুলো ط ث ص ر ت ض ذ ن د س ظ ز ش ل। ال-এর পরে এর একটি এলে লাম বাদ দিন। কোথায় চাপ দেবেন তা শাদ্দা দেখায়।",
    ),
    tjTeach(
        "Only nūn is held", "শুধু নূনে গুন্নাহ",
        "Both words skip the l. Nūn is held in the nose for 2 counts. Shīn is doubled with no nose sound.",
        "দুটি শব্দেই লাম বাদ। নূন ২ হরকত নাকে ধরে রাখুন। শীন দ্বিগুণ হয়, গুন্নাহ ছাড়া।",
        examples = listOf(
            tjE("ٱلنَّاسِ", "114:1:4", "an-nāsi, held", "আন-নাসি, গুন্নাহসহ", Span("ل", Hue.SILENT), Span("نَّ", Hue.GHUNNAH)),
            tjE("وَٱلشَّمْسِ", "91:1:1", "wash-shamsi, not held", "ওয়াশ-শামসি, গুন্নাহ ছাড়া", Span("ل", Hue.SILENT), Span("شَّ", Hue.IDGHAM)),
        ),
    ),
    tjPick(
        "How do you read this word?", "এই শব্দ কীভাবে পড়বেন?", 1,
        listOf(
            tjO("al-ṣamadu", "আল-সামাদু", "This says the l. Ṣād is a sun letter, so the l is silent.", "এতে লাম পড়া হয়েছে। সোয়াদ সূর্য হরফ, তাই লাম উহ্য।"),
            tjO("aṣ-ṣamadu", "আস-সামাদু", "Right. Skip lām and press into ṣād.", "ঠিক। লাম বাদ দিয়ে সোয়াদে চাপ দিন।"),
            tjO("a-ṣamadu", "আ-সামাদু", "The l is skipped, but ṣād must be doubled.", "লাম বাদ গেছে, কিন্তু সোয়াদ দ্বিগুণ করতে হবে।"),
        ),
        "ٱلصَّمَدُ", "112:2:2", listOf(Span("ل", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the lām you do not read.", "যে লাম পড়া হয় না সেটিতে চাপ দিন।", "مَٰلِكِ يَوْمِ ٱلدِّينِ",
        "The lām before dāl has no mark, and dāl has a shaddah: ad-dīn.", "দালের আগের লামে চিহ্ন নেই, আর দালে শাদ্দা: আদ-দীন।",
        Span("ل", Hue.SILENT, 1),
    ),
    tjListen(
        0, "You hear a doubled r, then ḥī: ar-raḥīmi.", "দ্বিগুণ র, তারপর হী শোনা যায়: আর-রাহীমি।",
        tjE("ٱلرَّحِيمِ", "1:1:4", "ar-raḥīmi", "আর-রাহীমি"),
        tjE("ٱلرَّحْمَٰنِ", "1:1:3", "ar-raḥmāni", "আর-রাহমানি"),
        tjE("ٱلصَّمَدُ", "112:2:2", "aṣ-ṣamadu", "আস-সামাদু"),
    ),
    tjMatch(
        "Match each word to its reading.", "প্রতিটি শব্দের উচ্চারণ মেলান।",
        tjE("ٱلنَّاسِ", "114:1:4", "Skip l, hold n", "লাম বাদ, নূনে গুন্নাহ", Span("ل", Hue.SILENT)),
        tjE("ٱلصِّرَٰطَ", "1:6:2", "Skip l, double ṣ", "লাম বাদ, সোয়াদ দ্বিগুণ", Span("ل", Hue.SILENT)),
        tjE("وَٱلْعَصْرِ", "103:1:1", "Say the l", "লাম পড়ি", Span("لْ", Hue.IZHAR)),
    ),
    tjPick(
        "Which word starts with a sun letter after ال?", "কোন শব্দে ال-এর পরে সূর্য হরফ?", 2,
        listOf(
            tjA("ٱلْجِنَّةِ", "Lām has sukūn, so jīm is a moon letter. The shaddah is on nūn, later on.", "লামে সুকূন, তাই জীম চন্দ্র হরফ। শাদ্দা আছে আরও পরে, নূনে।"),
            tjA("ٱلْمُسْتَقِيمَ", "Lām has sukūn, so mīm is a moon letter.", "লামে সুকূন, তাই মীম চন্দ্র হরফ।"),
            tjA("وَٱلتِّينِ", "Right. Tāʾ has a shaddah and lām has no mark: wat-tīni.", "ঠিক। তা-তে শাদ্দা, লামে চিহ্ন নেই: ওয়াত-তীনি।"),
        ),
    ),
    tjSpeak(
        "ٱلرَّحْمَٰنِ", "1:1:3", "Go from a straight into a doubled r.", "আ থেকে সরাসরি দ্বিগুণ রা-তে যান।", Span("ل", Hue.SILENT), Span("رَّ", Hue.IDGHAM),
    ),
)

private fun tjTajweed5() = tjLesson(
    "tajweed-5", "The linking hamzah ٱ", "হামযাতুল ওয়াসল ٱ", "Know when ٱ is read and when it is silent.", "ٱ কখন পড়া হয় আর কখন হয় না তা জানা।",
    tjTeach(
        "Silent when you link", "মিলিয়ে পড়লে উহ্য",
        "See ٱ with a sound before it. Skip ٱ and join that sound to the next letter. It sounds like bismi-llāhi.",
        "ٱ দেখুন, তার আগে একটি ধ্বনি আছে। ٱ বাদ দিয়ে আগের ধ্বনি পরের হরফে মেলান। শোনাবে বিসমিল্লাহি।",
        "بِسْمِ ٱللَّهِ", spans = listOf(Span("ٱ", Hue.SILENT)),
    ),
    tjTeach(
        "Starting on ٱ", "ٱ দিয়ে শুরু করলে",
        "Now you start on ٱ, so it needs a vowel. With ال, say a. In a command verb, look at the third letter: ḍammah there gives u, otherwise say i.",
        "এবার ٱ দিয়েই শুরু, তাই স্বর লাগবে। ال হলে আ পড়ুন। আদেশসূচক ক্রিয়ায় তৃতীয় হরফ দেখুন: সেখানে পেশ থাকলে উ, না হলে ই।",
        examples = listOf(
            tjE("ٱلْحَمْدُ", "1:2:1", "ال: start with a", "ال: আ দিয়ে শুরু", Span("ٱ", Hue.FOCUS)),
            tjE("ٱدْخُلِ", "36:26:2", "Third letter has ḍammah: ud-khuli", "তৃতীয় হরফে পেশ: উদখুলি", Span("ٱ", Hue.FOCUS), Span("خُ", Hue.DAMMA)),
            tjE("ٱهْدِنَا", "1:6:1", "Third letter has kasrah: ih-dinā", "তৃতীয় হরফে যের: ইহদিনা", Span("ٱ", Hue.FOCUS), Span("دِ", Hue.KASRA)),
        ),
    ),
    tjTeach(
        "A long vowel gets short", "দীর্ঘ স্বর ছোট হয়",
        "Fī ends in a long ī, and ٱ follows. Skip both yāʾ and ٱ, and keep a short i. It sounds like fil-ʿuqadi.",
        "ফী-এর শেষে দীর্ঘ ঈ, পরে ٱ। ইয়া ও ٱ দুটোই বাদ দিয়ে ছোট ই রাখুন। শোনাবে ফিল-উক্বাদি।",
        "فِي ٱلْعُقَدِ", spans = listOf(Span("ي", Hue.SILENT), Span("ٱ", Hue.SILENT)),
    ),
    tjPick(
        "You start reading here. What is the first sound?", "এখান থেকে পড়া শুরু করলেন। প্রথম ধ্বনি কী?", 2,
        listOf(
            tjO("a", "আ", "Starting with a is for ال. This word is a verb.", "আ দিয়ে শুরু হয় ال। এই শব্দটি ক্রিয়া।"),
            tjO("u", "উ", "U needs ḍammah on the third letter. Here it has fatḥah.", "উ হতে তৃতীয় হরফে পেশ লাগে। এখানে যবর আছে।"),
            tjO("i", "ই", "Right. The third letter, rāʾ, has fatḥah: iqraʾ.", "ঠিক। তৃতীয় হরফ রা-তে যবর: ইক্বরা।"),
        ),
        "ٱقْرَأْ", "96:1:1", listOf(Span("ٱ", Hue.FOCUS)),
    ),
    tjTap(
        "You read both words together. Tap the letter you skip as a linking hamzah.", "দুটি শব্দ মিলিয়ে পড়ছেন। যে হামযাতুল ওয়াসল বাদ যায় তাতে চাপ দিন।", "بِحَمْدِ رَبِّكَ وَٱسْتَغْفِرْهُ",
        "Wa comes before ٱ, so go straight to sīn: was-taghfirhu.", "ٱ-এর আগে ওয়া আছে, তাই সরাসরি সীনে যান: ওয়াস-তাগফিরহু।",
        Span("ٱ", Hue.SILENT),
    ),
    tjMatch(
        "You start on each word. Match the first sound.", "প্রতিটি শব্দ দিয়ে শুরু করছেন। প্রথম ধ্বনি মেলান।",
        tjE("ٱلْفَلَقِ", "113:1:4", "a", "আ", Span("ٱ", Hue.FOCUS)),
        tjE("ٱهْدِنَا", "1:6:1", "i", "ই", Span("ٱ", Hue.FOCUS)),
        tjE("ٱدْخُلِ", "36:26:2", "u", "উ", Span("ٱ", Hue.FOCUS)),
    ),
    tjPick(
        "How do these words link?", "শব্দ দুটি মিলিয়ে কীভাবে পড়বেন?", 0,
        listOf(
            tjO("rabbika-lladhī", "রাব্বিকাল্লাযী", "Right. The a of ka joins the doubled lām.", "ঠিক। কা-এর আ দ্বিগুণ লামের সঙ্গে মেলে।"),
            tjO("rabbika, alladhī", "রাব্বিকা, আল্লাযী", "This sounds ٱ after a vowel. When linking, ٱ is silent.", "এতে স্বরের পরে ٱ পড়া হয়েছে। মিলিয়ে পড়লে ٱ উহ্য।"),
            tjO("rabbik-lladhī", "রাব্বিক-ল্লাযী", "This drops the fatḥah of kāf. Only ٱ is dropped.", "এতে কাফের যবর বাদ গেছে। শুধু ٱ বাদ যায়।"),
        ),
        "رَبِّكَ ٱلَّذِي", spans = listOf(Span("ٱ", Hue.FOCUS)),
    ),
    tjBuild(
        "Start with i, then link: ihdinaṣ-ṣirāṭal-mustaqīm. This is 1:6.", "ই দিয়ে শুরু করে মিলিয়ে পড়ুন: ইহদিনাস-সিরাতাল-মুস্তাক্বীম। এটি ১:৬ আয়াত।",
        "ٱهْدِنَا", "ٱلصِّرَٰطَ", "ٱلْمُسْتَقِيمَ",
    ),
    tjSpeak(
        "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", null, "Read the first ٱ as i. Skip the next two.", "প্রথম ٱ পড়ুন ই। পরের দুটি বাদ দিন।",
        Span("ٱ", Hue.FOCUS), Span("ٱ", Hue.SILENT, 1), Span("ٱ", Hue.SILENT, 2),
    ),
)

private fun tjTajweed6() = tjLesson(
    "tajweed-6", "The lām in Allah", "আল্লাহ শব্দের লাম", "Make this lām heavy or light.", "এই লাম মোটা বা চিকন করা।",
    tjTeach(
        "Heavy after a or u", "আ বা উ-এর পরে মোটা",
        "Look at the vowel before the name Allah. It is fatḥah or ḍammah. Raise the back of the tongue: the l sounds full.",
        "আল্লাহ শব্দের আগের স্বর দেখুন। যবর বা পেশ আছে। জিহ্বার গোড়া উঁচু করুন: লাম ভরাট শোনায়।",
        examples = listOf(
            tjE("هُوَ ٱللَّهُ", null, "After fatḥah: heavy", "যবরের পরে: মোটা", Span("للَّ", Hue.HEAVY)),
            tjE("نَصْرُ ٱللَّهِ", null, "After ḍammah: heavy", "পেশের পরে: মোটা", Span("للَّ", Hue.HEAVY)),
        ),
        place = Place.TONGUE_BACK,
    ),
    tjTeach(
        "Light after i", "ই-এর পরে চিকন",
        "The vowel before the name is kasrah. Keep the tongue low. The l sounds thin, as in lillāh.",
        "শব্দের আগের স্বর যের। জিহ্বা নিচু রাখুন। লাম পাতলা শোনায়, যেমন লিল্লাহ।",
        examples = listOf(
            tjE("بِسْمِ ٱللَّهِ", null, "After kasrah: light", "যেরের পরে: চিকন", Span("للَّ", Hue.LIGHT)),
            tjE("لِلَّهِ", "1:2:2", "After kasrah: light", "যেরের পরে: চিকন", Span("لَّ", Hue.LIGHT)),
        ),
    ),
    tjTeach(
        "Starting with the name", "এই শব্দ দিয়ে শুরু",
        "You start on ٱللَّهُ, so you say a first. That a makes the lām heavy.",
        "ٱللَّهُ দিয়ে শুরু করলে আগে আ পড়েন। ওই আ-এর জন্য লাম মোটা হয়।",
        "ٱللَّهُ", "112:2:1", listOf(Span("للَّ", Hue.HEAVY)),
    ),
    tjPick(
        "Heavy or light lām?", "লাম মোটা না চিকন?", 1,
        listOf(
            tjO("Heavy, because it is Allah", "মোটা, কারণ শব্দটি আল্লাহ", "The name alone does not decide. Check the vowel before it.", "শুধু শব্দ দেখে ঠিক হয় না। আগের স্বর দেখুন।"),
            tjO("Light, because of kasrah before it", "চিকন, কারণ আগে যের", "Right. Dīni ends in i, so the lām is light.", "ঠিক। দীনি শেষ হয় ই দিয়ে, তাই লাম চিকন।"),
            tjO("Light, because of kasrah on hāʾ", "চিকন, কারণ হা-তে যের", "The vowel after the lām does not matter. Look before it.", "লামের পরের স্বর দেখা হয় না। আগেরটি দেখুন।"),
        ),
        "دِينِ ٱللَّهِ", spans = listOf(Span("للَّ", Hue.FOCUS)),
    ),
    tjListen(
        1, "Bi comes first, so the lām is light: billāhi.", "আগে বি আছে, তাই লাম চিকন: বিল্লাহি।",
        tjE("وَٱللَّهُ", "85:9:6", "Heavy", "মোটা"),
        tjE("بِٱللَّهِ", "85:8:7", "Light, starts with bi", "চিকন, বি দিয়ে শুরু"),
        tjE("لِلَّهِ", "1:2:2", "Light, starts with li", "চিকন, লি দিয়ে শুরু"),
    ),
    tjTap(
        "Tap the vowel-carrying letter that makes this lām heavy.", "যে হরফের স্বরের জন্য এই লাম মোটা হয় তাতে চাপ দিন।", "رَسُولُ ٱللَّهِ",
        "The lām of rasūlu has ḍammah and comes just before the name.", "রাসূলু-এর লামে পেশ, আর এটি আল্লাহ শব্দের ঠিক আগে।",
        Span("لُ", Hue.HEAVY),
    ),
    tjMatch(
        "Match each phrase to its lām.", "প্রতিটি বাক্যাংশের লাম মেলান।",
        tjE("هُوَ ٱللَّهُ", null, "Heavy after fatḥah", "যবরের পরে মোটা", Span("للَّ", Hue.HEAVY)),
        tjE("نَارُ ٱللَّهِ", null, "Heavy after ḍammah", "পেশের পরে মোটা", Span("للَّ", Hue.HEAVY)),
        tjE("بِسْمِ ٱللَّهِ", null, "Light after kasrah", "যেরের পরে চিকন", Span("للَّ", Hue.LIGHT)),
    ),
    tjPick(
        "Which one has a heavy lām?", "কোনটিতে লাম মোটা?", 2,
        listOf(
            tjA("لِلَّهِ", "The first lām has kasrah, so the next one is light.", "প্রথম লামে যের, তাই পরেরটি চিকন।"),
            tjA("قُلْ", "This lām is not in the name Allah. Other lāms stay light.", "এই লাম আল্লাহ শব্দের নয়। অন্য লাম চিকন থাকে।"),
            tjA("وَٱللَّهُ", "Right. Wa has fatḥah before the name.", "ঠিক। শব্দের আগে ওয়া-তে যবর আছে।"),
        ),
    ),
    tjSpeak(
        "بِسْمِ ٱللَّهِ", null, "Mi comes before the name. Keep the lām thin.", "শব্দের আগে মি আছে। লাম পাতলা রাখুন।", Span("للَّ", Hue.LIGHT),
    ),
)

private fun tjTajweed7() = tjLesson(
    "tajweed-7", "Heavy and light rāʾ", "মোটা ও চিকন রা", "Use the vowel to choose the r sound.", "স্বর দেখে রা-এর ধ্বনি ঠিক করা।",
    tjTeach(
        "Fatḥah or ḍammah: heavy", "যবর বা পেশ: মোটা",
        "See fatḥah or ḍammah on rāʾ. Raise the back of the tongue as you tap the tip. The r sounds full.",
        "রা-এর ওপর যবর বা পেশ দেখুন। ডগা লাগানোর সময় জিহ্বার গোড়া উঁচু করুন। রা ভরাট শোনায়।",
        examples = listOf(
            tjE("رَبِّ", "1:2:3", "Fatḥah: heavy", "যবর: মোটা", Span("رَ", Hue.HEAVY)),
            tjE("نَصْرُ", "110:1:3", "Ḍammah: heavy", "পেশ: মোটা", Span("رُ", Hue.HEAVY)),
        ),
        place = Place.TONGUE_TIP_GUM,
    ),
    tjTeach(
        "Kasrah: light", "যের: চিকন",
        "See kasrah under rāʾ. Keep the back of the tongue low. The r sounds thin.",
        "রা-এর নিচে যের দেখুন। জিহ্বার গোড়া নিচু রাখুন। রা পাতলা শোনায়।",
        "رِحْلَةَ", "106:2:2", listOf(Span("رِ", Hue.LIGHT)),
    ),
    tjTeach(
        "Sukūn: look before it", "সুকূন: আগের হরফ দেখুন",
        "Rāʾ has no vowel, so use the vowel before it. Fatḥah or ḍammah makes it heavy. Kasrah usually makes it light.",
        "রা-তে স্বর নেই, তাই আগের স্বর দেখুন। যবর বা পেশ থাকলে মোটা। যের থাকলে সাধারণত চিকন।",
        examples = listOf(
            tjE("تَرْمِيهِم", "105:4:1", "Fatḥah before: heavy", "আগে যবর: মোটা", Span("رْ", Hue.HEAVY)),
            tjE("فِرْعَوْنَ", "85:18:1", "Kasrah before: light", "আগে যের: চিকন", Span("رْ", Hue.LIGHT)),
        ),
    ),
    tjTeach(
        "One exception to know", "একটি ব্যতিক্রম",
        "Kasrah comes before rāʾ, but heavy ṣād follows in the same word. Keep the r heavy: mirṣād. Ask your teacher about other special cases.",
        "রা-এর আগে যের, কিন্তু একই শব্দে পরে মোটা হরফ সোয়াদ। রা মোটা রাখুন: মিরসাদ। অন্য ব্যতিক্রম শিক্ষকের কাছে জেনে নিন।",
        "لَبِٱلْمِرْصَادِ", "89:14:3", listOf(Span("رْ", Hue.HEAVY)),
    ),
    tjPick(
        "Why is this rāʾ light?", "এই রা চিকন কেন?", 0,
        listOf(
            tjO("It has sukūn after kasrah", "যেরের পরে সুকূন আছে", "Right. Fi comes before it, and ʿayn is not a heavy letter.", "ঠিক। আগে ফি আছে, আর আইন মোটা হরফ নয়।"),
            tjO("Every rāʾ with sukūn is light", "সুকূনযুক্ত সব রা চিকন", "Sukūn alone does not decide. After fatḥah it is heavy.", "শুধু সুকূন দেখে ঠিক হয় না। যবরের পরে এটি মোটা।"),
            tjO("ʿAyn has fatḥah", "আইনে যবর আছে", "That vowel comes after rāʾ. Use the vowel before it.", "ওই স্বর রা-এর পরে। আগের স্বর দেখুন।"),
        ),
        "فِرْعَوْنَ", "85:18:1", listOf(Span("رْ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the light rāʾ.", "চিকন রা-তে চাপ দিন।", "تَجْرِي مِن تَحْتِهَا ٱلْأَنْهَٰرُ",
        "The first rāʾ has kasrah, so it is light. The last has ḍammah, so it is heavy when you read on.", "প্রথম রা-তে যের, তাই চিকন। শেষেরটিতে পেশ, তাই মিলিয়ে পড়লে মোটা।",
        Span("رِ", Hue.LIGHT),
    ),
    tjListen(
        2, "The word starts with ri, so the r is light: riḥlata.", "শব্দটি রি দিয়ে শুরু, তাই রা চিকন: রিহলাতা।",
        tjE("رَبِّ", "1:2:3", "Heavy ra", "মোটা রা"),
        tjE("نَصْرُ", "110:1:3", "Heavy ru", "মোটা রু"),
        tjE("رِحْلَةَ", "106:2:2", "Light ri", "চিকন রি"),
    ),
    tjMatch(
        "Match each rāʾ to its reason.", "প্রতিটি রা-এর কারণ মেলান।",
        tjE("ٱلرَّحِيمِ", "1:1:4", "Heavy: it has fatḥah", "মোটা: নিজের যবর", Span("رَّ", Hue.HEAVY)),
        tjE("ٱلْأَرْضُ", "99:1:3", "Heavy: fatḥah before sukūn", "মোটা: সুকূনের আগে যবর", Span("رْ", Hue.HEAVY)),
        tjE("تَجْرِي", "98:8:6", "Light: it has kasrah", "চিকন: নিজের যের", Span("رِ", Hue.LIGHT)),
    ),
    tjPick(
        "Which word has a light rāʾ?", "কোন শব্দে রা চিকন?", 1,
        listOf(
            tjA("رَبُّكَ", "Rāʾ has fatḥah, so it is heavy.", "রা-তে যবর, তাই মোটা।"),
            tjA("غَيْرِ", "Right. Rāʾ has kasrah when you read on.", "ঠিক। মিলিয়ে পড়লে রা-তে যের আছে।"),
            tjA("تَرْمِيهِم", "Rāʾ has sukūn after fatḥah, so it is heavy.", "যবরের পরে রা-তে সুকূন, তাই মোটা।"),
        ),
    ),
    tjSpeak("ٱلْأَرْضُ", "99:1:3", "Raise the back of the tongue for r.", "রা পড়তে জিহ্বার গোড়া উঁচু করুন।", Span("رْ", Hue.HEAVY)),
)

private fun tjTajweed8() = tjLesson(
    "tajweed-8", "The natural stretch", "মাদে তবয়ি", "Hold ā, ī and ū for 2 counts.", "আ, ঈ ও ঊ ২ হরকত টানা।",
    tjTeach(
        "What is a count?", "এক হরকত কতটুকু?",
        "Say ba at your reading speed. That short vowel is 1 count. Now hold it twice as long: bā is 2 counts.",
        "আপনার পড়ার গতিতে বা (ছোট) বলুন। ওই ছোট স্বর ১ হরকত। এবার দ্বিগুণ টানুন: বা-আ হলো ২ হরকত।",
    ),
    tjTeach(
        "Three stretch pairs", "মাদের তিন জোড়া",
        "See a vowel followed by its matching letter: fatḥah and ا, kasrah and ي, ḍammah and و. Hold for 2 counts. It sounds like ā, ī or ū.",
        "স্বরের পরে তার মিলের হরফ দেখুন: যবর ও ا, যের ও ي, পেশ ও و। ২ হরকত টানুন। শোনাবে আ, ঈ বা ঊ।",
        examples = listOf(
            tjE("قَالَ", "83:13:5", "ā: qāla", "আ: ক্বালা", Span("ا", Hue.MADD_2)),
            tjE("ٱلْفِيلِ", "105:1:7", "ī: al-fīli", "ঈ: আল-ফীলি", Span("ي", Hue.MADD_2)),
            tjE("يَقُولُ", "89:24:1", "ū: yaqūlu", "ঊ: ইয়াক্বূলু", Span("و", Hue.MADD_2)),
        ),
    ),
    tjTeach(
        "The vowel must match", "স্বর মিলতে হবে",
        "Here yāʾ comes after fatḥah, not kasrah. Do not stretch it when reading on. Glide: quray-shin.",
        "এখানে ইয়া এসেছে যবরের পরে, যেরের পরে নয়। মিলিয়ে পড়লে টানবেন না। মিশিয়ে পড়ুন: ক্বুরাইশিন।",
        "قُرَيْشٍ", "106:1:2", listOf(Span("يْ", Hue.FOCUS)),
    ),
    tjPick(
        "How long is the ū here?", "এখানে ঊ কতক্ষণ টানবেন?", 1,
        listOf(
            tjO("1 count", "১ হরকত", "One count is a short u. Here wāw lengthens it.", "এক হরকত মানে ছোট উ। এখানে ওয়াও সেটিকে দীর্ঘ করে।"),
            tjO("2 counts", "২ হরকত", "Right. Ḍammah meets wāw, with no hamzah or sukūn next.", "ঠিক। পেশের পরে ওয়াও, আর তার পরে হামযা বা সুকূন নেই।"),
            tjO("6 counts", "৬ হরকত", "Six counts need a shaddah or fixed sukūn after the stretch.", "৬ হরকতের জন্য মাদের পরে শাদ্দা বা স্থায়ী সুকূন লাগে।"),
        ),
        "أَعُوذُ", "113:1:2", listOf(Span("و", Hue.FOCUS)),
    ),
    tjTap(
        "Tap both stretch letters.", "মাদের দুটি হরফে চাপ দিন।", "فِيهَا",
        "Yāʾ follows kasrah: fī. Alif follows fatḥah: hā. Each gets 2 counts.", "যেরের পরে ইয়া: ফী। যবরের পরে আলিফ: হা। প্রতিটি ২ হরকত।",
        Span("ي", Hue.MADD_2), Span("ا", Hue.MADD_2),
    ),
    tjListen(
        0, "You hear a long ī in the middle: al-fīli.", "মাঝে দীর্ঘ ঈ শোনা যায়: আল-ফীলি।",
        tjE("ٱلْفِيلِ", "105:1:7", "Long ī", "দীর্ঘ ঈ"),
        tjE("قَالَ", "83:13:5", "Long ā", "দীর্ঘ আ"),
        tjE("يَقُولُ", "89:24:1", "Long ū", "দীর্ঘ ঊ"),
    ),
    tjMatch(
        "Match each word to its vowel.", "প্রতিটি শব্দের স্বর মেলান।",
        tjE("كَانَ", "110:3:6", "Long ā", "দীর্ঘ আ", Span("ا", Hue.MADD_2)),
        tjE("دِينِ", "110:2:5", "Long ī", "দীর্ঘ ঈ", Span("ي", Hue.MADD_2)),
        tjE("أَعُوذُ", "113:1:2", "Long ū", "দীর্ঘ ঊ", Span("و", Hue.MADD_2)),
        tjE("خَلَقَ", "113:2:4", "No stretch", "মাদ নেই"),
    ),
    tjPick(
        "Which word has a 2-count stretch when you read on?", "মিলিয়ে পড়লে কোন শব্দে ২ হরকত মাদ আছে?", 2,
        listOf(
            tjA("كَيْفَ", "Yāʾ follows fatḥah, so it is a glide, not ī.", "যবরের পরে ইয়া, তাই এটি মিশ্র ধ্বনি, ঈ নয়।"),
            tjA("خَلَقَ", "All three vowels are short. No stretch letter follows.", "তিনটি স্বরই ছোট। মাদের কোনো হরফ নেই।"),
            tjA("صُدُورِ", "Right. Ḍammah meets wāw: ṣudūri.", "ঠিক। পেশের পরে ওয়াও: সুদূরি।"),
        ),
    ),
    tjSpeak("فِيهَا", "97:4:4", "Hold fī for 2 counts and hā for 2 counts.", "ফী ২ হরকত, হা ২ হরকত টানুন।", Span("ي", Hue.MADD_2), Span("ا", Hue.MADD_2)),
)

// Stage 3: stretching and stopping

private fun tjStretch1() = tjLesson(
    "stretch-1", "Two counts, small letters", "২ হরকত ও ছোট হরফ", "Read small ٰ ۥ ۦ as long vowels.", "ছোট ٰ ۥ ۦ দীর্ঘ স্বর হিসেবে পড়া।",
    tjTeach(
        "Small alif", "খাড়া যবর",
        "See the small upright alif ٰ. Read it like a full alif and hold for 2 counts. It sounds like mā-liki.",
        "ছোট খাড়া আলিফ ٰ দেখুন। পুরো আলিফের মতো ২ হরকত টানুন। শোনাবে মা-লিকি।",
        "مَٰلِكِ", "1:4:1", listOf(Span("مَٰ", Hue.MADD_2)),
    ),
    tjTeach(
        "Small wāw and yāʾ", "ছোট ওয়াও ও ইয়া",
        "See a small ۥ or ۦ after the final hāʾ. Hold hū or hī for 2 counts when you read on.",
        "শেষের হা-এর পরে ছোট ۥ বা ۦ দেখুন। মিলিয়ে পড়লে হূ বা হী ২ হরকত টানুন।",
        examples = listOf(
            tjE("إِنَّهُۥ", "110:3:5", "Small wāw: innahū", "ছোট ওয়াও: ইন্নাহূ", Span("ۥ", Hue.MADD_2)),
            tjE("بِهِۦ", "100:4:2", "Small yāʾ: bihī", "ছোট ইয়া: বিহী", Span("ۦ", Hue.MADD_2)),
        ),
    ),
    tjTeach(
        "Stopping removes it", "থামলে বাদ যায়",
        "You stop on this word. Drop the small wāw and the ḍammah, and end on h. It sounds like innah.",
        "এই শব্দে থামলেন। ছোট ওয়াও ও পেশ বাদ দিয়ে হ্‌ দিয়ে শেষ করুন। শোনাবে ইন্নাহ।",
        "إِنَّهُۥ", spans = listOf(Span("ۥ", Hue.SILENT)),
    ),
    tjPick(
        "You read on after this word. How does it end?", "এই শব্দের পর না থেমে পড়ছেন। শেষটা কেমন?", 0,
        listOf(
            tjO("hī for 2 counts", "হী, ২ হরকত", "Right. The small yāʾ lengthens the i.", "ঠিক। ছোট ইয়া যেরকে দীর্ঘ করে।"),
            tjO("hi for 1 count", "হি, ১ হরকত", "That reads only the kasrah and misses the small yāʾ.", "এতে শুধু যের পড়া হয়, ছোট ইয়া বাদ পড়ে।"),
            tjO("h with no vowel", "হ্‌, স্বর ছাড়া", "That is the ending when you stop. Here you read on.", "থামলে এমন হয়। এখানে আপনি পড়ে যাচ্ছেন।"),
        ),
        "رَبِّهِۦ", "87:15:3", listOf(Span("ۦ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the small letter that makes hū long.", "যে ছোট হরফ হূ দীর্ঘ করে তাতে চাপ দিন।", "إِنَّهُۥ كَانَ",
        "The small wāw follows hāʾ with ḍammah: innahū kāna.", "পেশযুক্ত হা-এর পরে ছোট ওয়াও: ইন্নাহূ কানা।",
        Span("ۥ", Hue.MADD_2),
    ),
    tjListen(
        2, "You hear a short la, then a long hū: lahū.", "ছোট লা, তারপর দীর্ঘ হূ শোনা যায়: লাহূ।",
        tjE("بِهِۦ", "100:4:2", "bihī", "বিহী"),
        tjE("رَبِّهِۦ", "87:15:3", "rabbihī", "রাব্বিহী"),
        tjE("لَهُۥ", "85:9:2", "lahū", "লাহূ"),
    ),
    tjMatch(
        "Match each word to its long part.", "প্রতিটি শব্দের দীর্ঘ অংশ মেলান।",
        tjE("مَٰلِكِ", "1:4:1", "mā", "মা", Span("مَٰ", Hue.MADD_2)),
        tjE("مَالَهُۥ", "92:18:3", "mā and hū", "মা ও হূ", Span("ا", Hue.MADD_2), Span("ۥ", Hue.MADD_2)),
        tjE("لِرَبِّهِۦ", "100:6:3", "hī", "হী", Span("ۦ", Hue.MADD_2)),
    ),
    tjPick(
        "Which word ends in a short hu when you read on?", "মিলিয়ে পড়লে কোন শব্দের শেষে ছোট হু?", 1,
        listOf(
            tjA("إِنَّهُۥ", "A small wāw follows hāʾ, so hū is long.", "হা-এর পরে ছোট ওয়াও আছে, তাই হূ দীর্ঘ।"),
            tjA("عَنْهُ", "Right. No small wāw follows, so hu gets 1 count.", "ঠিক। পরে ছোট ওয়াও নেই, তাই হু ১ হরকত।"),
            tjA("مَالَهُۥ", "The small wāw makes this hū long.", "ছোট ওয়াও এই হূ-কে দীর্ঘ করে।"),
        ),
    ),
    tjSpeak("لِرَبِّهِۦ", "100:6:3", "Hold hī for 2 counts.", "হী ২ হরকত টানুন।", Span("ۦ", Hue.MADD_2)),
)

private fun tjStretch2() = tjLesson(
    "stretch-2", "Connected stretch", "মাদে মুত্তাসিল", "Hold 4 or 5 counts before hamzah in one word.", "একই শব্দে হামযার আগে ৪ বা ৫ হরকত টানা।",
    tjTeach(
        "Wave, then hamzah", "ঢেউ, তারপর হামযা",
        "See the wave ٓ on the stretch letter, with ء after it in the same word. Hold for 4 or 5 counts, then close the throat for hamzah.",
        "মাদের হরফে ঢেউ ٓ দেখুন, একই শব্দে তার পরে ء। ৪ বা ৫ হরকত টেনে গলা বন্ধ করে হামযা পড়ুন।",
        "جَآءَ", "110:1:2", listOf(Span("آ", Hue.MADD_LONG)),
    ),
    tjTeach(
        "4 or 5?", "৪ নাকি ৫?",
        "This course follows Ḥafṣ from ʿĀṣim by the Shāṭibiyyah route. Both 4 and 5 are taught there. Follow your teacher and keep one length for the whole reading.",
        "এই কোর্স শাতিবিয়্যাহর তরিকায় হাফস আন আসিমের পাঠ অনুসরণ করে। সেখানে ৪ ও ৫ দুটিই পড়ানো হয়। শিক্ষককে অনুসরণ করুন এবং পুরো তিলাওয়াতে একই মাপ রাখুন।",
    ),
    tjTeach(
        "Hamzah can sit on a letter", "হামযা হরফের ওপরও বসে",
        "Look for ء, or for hamzah on another letter, as in ئ. Hold the stretch before it.",
        "ء খুঁজুন, অথবা অন্য হরফের ওপর হামযা, যেমন ئ। তার আগের মাদ টানুন।",
        examples = listOf(
            tjE("ٱلسَّآئِلَ", "93:10:2", "as-sāāāā-ila", "আস-সা---ইলা", Span("آ", Hue.MADD_LONG)),
            tjE("ٱلْمَلَٰٓئِكَةُ", "97:4:2", "Small alif with a wave", "ঢেউসহ খাড়া যবর", Span("لَٰٓ", Hue.MADD_LONG)),
            tjE("ٱلشِّتَآءِ", "106:2:3", "Hamzah at the end", "শেষে হামযা", Span("آ", Hue.MADD_LONG)),
        ),
    ),
    tjPick(
        "How long do you hold this ā?", "এই আ কতক্ষণ টানবেন?", 2,
        listOf(
            tjO("2 counts", "২ হরকত", "Two counts are for a plain stretch. Hamzah follows this one.", "২ হরকত সাধারণ মাদের জন্য। এখানে পরে হামযা আছে।"),
            tjO("6 counts", "৬ হরকত", "Necessary stretch needs shaddah or fixed sukūn next. Here it is hamzah.", "মাদে লাযিমে পরে শাদ্দা বা স্থায়ী সুকূন লাগে। এখানে হামযা।"),
            tjO("4 or 5 counts", "৪ বা ৫ হরকত", "Right. The hamzah is in the same word.", "ঠিক। হামযা একই শব্দে আছে।"),
        ),
        "وَرَآئِهِم", "85:20:3", listOf(Span("آ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the letter you stretch for 4 or 5 counts.", "যে হরফ ৪ বা ৫ হরকত টানবেন তাতে চাপ দিন।", "وَٱلسَّمَآءِ ذَاتِ ٱلْبُرُوجِ",
        "Alif has a wave and hamzah follows. The ā of dhāti has no hamzah, so it gets 2 counts.", "আলিফে ঢেউ, পরে হামযা। যাতি-এর আ-এর পরে হামযা নেই, তাই ২ হরকত।",
        Span("آ", Hue.MADD_LONG),
    ),
    tjListen(
        1, "You hear a long ā, then i after a small catch: as-sāʾila.", "দীর্ঘ আ, তারপর গলার ছোট বাধা দিয়ে ই শোনা যায়: আস-সা-ইলা।",
        tjE("جَآءَ", "110:1:2", "jāʾa", "জাআ"),
        tjE("ٱلسَّآئِلَ", "93:10:2", "as-sāʾila", "আস-সাইলা"),
        tjE("قَالَ", "83:13:5", "qāla, 2 counts", "ক্বালা, ২ হরকত"),
    ),
    tjMatch(
        "Match each word to its length.", "প্রতিটি শব্দের মাপ মেলান।",
        tjE("جَآءَ", "110:1:2", "4 or 5: hamzah follows", "৪ বা ৫: পরে হামযা", Span("آ", Hue.MADD_LONG)),
        tjE("كَانَ", "110:3:6", "2: no hamzah follows", "২: পরে হামযা নেই", Span("ا", Hue.MADD_2)),
        tjE("خَلَقَ", "113:2:4", "No stretch letter", "মাদের হরফ নেই"),
    ),
    tjPick(
        "Which word has a connected stretch?", "কোন শব্দে মাদে মুত্তাসিল আছে?", 0,
        listOf(
            tjA("يُرَآءُونَ", "Right. Alif with a wave meets hamzah inside the word.", "ঠিক। একই শব্দে ঢেউযুক্ত আলিফের পরে হামযা।"),
            tjA("أَعُوذُ", "The hamzah comes first, before the stretch. Look for one after it.", "হামযা এখানে শুরুতে, মাদের আগে। মাদের পরে হামযা খুঁজুন।"),
            tjA("ٱلدِّينِ", "Yāʾ stretches here, but nūn follows, not hamzah.", "এখানে ইয়াতে মাদ, কিন্তু পরে নূন, হামযা নয়।"),
        ),
    ),
    tjSpeak("جَآءَ", "110:1:2", "Count 4 or 5 on ā, then say a clear hamzah.", "আ-তে ৪ বা ৫ গুনে স্পষ্ট হামযা পড়ুন।", Span("آ", Hue.MADD_LONG)),
)

private fun tjStretch3() = tjLesson(
    "stretch-3", "Separated stretch", "মাদে মুনফাসিল", "Hold 4 or 5 counts before hamzah in the next word.", "পরের শব্দের হামযার আগে ৪ বা ৫ হরকত টানা।",
    tjTeach(
        "Hamzah starts the next word", "পরের শব্দের শুরুতে হামযা",
        "The first word ends in a stretch with a wave ٓ. The next word starts with hamzah. Hold for 4 or 5 counts, then read on.",
        "প্রথম শব্দের শেষে ঢেউ ٓ-সহ মাদ। পরের শব্দের শুরুতে হামযা। ৪ বা ৫ হরকত টেনে এগিয়ে যান।",
        "لَآ أَعْبُدُ", spans = listOf(Span("آ", Hue.MADD_LONG)),
    ),
    tjTeach(
        "If you stop between them", "মাঝখানে থামলে",
        "You stop after the first word, so no hamzah follows. Hold for only 2 counts.",
        "প্রথম শব্দের পরে থামলে আর হামযা থাকে না। তখন মাত্র ২ হরকত টানুন।",
        "إِنَّآ", spans = listOf(Span("آ", Hue.MADD_2)),
    ),
    tjTeach(
        "Other places it appears", "আরও যেখানে থাকে",
        "The wave can sit on yāʾ or on a small wāw. In يَٰٓأَيُّهَا the call word yā is joined in writing, but it still counts as a separate word.",
        "ঢেউ ইয়া বা ছোট ওয়াওয়ের ওপরও বসে। يَٰٓأَيُّهَا শব্দে ডাকার ইয়া একসঙ্গে লেখা, তবু এটি আলাদা শব্দ ধরা হয়।",
        examples = listOf(
            tjE("ٱلَّذِيٓ أَطْعَمَهُم", null, "Long ī before hamzah", "হামযার আগে দীর্ঘ ঈ", Span("يٓ", Hue.MADD_LONG)),
            tjE("مَالَهُۥٓ أَخْلَدَهُۥ", null, "Small wāw before hamzah", "হামযার আগে ছোট ওয়াও", Span("ۥٓ", Hue.MADD_LONG)),
            tjE("يَٰٓأَيُّهَا", "109:1:2", "Yā, then ayyuhā", "ইয়া, তারপর আইয়ুহা", Span("يَٰٓ", Hue.MADD_LONG)),
        ),
    ),
    tjPick(
        "Why is this a separated stretch?", "এটি মাদে মুনফাসিল কেন?", 1,
        listOf(
            tjO("There is no hamzah", "হামযা নেই", "There is one: it starts adrāka.", "হামযা আছে: আদরাকা শব্দের শুরুতে।"),
            tjO("The hamzah is in the next word", "হামযা পরের শব্দে", "Right. Mā ends one word and hamzah starts the next.", "ঠিক। মা দিয়ে এক শব্দ শেষ, হামযা দিয়ে পরের শব্দ শুরু।"),
            tjO("The hamzah is in the same word", "হামযা একই শব্দে", "That would be connected. Look at the space before adrāka.", "তাহলে মুত্তাসিল হতো। আদরাকা-এর আগের ফাঁক দেখুন।"),
        ),
        "وَمَآ أَدْرَىٰكَ", spans = listOf(Span("آ", Hue.FOCUS)),
    ),
    tjTap(
        "You read without stopping. Tap the letter you stretch for 4 or 5 counts.", "না থেমে পড়ছেন। যে হরফ ৪ বা ৫ হরকত টানবেন তাতে চাপ দিন।", "إِنَّآ أَعْطَيْنَٰكَ ٱلْكَوْثَرَ",
        "Alif ends innā, and hamzah starts the next word.", "ইন্না শেষ হয় আলিফে, পরের শব্দ শুরু হামযায়।",
        Span("آ", Hue.MADD_LONG),
    ),
    tjPick(
        "You stop on this word to breathe. How long is the ā?", "শ্বাস নিতে এই শব্দে থামলেন। আ কতক্ষণ?", 0,
        listOf(
            tjO("2 counts", "২ হরকত", "Right. Stopping cuts it off from the hamzah.", "ঠিক। থামলে পরের হামযার সঙ্গে সংযোগ থাকে না।"),
            tjO("4 or 5 counts", "৪ বা ৫ হরকত", "That length is for reading straight into the hamzah.", "সরাসরি হামযায় গেলে ওই মাপ লাগে।"),
            tjO("No stretch at all", "একদম টান নেই", "The alif is still there, so its natural 2 counts stay.", "আলিফ এখনো আছে, তাই স্বাভাবিক ২ হরকত থাকে।"),
        ),
        "وَلَآ", "109:3:1", listOf(Span("آ", Hue.FOCUS)),
    ),
    tjMatch(
        "Connected, separated or natural?", "মুত্তাসিল, মুনফাসিল নাকি তবয়ি?",
        tjE("وَٱلسَّمَآءِ", "85:1:1", "Connected", "মুত্তাসিল", Span("آ", Hue.MADD_LONG)),
        tjE("فِيٓ أَحْسَنِ", null, "Separated", "মুনফাসিল", Span("يٓ", Hue.MADD_LONG)),
        tjE("فِيهَا", "97:4:4", "Natural", "তবয়ি", Span("ي", Hue.MADD_2), Span("ا", Hue.MADD_2)),
    ),
    tjBuild(
        "Read innāāā aʿṭaynākal-kawthar without stopping. This is 108:1.", "না থেমে পড়ুন ইন্না--- আ‘তাইনাকাল-কাওছার। এটি ১০৮:১ আয়াত।",
        "إِنَّآ", "أَعْطَيْنَٰكَ", "ٱلْكَوْثَرَ",
    ),
    tjSpeak(
        "لَآ أَعْبُدُ مَا تَعْبُدُونَ", null, "Hold lā for 4 or 5 counts, and mā for 2.", "লা ৪ বা ৫ হরকত, মা ২ হরকত টানুন।",
        Span("آ", Hue.MADD_LONG),
    ),
)

private fun tjStretch4() = tjLesson(
    "stretch-4", "Necessary stretch", "মাদে লাযিম", "Hold 6 counts before shaddah or fixed sukūn.", "শাদ্দা বা স্থায়ী সুকূনের আগে ৬ হরকত টানা।",
    tjTeach(
        "Wave, then shaddah", "ঢেউ, তারপর শাদ্দা",
        "See the wave ٓ, then a letter with shaddah in the same word. Hold for 6 counts, then press into the doubled letter.",
        "ঢেউ ٓ দেখুন, একই শব্দে তার পরে শাদ্দাযুক্ত হরফ। ৬ হরকত টেনে দ্বিগুণ হরফে চাপ দিন।",
        "ٱلضَّآلِّينَ", "1:7:9", listOf(Span("آ", Hue.MADD_6), Span("لِّ", Hue.SHADDA)),
    ),
    tjTeach(
        "More words", "আরও শব্দ",
        "Find the wave, then the shaddah. Hold for 6 each time.",
        "আগে ঢেউ, তারপর শাদ্দা খুঁজুন। প্রতিবার ৬ হরকত টানুন।",
        examples = listOf(
            tjE("ٱلطَّآمَّةُ", "79:34:3", "6 counts, then mm", "৬ হরকত, তারপর দ্বিগুণ ম", Span("آ", Hue.MADD_6)),
            tjE("ٱلصَّآخَّةُ", "80:33:3", "6 counts, then khkh", "৬ হরকত, তারপর দ্বিগুণ খ", Span("آ", Hue.MADD_6)),
        ),
    ),
    tjTeach(
        "Letters that open a sūrah", "সূরার শুরুর হরফ",
        "Say the letter names: alif, lām, mīm. A wave marks lām and mīm: hold each for 6 counts. Alif has no wave, so do not stretch it.",
        "হরফের নাম পড়ুন: আলিফ, লাম, মীম। লাম ও মীমে ঢেউ আছে: প্রতিটি ৬ হরকত টানুন। আলিফে ঢেউ নেই, তাই টানবেন না।",
        "الٓمٓ", "2:1:1", listOf(Span("لٓ", Hue.MADD_6), Span("مٓ", Hue.MADD_6)),
    ),
    tjPick(
        "Why is this held for 6 counts?", "এটি ৬ হরকত কেন?", 2,
        listOf(
            tjO("Hamzah follows", "পরে হামযা", "The letter after alif is mīm. Hamzah would give 4 or 5.", "আলিফের পরে মীম। হামযা হলে ৪ বা ৫ হতো।"),
            tjO("The word is long", "শব্দটি লম্বা", "Word length does not matter. The letter after the stretch does.", "শব্দের দৈর্ঘ্য নয়, মাদের পরের হরফ দেখতে হয়।"),
            tjO("Shaddah follows", "পরে শাদ্দা", "Right. A doubled letter comes straight after the stretch.", "ঠিক। মাদের ঠিক পরে দ্বিগুণ হরফ আছে।"),
        ),
        "ٱلطَّآمَّةُ", "79:34:3", listOf(Span("آ", Hue.FOCUS)),
    ),
    tjTap(
        "Tap the letter you stretch for 6 counts.", "যে হরফ ৬ হরকত টানবেন তাতে চাপ দিন।", "عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ",
        "Alif has a wave, and doubled lām follows it.", "আলিফে ঢেউ, আর তার পরে দ্বিগুণ লাম।",
        Span("آ", Hue.MADD_6),
    ),
    tjListen(
        1, "You hear a very long ā, then a doubled kh: aṣ-ṣākhkhatu.", "খুব দীর্ঘ আ, তারপর দ্বিগুণ খ শোনা যায়: আস-সা-খখাতু।",
        tjE("ٱلضَّآلِّينَ", "1:7:9", "Doubled l", "দ্বিগুণ ল"),
        tjE("ٱلصَّآخَّةُ", "80:33:3", "Doubled kh", "দ্বিগুণ খ"),
        tjE("ٱلسَّآئِلَ", "93:10:2", "Hamzah", "হামযা"),
    ),
    tjMatch(
        "Match each word to its count.", "প্রতিটি শব্দের হরকত মেলান।",
        tjE("تَحَٰٓضُّونَ", "89:18:2", "6: shaddah follows", "৬: পরে শাদ্দা", Span("حَٰٓ", Hue.MADD_6)),
        tjE("ٱلشِّتَآءِ", "106:2:3", "4 or 5: hamzah follows", "৪ বা ৫: পরে হামযা", Span("آ", Hue.MADD_LONG)),
        tjE("مَٰلِكِ", "1:4:1", "2: neither follows", "২: কোনোটিই নেই", Span("مَٰ", Hue.MADD_2)),
    ),
    tjPick(
        "How do you read the alif here?", "এখানে আলিফ কীভাবে পড়বেন?", 0,
        listOf(
            tjO("Say “alif” with no long stretch", "“আলিফ” পড়ি, লম্বা টান ছাড়া", "Right. Its name has no stretch letter in the middle.", "ঠিক। এর নামের মাঝে মাদের হরফ নেই।"),
            tjO("Hold it for 6 counts", "৬ হরকত টানি", "Six counts are for lām and mīm, which carry the wave.", "৬ হরকত লাম ও মীমে, যেগুলোতে ঢেউ আছে।"),
            tjO("Skip it", "বাদ দিই", "Each letter here is read by its name, so alif is read too.", "এখানে প্রতিটি হরফ নাম ধরে পড়া হয়, তাই আলিফও পড়তে হয়।"),
        ),
        "الٓمٓ", "2:1:1", listOf(Span("ا", Hue.FOCUS)),
    ),
    tjSpeak(
        "ٱلضَّآلِّينَ", "1:7:9", "Count 6 on ā, then press into l.", "আ-তে ৬ গুনে লামে চাপ দিন।", Span("آ", Hue.MADD_6),
    ),
)

private fun tjStretch5() = tjLesson(
    "stretch-5", "How words end at a stop", "থামলে শব্দের শেষ", "Change the ending correctly when you stop.", "থামার সময় শব্দের শেষ ঠিকভাবে বদলানো।",
    tjTeach(
        "Drop the short vowel", "ছোট স্বর বাদ দিন",
        "The word ends in a, i or u, or in tanwīn ـٍ or ـٌ. When you stop, drop it and close on the last letter.",
        "শব্দের শেষে যবর, যের, পেশ, অথবা দুই যের বা দুই পেশ। থামলে তা বাদ দিয়ে শেষ হরফে সুকূন করুন।",
        examples = listOf(
            tjE("ٱلْبَلَدِ", null, "Stop: al-balad", "থামলে: আল-বালাদ", Span("دِ", Hue.SUKUN)),
            tjE("عَلَقٍ", null, "Stop: ʿalaq", "থামলে: আলাক্ব", Span("قٍ", Hue.SUKUN)),
        ),
    ),
    tjTeach(
        "ـًا becomes ā", "ـًا হয়ে যায় আ",
        "The word ends in two fatḥahs with alif. When you stop, drop the n and hold ā for 2 counts. It sounds like yusrā.",
        "শব্দের শেষে দুই যবর ও আলিফ। থামলে ন বাদ দিয়ে আ ২ হরকত টানুন। শোনাবে ইউসরা।",
        "يُسْرًا", spans = listOf(Span("رًا", Hue.MADD_2)),
    ),
    tjTeach(
        "ة becomes h", "ة হয়ে যায় হ",
        "The word ends in round tāʾ. When you stop, do not say t. End on a soft h: al-qāriʿah.",
        "শব্দের শেষে গোল তা। থামলে ত পড়বেন না। হালকা হ্‌ দিয়ে শেষ করুন: আল-ক্বারিআহ।",
        "ٱلْقَارِعَةُ", spans = listOf(Span("ةُ", Hue.FOCUS)),
    ),
    tjTeach(
        "Stretch at a stop", "মাদে আরিয লিস-সুকূন",
        "A stretch letter sits just before the last letter. When you stop, hold it for 2, 4 or 6 counts. Pick one length with your teacher and keep it.",
        "শেষ হরফের ঠিক আগে মাদের হরফ। থামলে ২, ৪ বা ৬ হরকত টানুন। শিক্ষকের সঙ্গে একটি মাপ ঠিক করে সেটিই রাখুন।",
        "ٱلْعَٰلَمِينَ", spans = listOf(Span("ي", Hue.FOCUS)),
    ),
    tjPick(
        "You stop on this word. How does it end?", "এই শব্দে থামলেন। শেষটা কেমন?", 1,
        listOf(
            tjO("al-ḥuṭamat", "আল-হুতামাত", "This keeps the t. At a stop, ة sounds like h.", "এতে ত রয়ে গেছে। থামলে ة হ্‌ হয়ে যায়।"),
            tjO("al-ḥuṭamah", "আল-হুতামাহ", "Right. The i drops and ة becomes h.", "ঠিক। যের বাদ যায় আর ة হ্‌ হয়।"),
            tjO("al-ḥuṭamati", "আল-হুতামাতি", "This is the ending when you read on.", "না থেমে পড়লে এমন হয়।"),
        ),
        "ٱلْحُطَمَةِ", "104:4:4", listOf(Span("ةِ", Hue.FOCUS)),
    ),
    tjTap(
        "You stop at the end. Tap the letter you can hold for 2, 4 or 6 counts.", "শেষে থামবেন। যে হরফ ২, ৪ বা ৬ হরকত টানা যায় তাতে চাপ দিন।", "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
        "Yāʾ comes just before the final nūn, which loses its vowel at the stop.", "শেষের নূনের ঠিক আগে ইয়া, আর থামলে নূনের স্বর বাদ যায়।",
        Span("ي", Hue.FOCUS),
    ),
    tjPick(
        "You stop on this word. What do you say?", "এই শব্দে থামলেন। কী পড়বেন?", 2,
        listOf(
            tjO("ṭayran", "তাইরান", "The n of tanwīn is dropped at a stop.", "থামলে তানবীনের ন বাদ যায়।"),
            tjO("ṭayr", "তাইর", "Two fatḥahs are not dropped fully. They leave a long ā.", "দুই যবর পুরো বাদ যায় না। দীর্ঘ আ থেকে যায়।"),
            tjO("ṭayrā", "তাইরা", "Right. Hold the final ā for 2 counts.", "ঠিক। শেষের আ ২ হরকত টানুন।"),
        ),
        "طَيْرًا", "105:3:3", listOf(Span("رًا", Hue.FOCUS)),
    ),
    tjMatch(
        "You stop on each word. Match the change.", "প্রতিটি শব্দে থামলেন। কী বদলায় মেলান।",
        tjE("ٱلصَّمَدُ", "112:2:2", "Drop the short vowel", "ছোট স্বর বাদ", Span("دُ", Hue.SUKUN)),
        tjE("رَّاضِيَةٍ", "101:7:4", "Say h, not t", "ত নয়, হ্‌", Span("ةٍ", Hue.FOCUS)),
        tjE("كُفُوًا", "112:4:4", "End with ā", "আ দিয়ে শেষ", Span("وًا", Hue.MADD_2)),
        tjE("نَسْتَعِينُ", "1:5:4", "Hold ī for 2, 4 or 6", "ঈ ২, ৪ বা ৬ হরকত", Span("ي", Hue.FOCUS)),
    ),
    tjBuild(
        "Stop on yusrā and hold ā for 2 counts. This is 94:5.", "ইউসরা-তে থেমে আ ২ হরকত টানুন। এটি ৯৪:৫ আয়াত।",
        "فَإِنَّ", "مَعَ", "ٱلْعُسْرِ", "يُسْرًا",
    ),
    tjSpeak(
        "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", null, "Stop on n. Hold ī for the length your teacher uses.", "ন্‌-এ থামুন। শিক্ষক যে মাপ শেখান সেই মাপে ঈ টানুন।",
        Span("ي", Hue.FOCUS),
    ),
)

private fun tjStretch6() = tjLesson(
    "stretch-6", "Pause signs", "ওয়াকফের চিহ্ন", "Read the small signs that guide stopping.", "থামার ছোট চিহ্নগুলো পড়া।",
    tjTeach(
        "Stop or keep going", "থামুন বা চলতে থাকুন",
        "Look above the end of a word. مـ tells you to stop. لا tells you not to stop there.",
        "শব্দের শেষে ওপরে দেখুন। مـ মানে থামতে হবে। لا মানে এখানে থামবেন না।",
        examples = listOf(
            tjE("مـ", null, "Stop", "থামুন", Span("مـ", Hue.FOCUS)),
            tjE("لا", null, "Do not stop", "থামবেন না", Span("لا", Hue.FOCUS)),
        ),
    ),
    tjTeach(
        "You may choose", "আপনি বেছে নিতে পারেন",
        "See ج, صلى or قلى. All three let you stop or go on. The sign tells you which is better.",
        "ج, صلى বা قلى দেখুন। তিনটিতেই থামা বা চলা যায়। কোনটি ভালো তা চিহ্ন বলে দেয়।",
        examples = listOf(
            tjE("ج", null, "Both are equal", "দুটিই সমান", Span("ج", Hue.FOCUS)),
            tjE("صلى", null, "Going on is better", "চলতে থাকা ভালো", Span("صلى", Hue.FOCUS)),
            tjE("قلى", null, "Stopping is better", "থামা ভালো", Span("قلى", Hue.FOCUS)),
        ),
    ),
    tjTeach(
        "Three dots, twice", "তিন বিন্দু, দুই জায়গায়",
        "See ∴ in two places close together. Stop at one of them, not at both.",
        "কাছাকাছি দুই জায়গায় ∴ দেখুন। যেকোনো একটিতে থামুন, দুটিতে নয়।",
        "لَا رَيْبَۛ فِيهِۛ", spans = listOf(Span("بَۛ", Hue.FOCUS), Span("هِۛ", Hue.FOCUS)),
    ),
    tjPick(
        "What does the sign on the first word tell you?", "প্রথম শব্দের চিহ্নটি কী বলে?", 0,
        listOf(
            tjO("Stop here", "এখানে থামুন", "Right. The small mīm above the end is the sign to stop.", "ঠিক। শেষে ওপরের ছোট মীম থামার চিহ্ন।"),
            tjO("Do not stop", "থামবেন না", "That sign is لا. This one is a small mīm.", "সেই চিহ্ন لا। এটি ছোট মীম।"),
            tjO("Change n to m", "ন-কে ম পড়ুন", "That tiny mīm sits on a vowel-free nūn or tanwīn before ب.", "সেই ছোট মীম ب-এর আগে নূন সাকিন বা তানবীনে বসে।"),
        ),
        "قَوْلُهُمْۘ إِنَّا", spans = listOf(Span("مْۘ", Hue.FOCUS)),
    ),
    tjMatch(
        "Match each sign to its meaning.", "প্রতিটি চিহ্নের অর্থ মেলান।",
        tjE("لا", null, "Do not stop", "থামবেন না"),
        tjE("قلى", null, "Stopping is better", "থামা ভালো"),
        tjE("صلى", null, "Going on is better", "চলতে থাকা ভালো"),
        tjE("ج", null, "Both are equal", "দুটিই সমান"),
    ),
    tjTap(
        "Tap the letter under the sign ج.", "ج চিহ্নের নিচের হরফে চাপ দিন।", "وَأَبْصَٰرِهِمْۚ إِنَّ ٱللَّهَ",
        "The sign is above the last mīm. You may stop there or go on.", "চিহ্নটি শেষের মীমের ওপরে। এখানে থামতেও পারেন, চলতেও পারেন।",
        Span("مْۚ", Hue.FOCUS),
    ),
    tjPick(
        "You see ∴ twice and stop at the first. What about the second?", "দুটি ∴ আছে, প্রথমটিতে থামলেন। দ্বিতীয়টিতে কী করবেন?", 1,
        listOf(
            tjO("Stop again", "আবার থামব", "The two signs are a pair. You stop at only one.", "দুটি চিহ্ন এক জোড়া। শুধু একটিতে থামতে হয়।"),
            tjO("Go on", "চলতে থাকব", "Right. You have used your one stop.", "ঠিক। একটি থামা হয়ে গেছে।"),
            tjO("Go back and start again", "ফিরে আবার শুরু করব", "There is no need. Stopping at the first is allowed.", "দরকার নেই। প্রথমটিতে থামা ঠিক আছে।"),
        ),
        "لَا رَيْبَۛ فِيهِۛ", spans = listOf(Span("بَۛ", Hue.FOCUS), Span("هِۛ", Hue.FOCUS)),
    ),
    tjPick(
        "You have enough breath and see صلى. What is better?", "শ্বাস যথেষ্ট আছে, আর صلى দেখলেন। কোনটি ভালো?", 2,
        listOf(
            tjO("You must stop", "থামতেই হবে", "The sign for that is مـ.", "তার চিহ্ন مـ।"),
            tjO("Stopping is better", "থামা ভালো", "That is قلى. It starts with ق, not ص.", "সেটি قلى। শুরুতে ق, ص নয়।"),
            tjO("Going on is better", "চলতে থাকা ভালো", "Right. You may still stop if you need a breath.", "ঠিক। শ্বাস লাগলে থামতেও পারেন।"),
        ),
    ),
    tjSpeak(
        "فَلَا يَحْزُنكَ قَوْلُهُمْۘ إِنَّا نَعْلَمُ", null, "Stop at مـ and take a breath. Then start again at innā.", "مـ চিহ্নে থেমে শ্বাস নিন। তারপর ইন্না থেকে শুরু করুন।",
        Span("مْۘ", Hue.FOCUS),
    ),
)
