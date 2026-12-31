package com.quranapp.android.learn.content

import com.quranapp.android.learn.*

/*
 * Spell-aloud practice in the order Bangladeshi qaidas use: short vowels, tanwin, standing marks,
 * long and soft letters, jazm, tashdid, then mixed words. The cells and wording are our own.
 */

private const val ALL = "ا ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن و ه ي"
private fun row(mark: String, letters: String = ALL) = letters.split(' ').map { (if (it == "ا") (if (mark == "\u0650") "إ" else "أ") else it) + mark }
private fun cells(text: String) = text.trim().split(Regex("\\s+"))

/** Asks for the cell that makes a sound. Each reason is the spelling of the cell that was tapped. */
private fun find(target: String, vararg others: String, at: Int): Step {
    val shown = others.toMutableList().apply { add(at, target) }
    val goal = Speller.sound(target)!!
    return Choose(
        question = Txt("Spell each one in your head. Which reads “${goal.en}”?", "মনে মনে বানান করুন। কোনটি “${goal.bn}” পড়া হয়?"),
        options = shown.map { cell ->
            val parts = Speller.spell(cell)!!
            val sound = Speller.sound(cell)!!
            Option(
                Txt(cell, cell),
                Txt(
                    "You picked “${sound.en}”: " + parts.joinToString(", then ") { "${it.names.en} → ${it.sound.en}" } + ".",
                    "আপনি বেছেছেন “${sound.bn}”: " + parts.joinToString(", তারপর ") { "${it.names.bn} → ${it.sound.bn}" } + "।",
                ),
            )
        },
        correct = at,
    )
}

/** Turns a word's parts into an ordering exercise. */
private fun order(word: String): Step {
    val parts = Speller.spell(word)!!
    val sound = Speller.sound(word)!!
    return Build(
        Txt("Build “${sound.en}”. Tap the part you read first.", "“${sound.bn}” বানান। যে অংশ আগে পড়বেন সেটি আগে চাপুন।"),
        parts.map { it.arabic },
        Txt("Right to left: " + parts.joinToString(" + ") { it.sound.en } + ".", "ডান থেকে বামে: " + parts.joinToString(" + ") { it.sound.bn } + "।"),
    )
}

private fun speak(word: String) = Speller.sound(word)!!.let {
    Speak(word, Txt("Spell it once, then say it in one go: ${it.en}.", "একবার বানান করুন, তারপর একটানে পড়ুন: ${it.bn}।"))
}

private fun lesson(n: Int, title: Txt, goal: Txt, vararg steps: Step) = Lesson("spell-$n", title, goal, steps.toList())
private val tapEach = Txt("Say each part out loud, then the whole sound. Go on with the button, or tap any box further down.", "প্রতিটি অংশ জোরে বলুন, তারপর পুরোটা পড়ুন। বোতাম চেপে এগোন, অথবা নিচের যেকোনো ঘর চাপুন।")

val qaidaStage: Stage by lazy {
    Stage(
        "spelling",
        Txt("Spell it aloud", "বানান করে পড়া"),
        Txt("The qaida method: name the letter, name the mark, say the sound.", "কায়দার নিয়মে: হরফের নাম, চিহ্নের নাম, তারপর উচ্চারণ।"),
        shortVowelLessons() + longerLessons() + doubledLessons(),
    )
}

