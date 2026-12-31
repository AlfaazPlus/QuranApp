package com.quranapp.android.learn.content

import com.quranapp.android.learn.*

/*
 * Skills that the Nadiatul Quran Qaida teaches between the topics covered elsewhere: naming joined
 * letters before vowels, two-letter pairs, tashdid in running lines, special readings and the kalimas.
 * The order follows that qaida. The explanations, drills and exercises here are our own.
 */

private fun arabicChoice(text: String, en: String, bn: String) = Option(Txt(text, text), Txt(en, bn))
private fun nameOf(c: Char) = letterTable.first { it.glyph == c.toString() }.name

// ---------- Naming the letters inside a joined group, before any vowels ----------

/** Take a joined group apart. The parts are its letters in reading order. */
private fun unpick(group: String): Step = Build(
    Txt("Take $group apart. Tap its letters in reading order.", "$group আলাদা করুন। পড়ার ক্রমে হরফগুলো চাপুন।"),
    group.map { it.toString() },
    Txt("From the right: " + group.map { nameOf(it).en }.joinToString(", ") + ".", "ডান থেকে: " + group.map { nameOf(it).bn }.joinToString(", ") + "।"),
)

/** Which group holds these letters? Each reason names the letters in the group that was tapped. */
private fun groupOf(target: String, vararg others: String, at: Int): Step {
    val shown = others.toMutableList().apply { add(at, target) }
    fun names(group: String, bn: Boolean) = group.map { nameOf(it).get(bn) }.joinToString(" – ")
    return Choose(
        Txt("Which group is ${names(target, false)}?", "কোনটি ${names(target, true)}?"),
        shown.map { arabicChoice(it, "From the right, this one is ${names(it, false)}.", "ডান থেকে এটি ${names(it, true)}।") },
        at,
    )
}

private fun groupMatch(vararg groups: String): Step = Match(
    Txt("Match each group to its letters.", "প্রতিটি দলের সঙ্গে তার হরফ মেলান।"),
    groups.map { g -> Example(g, Txt(g.map { nameOf(it).en }.joinToString(" – "), g.map { nameOf(it).bn }.joinToString(" – "))) },
)

/** Added at the end of the joining stage. */
val joinedGroupLessons: List<Lesson> by lazy {
    listOf(
        Lesson(
            "group-1", Txt("Two letters joined", "দুই হরফ একসঙ্গে"), Txt("Name both letters in a joined pair.", "জোড়া হরফের দুটিরই নাম বলা।"),
            listOf(
                Teach(
                    Txt("Names first, sounds later", "আগে নাম, পরে উচ্চারণ"),
                    Txt("There are no vowel marks yet, so do not try to read a word. Start on the right and say each letter’s name.", "এখনো হরকত নেই, তাই শব্দ পড়ার চেষ্টা করবেন না। ডান থেকে শুরু করে প্রতিটি হরফের নাম বলুন।"),
                    "كم", listOf(Span("ك", Hue.FOCUS)),
                ),
                Teach(
                    Txt("Find where one ends", "কোথায় একটি শেষ"),
                    Txt("Look for the dots and the tall lines. Each one belongs to its own letter. Here: sīn has no dots, then bā has 1 below.", "বিন্দু ও লম্বা দাগ খুঁজুন। প্রতিটি আলাদা হরফের। এখানে সীনের বিন্দু নেই, তারপর বা-এর নিচে ১ বিন্দু।"),
                    "سب", listOf(Span("ب", Hue.FOCUS)),
                ),
                unpick("كم"), unpick("نح"), groupOf("تل", "نل", "بل", at = 1), groupOf("جد", "حد", "جر", at = 0),
                Tap(Txt("Tap the letter that is read first.", "যে হরফ আগে পড়বেন সেটি চাপুন।"), "فق", listOf(Span("ف", Hue.FOCUS)), Txt("Fā is on the right, so it comes first. Qāf follows with 2 dots.", "ফা ডানে, তাই আগে। এরপর ২ বিন্দুর ক্বাফ।")),
                groupMatch("لم", "بر", "عن", "صف"), groupOf("هو", "مو", "فو", at = 2),
            ),
        ),
        Lesson(
            "group-2", Txt("Three and four letters joined", "তিন ও চার হরফ একসঙ্গে"), Txt("Take a longer group apart without skipping a letter.", "কোনো হরফ বাদ না দিয়ে লম্বা দল আলাদা করা।"),
            listOf(
                Teach(
                    Txt("Slide a finger along", "আঙুল রেখে এগোন"),
                    Txt("Put your finger on the right and move left. Stop at every tooth, loop or tall line, and name it.", "ডানে আঙুল রেখে বাঁয়ে সরান। প্রতিটি দাঁত, ফাঁস বা লম্বা দাগে থেমে নাম বলুন।"),
                    "سمع", listOf(Span("م", Hue.FOCUS)),
                ),
                unpick("سمع"), unpick("نصر"), groupOf("شكر", "سكر", "شكل", at = 1), unpick("رزق"),
                Tap(Txt("Tap the letter with 3 dots.", "৩ বিন্দুর হরফটি চাপুন।"), "مثل", listOf(Span("ث", Hue.FOCUS)), Txt("Three dots above a tooth is thā.", "দাঁতের ওপরে তিন বিন্দু মানে ছা।")),
                unpick("يجعل"), groupOf("مسلم", "مسكم", "مشلم", at = 0), groupMatch("قلم", "علم", "عمل"), unpick("يعمل"),
            ),
        ),
    )
}