private fun shortVowelLessons() = listOf(
    lesson(1, Txt("Zabar on every letter", "সব হরফে যবর"), Txt("Read any letter with zabar", "যবরসহ যেকোনো হরফ পড়া"),
        Teach(Txt("How spelling works", "বানান কীভাবে করে"),
            Txt("Say three things in order. The letter: bā. The mark: zabar. The sound: ba.", "পরপর তিনটি কথা বলুন। হরফ: বা। চিহ্ন: যবর। উচ্চারণ: বা।"),
            "بَ", listOf(Span("بَ", Hue.FATHA))),
        Drill(Txt("Zabar page", "যবরের পাতা"), tapEach, row("\u064E")),
        find("تَ", "بَ", "نَ", at = 1), find("سَ", "شَ", "صَ", at = 0), find("حَ", "جَ", "خَ", at = 2), find("دَ", "ذَ", "رَ", at = 1),
        Teach(Txt("Keep it short", "ছোট রাখুন"), Txt("Zabar is one quick beat. If you stretch it, it turns into a different, longer sound.", "যবর এক দ্রুত তাল। টেনে পড়লে সেটি অন্য, লম্বা উচ্চারণ হয়ে যায়।"),
            examples = listOf(Example("بَ", Txt("short: ba", "ছোট: বা")), Example("بَا", Txt("long: bā", "লম্বা: বা–")))),
        speak("كَتَبَ")),
    lesson(2, Txt("Zer on every letter", "সব হরফে যের"), Txt("Read any letter with zer", "যেরসহ যেকোনো হরফ পড়া"),
        Teach(Txt("The mark moves below", "চিহ্নটি নিচে"), Txt("The same small line, now under the letter. Spell: bā zer bi.", "একই ছোট দাগ, এবার হরফের নিচে। বানান: বা যের বি।"),
            "بِ", listOf(Span("بِ", Hue.KASRA))),
        Drill(Txt("Zer page", "যেরের পাতা"), tapEach, row("\u0650")),
        find("بِ", "بَ", "تِ", at = 2), find("مِ", "مَ", "نِ", at = 0), find("قِ", "فِ", "قَ", at = 1), find("لِ", "كِ", "لَ", at = 1),
        Drill(Txt("Zabar and zer together", "যবর ও যের একসঙ্গে"), Txt("Look above, then below, before you speak.", "পড়ার আগে ওপরে দেখুন, তারপর নিচে দেখুন।"), cells("بَ بِ تَ تِ سَ سِ عَ عِ مَ مِ")),
        speak("سَمِعَ")),
    lesson(3, Txt("Pesh on every letter", "সব হরফে পেশ"), Txt("Read any letter with pesh", "পেশসহ যেকোনো হরফ পড়া"),
        Teach(Txt("The small curl", "ছোট বাঁক"), Txt("Pesh looks like a tiny wāw on top. Round your lips. Spell: bā pesh bu.", "পেশ দেখতে ওপরে ছোট ওয়াওয়ের মতো। ঠোঁট গোল করুন। বানান: বা পেশ বু।"),
            "بُ", listOf(Span("بُ", Hue.DAMMA))),
        Drill(Txt("Pesh page", "পেশের পাতা"), tapEach, row("\u064F")),
        find("بُ", "بَ", "بِ", at = 0), find("نِ", "نُ", "نَ", at = 2), find("كَ", "كِ", "كُ", at = 1), find("هُ", "هَ", "هِ", at = 1),
        Drill(Txt("All three marks", "তিনটি চিহ্ন একসঙ্গে"), Txt("Say all three in a row: a, i, u.", "তিনটি পরপর পড়ুন: আ, ই, উ।"), cells("بَ بِ بُ جَ جِ جُ رَ رِ رُ قَ قِ قُ")),
        speak("خُلِقَ")),
    lesson(4, Txt("Three-letter words", "তিন হরফের শব্দ"), Txt("Join three short sounds without stopping", "তিনটি ছোট উচ্চারণ না থেমে মেলানো"),
        Teach(Txt("Add one part at a time", "একটি করে অংশ যোগ করুন"), Txt("Read the first part. Go back and read two. Then read all three: kha, khala, khalaqa.", "প্রথম অংশ পড়ুন। ফিরে এসে দুটি পড়ুন। তারপর তিনটি: খা, খালা, খালাক্বা।"),
            "خَلَقَ", listOf(Span("خَ", Hue.FOCUS))),
        Drill(Txt("Word page", "শব্দের পাতা"), tapEach, cells("خَلَقَ كَسَبَ جَمَعَ حَسَدَ وَقَبَ ذَكَرَ كَفَرَ سَمِعَ عَلِمَ عَمِلَ شَهِدَ لَبِثَ خُلِقَ كُتِبَ نُفِخَ قُتِلَ")),
        order("خَلَقَ"), find("عَلِمَ", "عَمِلَ", "عَلَمَ", at = 2), order("كُتِبَ"), find("كَسَبَ", "كُسِبَ", "كَتَبَ", at = 0), order("شَهِدَ"),
        speak("جَمَعَ"), speak("نُفِخَ")),
)