// ---------- Marks stage additions ----------

/** Two-letter pairs, tested by spelling the cell that was tapped. */
private fun pair(target: String, vararg others: String, at: Int): Step {
    val shown = others.toMutableList().apply { add(at, target) }
    val goal = Speller.sound(target)!!
    return Choose(
        Txt("Which one reads “${goal.en}”?", "কোনটি “${goal.bn}” পড়া হয়?"),
        shown.map { cell ->
            val parts = Speller.spell(cell)!!
            arabicChoice(
                cell, "This is “${Speller.sound(cell)!!.en}”: " + parts.joinToString(", then ") { "${it.names.en} → ${it.sound.en}" } + ".",
                "এটি “${Speller.sound(cell)!!.bn}”: " + parts.joinToString(", তারপর ") { "${it.names.bn} → ${it.sound.bn}" } + "।",
            )
        },
        at,
    )
}

val pairLesson: Lesson by lazy {
    val how = Txt("The first letter stays the same across a row. Only the marks change, so watch those.", "এক সারিতে প্রথম হরফ একই থাকে। শুধু চিহ্ন বদলায়, তাই চিহ্ন দেখুন।")
    Lesson(
        "spell-13", Txt("Two letters, every mix of marks", "দুই হরফ, সব হরকতের মিশ্রণ"), Txt("Switch marks between two letters without slowing down.", "দুই হরফে হরকত বদলে দ্রুত পড়া।"),
        listOf(
            Teach(
                Txt("Two quick beats", "দুটি দ্রুত তাল"), Txt("Read the first letter with its mark. Move straight to the second. Do not stretch either one.", "প্রথম হরফ তার চিহ্নসহ পড়ুন। সরাসরি দ্বিতীয়টিতে যান। কোনোটিই টানবেন না।"),
                "لَكَ", listOf(Span("لَ", Hue.FATHA), Span("كَ", Hue.FATHA)),
            ),
            Drill(Txt("First letter with zabar", "প্রথম হরফে যবর"), how, listOf("لَكَ", "لَكِ", "لَكُ", "مَعَ", "مَعِ", "مَعُ", "سَبَ", "سَبِ", "سَبُ")),
            pair("لَكِ", "لَكَ", "لِكَ", at = 1),
            Drill(Txt("First letter with zer", "প্রথম হরফে যের"), how, listOf("بِكَ", "بِكِ", "بِكُ", "عِدَ", "عِدِ", "عِدُ", "جِنَ", "جِنِ", "جِنُ")),
            pair("عِدُ", "عَدُ", "عِدَ", at = 2),
            Drill(Txt("First letter with pesh", "প্রথম হরফে পেশ"), how, listOf("هُوَ", "هُوِ", "هُوُ", "خُذَ", "خُذِ", "خُذُ", "رُسَ", "رُسِ", "رُسُ")),
            pair("خُذِ", "خِذُ", "خُذَ", at = 0), pair("هُوَ", "هِوَ", "هَوُ", at = 1),
            Tap(Txt("Tap the letter with pesh.", "পেশওয়ালা হরফটি চাপুন।"), "مَعُ", listOf(Span("عُ", Hue.DAMMA)), Txt("The small curl sits over ʿayn. Mīm has a line above, so it has zabar.", "ছোট বাঁকটি আইনের ওপরে। মীমের ওপরে দাগ, তাই সেটিতে যবর।")),
        ),
    )
}