private fun longerLessons() = listOf(
    lesson(5, Txt("Two zabar, two zer, two pesh", "দুই যবর, দুই যের, দুই পেশ"), Txt("Add an n sound at the end", "শেষে ন্ যোগ করা"),
        Teach(Txt("Double mark, extra n", "দুটি চিহ্ন, বাড়তি ন্"), Txt("Two of the same mark means the sound ends in n. Spell: bā two zabar ban. The n is heard but not written.", "একই চিহ্ন দুটি থাকলে শেষে ন্ শোনা যায়। বানান: বা দুই যবর বান্। ন্ শোনা যায়, লেখা থাকে না।"),
            examples = listOf(Example("بًا", Txt("ban", "বান্"), listOf(Span("بً", Hue.FATHA))), Example("بٍ", Txt("bin", "বিন্"), listOf(Span("بٍ", Hue.KASRA))), Example("بٌ", Txt("bun", "বুন্"), listOf(Span("بٌ", Hue.DAMMA))))),
        Drill(Txt("Tanwin page", "তানবীনের পাতা"), tapEach, cells("بًا بٍ بٌ تًا تٍ تٌ جًا جٍ جٌ دًا دٍ دٌ سًا سٍ سٌ مًا مٍ مٌ")),
        find("بٌ", "بُ", "بٍ", at = 1), find("مٍ", "مِ", "مٌ", at = 2), find("دًا", "دَ", "دٍ", at = 0),
        Drill(Txt("Words with tanwin", "তানবীনসহ শব্দ"), tapEach, cells("أَحَدٌ عَمَدٍ مَسَدٍ لَهَبٍ أَبَدًا عَدَدًا كُتُبٌ مَرَضٌ")),
        order("أَحَدٌ"), find("أَبَدًا", "أَبَدٌ", "أَحَدًا", at = 1), speak("مَسَدٍ")),
    lesson(6, Txt("Standing zabar, standing zer, reversed pesh", "খাড়া যবর, খাড়া যের, উল্টা পেশ"), Txt("Spot a long sound with no extra letter", "বাড়তি হরফ ছাড়াই লম্বা উচ্চারণ চেনা"),
        Teach(Txt("Upright means stretch", "খাড়া মানে টানুন"), Txt("A slanted line is short. A standing line is long: hold it for two beats. Bangladeshi prints use all three signs.", "কাত দাগ ছোট। খাড়া দাগ লম্বা: দুই তাল টানুন। বাংলাদেশি ছাপায় তিনটি চিহ্নই থাকে।"),
            examples = listOf(Example("بٰ", Txt("bā", "বা–"), listOf(Span("بٰ", Hue.MADD_2))), Example("بٖ", Txt("bī", "বি–"), listOf(Span("بٖ", Hue.MADD_2))), Example("بٗ", Txt("bū", "বু–"), listOf(Span("بٗ", Hue.MADD_2))))),
        Drill(Txt("Standing marks page", "খাড়া চিহ্নের পাতা"), tapEach, cells("بٰ بٖ بٗ لٰ لٖ لٗ هٰ هٖ هٗ مٰ نٰ رٰ")),
        find("بٰ", "بَ", "بٖ", at = 2), find("هٗ", "هُ", "هٰ", at = 0), find("هِ", "هٖ", "هَ", at = 1),
        Teach(Txt("The same sound in the Saudi print", "সৌদি ছাপায় একই উচ্চারণ"), Txt("Other prints write a small yā or small wāw after the letter for the same long sound.", "অন্য ছাপায় একই লম্বা উচ্চারণের জন্য হরফের পরে ছোট ইয়া বা ছোট ওয়াও থাকে।")),
        find("لٰ", "لَ", "لٗ", at = 1), speak("بٰ")),
    lesson(7, Txt("Letters that stretch", "মাদের হরফ"), Txt("Hold ā, ī and ū for two beats", "আ–, ই–, উ– দুই তাল টানা"),
        Teach(Txt("Three stretching pairs", "টানার তিন জোড়া"), Txt("Zabar then empty alif, zer then empty yā, pesh then empty wāw. Empty means no mark on it.", "যবরের পর খালি আলিফ, যেরের পর খালি ইয়া, পেশের পর খালি ওয়াও। খালি মানে তার ওপর কোনো চিহ্ন নেই।"),
            examples = listOf(Example("بَا", Txt("bā", "বা–"), listOf(Span("بَا", Hue.MADD_2))), Example("بِي", Txt("bī", "বি–"), listOf(Span("بِي", Hue.MADD_2))), Example("بُو", Txt("bū", "বু–"), listOf(Span("بُو", Hue.MADD_2))))),
        Drill(Txt("Stretch page", "মাদের পাতা"), tapEach, cells("بَا بِي بُو تَا تِي تُو نَا نِي نُو قَا قِي قُو لَا لِي لُو")),
        find("بِي", "بِ", "بَا", at = 1), find("نُو", "نُ", "نَا", at = 2), find("قَا", "قَ", "قُو", at = 0),
        Drill(Txt("Words that stretch", "মাদসহ শব্দ"), tapEach, cells("قَالَ كَانَ نَارًا يَقُولُ قِيلَ فِيهِ دِينِ أَعُوذُ نُوحٌ عَالِمُ")),
        order("يَقُولُ"), speak("أَعُوذُ")),
    lesson(8, Txt("Soft letters", "লীনের হরফ"), Txt("Read ay and aw in one glide", "আই ও আও এক টানে পড়া"),
        Teach(Txt("Zabar, then yā or wāw with jazm", "যবরের পর জযমওয়ালা ইয়া বা ওয়াও"), Txt("Start with a, then slide. Yā gives ay. Wāw gives aw. Do not stretch.", "আ দিয়ে শুরু করে গড়িয়ে যান। ইয়া হলে আই। ওয়াও হলে আও। টানবেন না।"),
            examples = listOf(Example("بَيْ", Txt("bay", "বাই"), listOf(Span("يْ", Hue.SUKUN))), Example("بَوْ", Txt("baw", "বাও"), listOf(Span("وْ", Hue.SUKUN))))),
        Drill(Txt("Soft letter page", "লীনের পাতা"), tapEach, cells("بَيْ بَوْ كَيْ كَوْ لَيْ لَوْ عَيْ خَوْ قَوْ شَيْ")),
        find("بَوْ", "بُو", "بَيْ", at = 0), find("لَيْ", "لِي", "لَوْ", at = 2),
        Drill(Txt("Words", "শব্দ"), tapEach, cells("بَيْنَ كَيْفَ لَيْسَ خَيْرٌ خَوْفٍ قَوْمٌ سَوْفَ فَوْقَ بَيْتِ")),
        find("سَوْفَ", "سُوفَ", "سَيْفَ", at = 1), order("كَيْفَ"), speak("خَيْرٌ")),
)