val runningTashdidLesson: Lesson by lazy {
    Lesson(
        "spell-14", Txt("Tashdid in a line of words", "এক লাইনে তাশদীদ"), Txt("Keep a doubled letter strong while joining words.", "শব্দ মিলিয়ে পড়ার সময় দ্বিগুণ হরফ জোরালো রাখা।"),
        listOf(
            Teach(
                Txt("Jump straight to the doubled letter", "সরাসরি দ্বিগুণ হরফে যান"),
                Txt("When tashdid comes right after alif lām, skip both and go to the doubled letter: wash-shams.", "আলিফ-লামের ঠিক পরে তাশদীদ থাকলে দুটিই বাদ দিয়ে দ্বিগুণ হরফে যান: ওয়াশ্-শাম্স।"),
                "وَٱلشَّمْسِ", listOf(Span("ٱل", Hue.SILENT), Span("شَّ", Hue.SHADDA)), "91:1:1",
            ),
            Tap(
                Txt("Tap both letters with tashdid.", "তাশদীদওয়ালা দুটি হরফ চাপুন।"), "وَٱلسَّمَآءِ وَٱلطَّارِقِ",
                listOf(Span("سَّ", Hue.SHADDA), Span("طَّ", Hue.SHADDA)), Txt("Sīn and ṭā carry the small w-shaped sign. The lām before each is silent.", "সীন ও ত্বোয়ার ওপর ছোট শীনের মতো চিহ্ন আছে। দুটির আগের লাম পড়া হয় না।"),
            ),
            Build(Txt("Put the verse in order.", "আয়াতটি সাজান।"), listOf("إِذَا", "ٱلشَّمْسُ", "كُوِّرَتْ"), Txt("idhash-shamsu kuwwirat. This is 81:1.", "ইযাশ্-শামসু কুওয়িরাত্। এটি ৮১:১।")),
            Choose(
                Txt("How do you join these two words?", "এ দুটি শব্দ কীভাবে মেলাবেন?"),
                listOf(
                    Option(Txt("idhā al-shamsu", "ইযা আল-শামসু"), Txt("Here you read the alif and the lām. Both are silent when you join, and shīn is doubled.", "এতে আলিফ ও লাম পড়া হলো। মেলানোর সময় দুটিই পড়া হয় না, আর শীন দ্বিগুণ হয়।")),
                    Option(Txt("idha shamsu", "ইযা শামসু"), Txt("You skipped the alif and lām, which is right, but shīn needs its doubled sound: sh-sh.", "আলিফ-লাম বাদ দেওয়া ঠিক, কিন্তু শীন দ্বিগুণ হবে: শ্-শ।")),
                    Option(Txt("idhash-shamsu", "ইযাশ্-শামসু"), Txt("Alif and lām are skipped, and shīn is held as a double letter.", "আলিফ-লাম বাদ গেল, আর শীন দ্বিগুণ হলো।")),
                ),
                2, "إِذَا ٱلشَّمْسُ", listOf(Span("ٱل", Hue.SILENT), Span("شَّ", Hue.SHADDA)),
            ),
            Listen(
                listOf(Example("وَٱلشَّمْسِ", Txt("wash-shamsi", "ওয়াশ্-শামসি"), word = "91:1:1"), Example("وَٱلْقَمَرِ", Txt("wal-qamari", "ওয়াল্-ক্বামারি"), word = "91:2:1"), Example("وَٱلتِّينِ", Txt("wat-tīni", "ওয়াত্-তীনি"), word = "95:1:1")),
                1, Txt("You hear the lām clearly: wal. Qāf has no tashdid.", "লাম স্পষ্ট শোনা যায়: ওয়াল্। ক্বাফে তাশদীদ নেই।"),
            ),
            Speak("وَٱلتِّينِ", Txt("Close on t, then open: wat-tīn.", "ত্-তে বন্ধ করে আবার খুলুন: ওয়াত্-তীন।"), "95:1:1"),
            Speak("وَٱلسَّمَآءِ وَٱلطَّارِقِ", Txt("Read the two words in one breath. Hold sīn and ṭā a little.", "দুটি শব্দ এক শ্বাসে পড়ুন। সীন ও ত্বোয়ায় একটু ধরুন।")),
        ),
    )
}

// ---------- Words that are not read quite as written ----------

/** Added at the end of the stretching and stopping stage. */
val specialWordsLesson: Lesson by lazy {
    Lesson(
        "stretch-7", Txt("Words with a special reading", "বিশেষ নিয়মের শব্দ"), Txt("Spot a few words that are not read exactly as written.", "যেসব শব্দ লেখামতো পড়া হয় না সেগুলো চেনা।"),
        listOf(
            Teach(
                Txt("I: short when you go on", "আনা: মিলিয়ে পড়লে ছোট"),
                Txt("This word means “I”. When you continue, read a short ana. Only when you stop on it do you stretch the end: anā.", "এই শব্দের অর্থ “আমি”। মিলিয়ে পড়লে ছোট করে আনা। শুধু এখানে থামলে শেষ টানবেন: আনা–।"),
                "أَنَا۠", listOf(Span("ا۠", Hue.SILENT)), "109:4:2",
            ),
            Teach(
                Txt("An alif that waits for a stop", "থামলে যে আলিফ পড়া হয়"),
                Txt("The last alif here works the same way. Continue: qawārīra. Stop: qawārīrā.", "এখানেও শেষের আলিফ একই রকম। মিলিয়ে পড়লে: ক্বাওয়ারীরা (ছোট)। থামলে: ক্বাওয়ারীরা– (লম্বা)।"),
                "قَوَارِيرَا۠", listOf(Span("ا۠", Hue.SILENT)), "76:15:8",
            ),
            Teach(
                Txt("One tilted sound", "একটি হেলানো উচ্চারণ"),
                Txt("In this one word, in Ḥafṣ’s reading, the ā after rā tilts toward “ay”: maj-rē-hā. Listen before you try it.", "হাফসের পাঠে শুধু এই একটি শব্দে রা-এর পরের আ হেলে “এ”-এর মতো হয়: মাজ্-রে-হা। আগে শুনুন, পরে পড়ুন।"),
                "مَجْر۪ىٰهَا", listOf(Span("ر۪ىٰ", Hue.FOCUS)), "11:41:6",
            ),
            Teach(
                Txt("Ṣād read as sīn", "সোয়াদ লেখা, সীন পড়া"),
                Txt("A small sīn above ṣād tells you to read a light s here, not a heavy one.", "সোয়াদের ওপরে ছোট সীন থাকলে এখানে মোটা সোয়াদ নয়, চিকন সীন পড়বেন।"),
                "وَيَبْصُۜطُ", listOf(Span("صُۜ", Hue.LIGHT)), "2:245:14",
            ),
            Match(
                Txt("Match each word to what is special about it.", "প্রতিটি শব্দের সঙ্গে তার বিশেষ নিয়ম মেলান।"),
                listOf(
                    Example("أَنَا۠", Txt("Stretch the end only if you stop", "শুধু থামলে শেষ টানবেন")), Example("مَجْر۪ىٰهَا", Txt("The ā tilts toward “ay”", "আ হেলে “এ”-এর মতো")), Example("وَيَبْصُۜطُ", Txt("Read sīn instead of ṣād", "সোয়াদের বদলে সীন")),
                ),
            ),
            Choose(
                Txt("You are continuing to the next word. How do you read this?", "পরের শব্দের সঙ্গে মিলিয়ে পড়ছেন। এটি কীভাবে পড়বেন?"),
                listOf(
                    Option(Txt("a short “ana”", "ছোট “আনা”"), Txt("When you continue, the last alif is silent, so the word stays short.", "মিলিয়ে পড়লে শেষের আলিফ পড়া হয় না, তাই শব্দ ছোট থাকে।")),
                    Option(Txt("a long “anā”", "লম্বা “আনা–”"), Txt("That is the reading for a stop. You are going on, so leave the last alif out.", "এটি থামার নিয়ম। আপনি এগোচ্ছেন, তাই শেষের আলিফ বাদ দিন।")),
                    Option(Txt("just “an”", "শুধু “আন্”"), Txt("That drops the zabar on nūn too. Only the alif is silent.", "এতে নূনের যবরও বাদ গেল। শুধু আলিফ বাদ যাবে।")),
                ),
                0, "أَنَا۠ عَابِدٌ", listOf(Span("ا۠", Hue.SILENT)),
            ),
            Tap(Txt("Tap the letter that is read as sīn.", "যে হরফটি সীনের মতো পড়বেন সেটি চাপুন।"), "بَصْۜطَةً", listOf(Span("صْۜ", Hue.LIGHT)), Txt("Look for the small sīn sitting above ṣād. This word is in 7:69.", "সোয়াদের ওপরে ছোট সীন দেখুন। শব্দটি ৭:৬৯ আয়াতে আছে।")),
            Listen(
                listOf(Example("قَوَارِيرَا۠", Txt("qawārīrā", "ক্বাওয়ারীরা"), word = "76:15:8"), Example("مَجْر۪ىٰهَا", Txt("majrēhā", "মাজরেহা"), word = "11:41:6"), Example("وَيَبْصُۜطُ", Txt("wa-yabsuṭu", "ওয়া ইয়াবসুতু"), word = "2:245:14")),
                1, Txt("You hear the tilted sound after r: “rē”, not “rā”.", "র-এর পরে হেলানো উচ্চারণ শোনা যায়: “রে”, “রা” নয়।"),
            ),
            Speak("مَجْر۪ىٰهَا", Txt("Copy the reciter closely. Ask a teacher to check this one.", "কারীর মতো হুবহু পড়ুন। এটি শিক্ষককে শুনিয়ে নিন।"), "11:41:6"),
        ),
    )
}