private fun doubledLessons() = listOf(
    lesson(9, Txt("Jazm: closing a sound", "জযম: উচ্চারণ বন্ধ করা"), Txt("Join a letter to the one before it", "হরফকে আগের হরফের সঙ্গে মেলানো"),
        Teach(Txt("Name both letters first", "আগে দুই হরফের নাম বলুন"), Txt("A letter with jazm has no sound of its own. It closes the one before it. Spell: qāf lām pesh qul.", "জযমওয়ালা হরফের নিজের স্বর নেই। এটি আগেরটিকে বন্ধ করে। বানান: ক্বাফ লাম পেশ ক্বুল্।"),
            "قُلْ", listOf(Span("قُ", Hue.DAMMA), Span("لْ", Hue.SUKUN))),
        Drill(Txt("Jazm page", "জযমের পাতা"), tapEach, cells("أَبْ أَتْ أَسْ أَلْ أَمْ أَنْ إِنْ مِنْ مَنْ كُنْ قُلْ لَمْ قَدْ هَلْ بَلْ هُمْ")),
        find("مِنْ", "مَنْ", "مِنَ", at = 0), find("لَمْ", "لِمَ", "لَنْ", at = 2), find("هُمْ", "هُنَّ", "هَلْ", at = 1),
        Drill(Txt("Words with jazm", "জযমসহ শব্দ"), tapEach, cells("نَعْبُدُ أَنْعَمْتَ يَلِدْ يُولَدْ يَكُنْ عَلَيْهِمْ فِيلِ يَدْخُلُونَ أَطْعَمَ تَرْمِيهِمْ")),
        order("نَعْبُدُ"), order("أَنْعَمْتَ"), speak("أَطْعَمَ")),
    lesson(10, Txt("Tashdid: say it twice", "তাশদীদ: দুবার পড়া"), Txt("Close on the letter, then open it again", "হরফে বন্ধ করে আবার খোলা"),
        Teach(Txt("One letter, two jobs", "এক হরফ, দুই কাজ"), Txt("First it closes the sound before. Then it starts its own. Spell: rā bā zabar rab, bā zer bi: rabbi.", "আগে এটি আগের উচ্চারণ বন্ধ করে। তারপর নিজেরটি শুরু করে। বানান: রা বা যবর রাব্, বা যের বি: রাব্বি।"),
            "رَبِّ", listOf(Span("بِّ", Hue.SHADDA))),
        Drill(Txt("Tashdid page", "তাশদীদের পাতা"), tapEach, cells("أَبَّ أَبِّ أَبُّ إِنَّ أَنَّ ثُمَّ رَبِّ رَبَّ حَقٌّ كُلِّ أَيُّ مَدَّ")),
        find("إِنَّ", "إِنْ", "أَنَّ", at = 1), find("رَبِّ", "رَبَّ", "رَبُ", at = 2), find("ثُمَّ", "ثَمَّ", "ثُمَ", at = 0),
        Drill(Txt("Words with tashdid", "তাশদীদসহ শব্দ"), tapEach, cells("إِيَّاكَ كَذَّبَ يُكَذِّبُ فَصَلِّ سَبِّحْ تَبَّتْ حَمَّالَةَ إِنَّا كَلَّا")),
        order("كَذَّبَ"), order("إِيَّاكَ"), speak("سَبِّحْ")),
    lesson(11, Txt("Long words, small steps", "বড় শব্দ, ছোট ধাপ"), Txt("Read a word that mixes every mark", "সব চিহ্ন মেশানো শব্দ পড়া"),
        Teach(Txt("Cut it up first", "আগে ভাগ করুন"), Txt("Never guess a long word. Spell the first part, spell the second, join them, then go on.", "বড় শব্দ আন্দাজে পড়বেন না। প্রথম অংশ বানান করুন, দ্বিতীয়টি করুন, মেলান, তারপর এগোন।")),
        Drill(Txt("Mixed page", "মিশ্র পাতা"), tapEach, cells("نَسْتَعِينُ مُسْتَقِيمٌ يُوَسْوِسُ أَبَابِيلَ مُمَدَّدَةٍ مُؤْصَدَةٌ يَتَسَاءَلُونَ كَفَّارَةٌ مُطَهَّرَةً حَمَّالَةَ")),
        order("نَسْتَعِينُ"), order("يُوَسْوِسُ"), find("مُمَدَّدَةٍ", "مُمَدَدَةٍ", "مُمَدَّدَةٌ", at = 1), order("أَبَابِيلَ"),
        find("كَفَّارَةٌ", "كَفَارَةٌ", "كُفَّارَةٌ", at = 0), speak("مُسْتَقِيمٌ"), speak("نَسْتَعِينُ")),
    lesson(12, Txt("Letters read by name", "হরফে মুকাত্তাআত"), Txt("Read the letters that open some surahs", "কিছু সূরার শুরুর হরফ পড়া"),
        Teach(Txt("Do not blend these", "এগুলো মিলিয়ে পড়বেন না"), Txt("Some surahs open with separate letters. Say the name of each letter, not a word.", "কিছু সূরা আলাদা হরফ দিয়ে শুরু। প্রতিটি হরফের নাম বলুন, শব্দ বানাবেন না।"),
            examples = listOf(Example("الٓمٓ", Txt("alif – lām – mīm", "আলিফ – লাম – মীম"), listOf(Span("لٓ", Hue.MADD_6), Span("مٓ", Hue.MADD_6)), "2:1:1"),
                Example("يسٓ", Txt("yā – sīn", "ইয়া – সীন"), listOf(Span("سٓ", Hue.MADD_6)), "36:1:1"), Example("طه", Txt("ṭā – hā", "ত্বোয়া – হা"), emptyList(), "20:1:1"))),
        Teach(Txt("The wave means a long hold", "ঢেউ মানে লম্বা টান"), Txt("A wavy line on top means hold that letter’s name for six beats. No wave: two beats, or none for alif.", "ওপরে ঢেউ থাকলে সেই হরফের নাম ছয় তাল টানুন। ঢেউ না থাকলে দুই তাল, আলিফে টান নেই।"),
            "الٓمٓ", listOf(Span("لٓ", Hue.MADD_6), Span("مٓ", Hue.MADD_6)), "2:1:1"),
        Match(Txt("Match the letters to how they are read", "হরফের সঙ্গে পড়ার ধরন মেলান"), listOf(Example("الٓمٓ", Txt("alif lām mīm", "আলিফ লাম মীম")), Example("الٓر", Txt("alif lām rā", "আলিফ লাম রা")), Example("يسٓ", Txt("yā sīn", "ইয়া সীন")), Example("طه", Txt("ṭā hā", "ত্বোয়া হা")))),
        Tap(Txt("Tap every letter you hold for six beats", "যে হরফগুলো ছয় তাল টানবেন সেগুলো চাপুন"), "الٓمٓ", listOf(Span("لٓ", Hue.MADD_6), Span("مٓ", Hue.MADD_6)), Txt("Lām and mīm have the wave. Alif does not.", "লাম ও মীমের ওপর ঢেউ আছে। আলিফে নেই।")),
        Listen(listOf(Example("يسٓ", Txt("yā sīn", "ইয়া সীন"), word = "36:1:1"), Example("طه", Txt("ṭā hā", "ত্বোয়া হা"), word = "20:1:1"), Example("الٓمٓ", Txt("alif lām mīm", "আলিফ লাম মীম"), word = "2:1:1")), 1, Txt("You hear two letter names: ṭā, then hā.", "দুটি হরফের নাম শোনা যায়: ত্বোয়া, তারপর হা।")),
        Choose(Txt("How do you read this?", "এটি কীভাবে পড়বেন?"), listOf(
            Option(Txt("yas", "ইয়াস্"), Txt("That blends them into a word. These letters are read by name.", "এতে হরফ মিলে শব্দ হয়ে গেল। এগুলো নাম ধরে পড়তে হয়।")),
            Option(Txt("yā – sīn", "ইয়া – সীন"), Txt("Two letters, so two names. Hold sīn because of the wave.", "দুটি হরফ, তাই দুটি নাম। ঢেউ থাকায় সীন টানুন।")),
            Option(Txt("bā – sīn", "বা – সীন"), Txt("The first letter has 2 dots below, so it is yā. Bā has only 1.", "প্রথম হরফের নিচে ২ বিন্দু, তাই এটি ইয়া। বা-এর নিচে ১টি।"))), 1, "يسٓ"),
        Speak("الٓمٓ", Txt("Alif is quick. Hold lām and mīm.", "আলিফ দ্রুত। লাম ও মীম টানুন।"), "2:1:1")),
)