// ---------- Kalimas ----------

private class Phrase(val arabic: String, val en: String, val bn: String)

/** Teach each phrase with its meaning, then rebuild the whole formula. */
private fun formula(name: Txt, phrases: List<Phrase>): List<Step> = listOf(
    Teach(
        name, Txt("Read one piece at a time. Then join them. Wording can differ slightly between books.", "একটি করে অংশ পড়ুন। তারপর মেলান। বইভেদে শব্দে সামান্য পার্থক্য থাকতে পারে।"),
        examples = phrases.map { Example(it.arabic, Txt(it.en, it.bn)) },
    ),
    Match(Txt("${name.en}: match each piece to its meaning.", "${name.bn}: প্রতিটি অংশের সঙ্গে অর্থ মেলান।"), phrases.distinctBy { it.en }.take(4).map { Example(it.arabic, Txt(it.en, it.bn)) }),
    Build(
        Txt("${name.en}: put the pieces in order.", "${name.bn}: অংশগুলো সাজান।"), phrases.map { it.arabic },
        Txt("Meaning: " + phrases.joinToString(" ") { it.en }, "অর্থ: " + phrases.joinToString(" ") { it.bn }),
    ),
    Speak(phrases.joinToString(" ") { it.arabic }, Txt("Read it slowly in one go. Pause only between the pieces.", "ধীরে একবারে পড়ুন। শুধু অংশের মাঝে থামুন।")),
)

/** Asks what a phrase means. Each reason gives the Arabic for the meaning that was tapped. */
private fun meaning(target: Phrase, a: Phrase, b: Phrase, at: Int): Step = Choose(
    Txt("What does this mean?", "এর অর্থ কী?"),
    mutableListOf(a, b).apply { add(at, target) }.map {
        Option(
            Txt(it.en, it.bn),
            if (it === target) Txt("Yes. ${it.arabic} means “${it.en}”.", "হ্যাঁ। ${it.arabic} অর্থ “${it.bn}”।")
            else Txt("That meaning belongs to ${it.arabic}.", "এই অর্থটি ${it.arabic} এর।"),
        )
    },
    at, target.arabic,
)

private val noGod = Phrase("لَا إِلٰهَ إِلَّا اللهُ", "There is no god but Allah.", "আল্লাহ ছাড়া কোনো ইলাহ নেই।")
private val messenger = Phrase("مُحَمَّدٌ رَسُولُ اللهِ", "Muhammad is the Messenger of Allah.", "মুহাম্মদ আল্লাহর রাসূল।")
private val alone = Phrase("وَحْدَهُ لَا شَرِيكَ لَهُ", "He is alone, with no partner.", "তিনি এক, তাঁর কোনো শরীক নেই।")
private val kingdom = Phrase("لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ", "His is the kingdom and His is the praise.", "রাজত্ব তাঁরই, প্রশংসাও তাঁরই।")
private val glory = Phrase("سُبْحَانَ اللهِ", "Glory be to Allah.", "আল্লাহ পবিত্র।")
private val praise = Phrase("وَالْحَمْدُ لِلّٰهِ", "And praise is for Allah.", "আর সব প্রশংসা আল্লাহর।")
private val greatest = Phrase("وَاللهُ أَكْبَرُ", "And Allah is the greatest.", "আর আল্লাহ সবচেয়ে মহান।")
private val angels = Phrase("وَمَلَائِكَتِهِ", "and in His angels,", "তাঁর ফেরেশতাদের প্রতি,")
private val books = Phrase("وَكُتُبِهِ", "and His books,", "তাঁর কিতাবসমূহের প্রতি,")
private val messengers = Phrase("وَرُسُلِهِ", "and His messengers,", "তাঁর রাসূলদের প্রতি,")

val kalimaStage: Stage by lazy {
    Stage(
        "kalimas", Txt("The kalimas", "জরুরি কালিমা"), Txt("Read them piece by piece and know what each piece means.", "অংশ ধরে পড়ুন এবং প্রতিটি অংশের অর্থ জানুন।"),
        listOf(
            Lesson(
                "kalima-1", Txt("Tayyibah and Shahadah", "কালিমায়ে তায়্যিবা ও শাহাদাত"), Txt("Read the first two kalimas with their meaning.", "প্রথম দুটি কালিমা অর্থসহ পড়া।"),
                listOf(
                    Teach(Txt("Kalima Tayyibah", "কালিমায়ে তায়্যিবা"), Txt("Two pieces. Stretch lā and the ā in ilāha.", "দুটি অংশ। লা এবং ইলাহা-এর আ টানুন।"), examples = listOf(noGod, messenger).map { Example(it.arabic, Txt(it.en, it.bn)) }),
                    meaning(noGod, messenger, alone, at = 1),
                    Tap(Txt("Tap the doubled letter.", "দ্বিগুণ হরফটি চাপুন।"), "مُحَمَّدٌ", listOf(Span("مَّ", Hue.GHUNNAH)), Txt("Mīm has tashdid. Hold it in the nose for two counts.", "মীমে তাশদীদ। দুই হরকত গুন্নাহ করুন।")),
                    Build(Txt("Build Kalima Tayyibah word by word.", "শব্দ ধরে কালিমায়ে তায়্যিবা সাজান।"), listOf("لَا", "إِلٰهَ", "إِلَّا", "اللهُ", "مُحَمَّدٌ", "رَسُولُ", "اللهِ"), Txt("There is no god but Allah. Muhammad is the Messenger of Allah.", "আল্লাহ ছাড়া কোনো ইলাহ নেই। মুহাম্মদ আল্লাহর রাসূল।")),
                    Speak(noGod.arabic + " " + messenger.arabic, Txt("Read it slowly. Keep the lām of Allah heavy.", "ধীরে পড়ুন। আল্লাহ শব্দের লাম মোটা রাখুন।")),
                ) + formula(
                    Txt("Kalima Shahadah", "কালিমায়ে শাহাদাত"),
                    listOf(
                        Phrase("أَشْهَدُ أَنْ لَا إِلٰهَ إِلَّا اللهُ", "I bear witness that there is no god but Allah.", "আমি সাক্ষ্য দিচ্ছি, আল্লাহ ছাড়া কোনো ইলাহ নেই।"), alone,
                        Phrase("وَأَشْهَدُ أَنَّ مُحَمَّدًا", "And I bear witness that Muhammad", "আরও সাক্ষ্য দিচ্ছি, মুহাম্মদ"), Phrase("عَبْدُهُ وَرَسُولُهُ", "is His servant and His messenger.", "তাঁর বান্দা ও রাসূল।"),
                    ),
                ),
            ),
            Lesson(
                "kalima-2", Txt("Tawhid and Tamjid", "কালিমায়ে তাওহীদ ও তামজীদ"), Txt("Read two longer kalimas by building them from pieces.", "ছোট অংশ জুড়ে দুটি লম্বা কালিমা পড়া।"),
                formula(
                    Txt("Kalima Tawhid", "কালিমায়ে তাওহীদ"),
                    listOf(
                        noGod, alone, kingdom, Phrase("يُحْيِي وَيُمِيتُ", "He gives life and causes death.", "তিনি জীবন দেন ও মৃত্যু দেন।"),
                        Phrase("وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", "And He has power over everything.", "আর তিনি সবকিছুর ওপর ক্ষমতাবান।"),
                    ),
                ) + meaning(kingdom, alone, noGod, at = 0) + formula(
                    Txt("Kalima Tamjid", "কালিমায়ে তামজীদ"),
                    listOf(
                        glory, praise, Phrase("وَلَا إِلٰهَ إِلَّا اللهُ", "And there is no god but Allah.", "আর আল্লাহ ছাড়া কোনো ইলাহ নেই।"), greatest,
                        Phrase("وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللهِ", "And there is no power or strength except through Allah,", "আর কোনো শক্তি ও সামর্থ্য নেই আল্লাহ ছাড়া,"),
                        Phrase("الْعَلِيِّ الْعَظِيمِ", "the Most High, the Most Great.", "যিনি সুউচ্চ, মহান।"),
                    ),
                ) + meaning(greatest, praise, glory, at = 2),
            ),
            Lesson(
                "kalima-3", Txt("Iman Mujmal and Mufassal", "ঈমানে মুজমাল ও মুফাসসাল"), Txt("Read the short and the detailed statement of faith.", "ঈমানের সংক্ষিপ্ত ও বিস্তারিত ঘোষণা পড়া।"),
                formula(
                    Txt("Iman Mujmal", "ঈমানে মুজমাল"),
                    listOf(
                        Phrase("آمَنْتُ بِاللهِ كَمَا هُوَ", "I believe in Allah as He is,", "আমি আল্লাহর প্রতি ঈমান আনলাম, যেমন তিনি আছেন,"), Phrase("بِأَسْمَائِهِ وَصِفَاتِهِ", "with His names and His attributes,", "তাঁর নাম ও গুণাবলিসহ,"),
                        Phrase("وَقَبِلْتُ جَمِيعَ أَحْكَامِهِ وَأَرْكَانِهِ", "and I accept all His rulings and His pillars.", "আর তাঁর সব হুকুম ও বিধান মেনে নিলাম।"),
                    ),
                ) + formula(
                    Txt("Iman Mufassal", "ঈমানে মুফাসসাল"),
                    listOf(
                        Phrase("آمَنْتُ بِاللهِ", "I believe in Allah,", "আমি ঈমান আনলাম আল্লাহর প্রতি,"), angels, books, messengers, Phrase("وَالْيَوْمِ الْآخِرِ", "and the Last Day,", "শেষ দিনের প্রতি,"),
                        Phrase("وَالْقَدَرِ خَيْرِهِ وَشَرِّهِ مِنَ اللهِ تَعَالَى", "and destiny, its good and its bad, from Allah the Exalted,", "তাকদীরের প্রতি, যার ভালো ও মন্দ আল্লাহ তাআলার পক্ষ থেকে,"),
                        Phrase("وَالْبَعْثِ بَعْدَ الْمَوْتِ", "and being raised after death.", "এবং মৃত্যুর পর পুনরুত্থানের প্রতি।"),
                    ),
                ) + meaning(books, angels, messengers, at = 1),
            ),
        ),
    )
}
