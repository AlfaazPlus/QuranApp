package com.quranapp.android.learn.content

import com.quranapp.android.learn.*

/** [example].label is the plain meaning of the word in that verse. */
data class VocabWord(val example: Example, val group: Txt)

val vocabularyTable: List<VocabWord> by lazy {
    val rows = vocabFatihahRows() + vocabNameRows() + vocabLinkRows() + vocabPeopleRows() +
        vocabTimeRows() + vocabDeedRows() + vocabShortSurahRows()
    rows.map { VocabWord(vocabSpell(it.example), it.group) }
}

// ---------- Spelling ----------
// Text editors may store a vowel before its shaddah, and alif with maddah as one character.
// The Quran text puts the shaddah first and keeps the maddah separate. Match that everywhere.

private val vocabVowelBeforeShaddah = Regex("([\u064B-\u0650])\u0651")

private fun vocabSpell(text: String): String =
    vocabVowelBeforeShaddah.replace(text.replace("\u0622", "\u0627\u0653")) { "\u0651" + it.groupValues[1] }

private fun vocabSpell(text: Txt) = Txt(vocabSpell(text.en), vocabSpell(text.bn))

private fun vocabSpellSpans(spans: List<Span>) = spans.map { it.copy(text = vocabSpell(it.text)) }

private fun vocabSpell(example: Example) = example.copy(
    arabic = vocabSpell(example.arabic), label = vocabSpell(example.label), spans = vocabSpellSpans(example.spans),
)

private fun vocabSpell(step: Step): Step = when (step) {
    is Drill -> step
    is Teach -> step.copy(
        title = vocabSpell(step.title), body = vocabSpell(step.body), arabic = step.arabic?.let { vocabSpell(it) },
        spans = vocabSpellSpans(step.spans), examples = step.examples.map { vocabSpell(it) },
    )
    is Choose -> step.copy(
        question = vocabSpell(step.question),
        options = step.options.map { Option(vocabSpell(it.text), vocabSpell(it.why)) },
        arabic = step.arabic?.let { vocabSpell(it) }, spans = vocabSpellSpans(step.spans),
    )
    is Listen -> step.copy(options = step.options.map { vocabSpell(it) }, why = vocabSpell(step.why))
    is Match -> step.copy(question = vocabSpell(step.question), pairs = step.pairs.map { vocabSpell(it) })
    is Tap -> step.copy(
        question = vocabSpell(step.question), arabic = vocabSpell(step.arabic),
        targets = vocabSpellSpans(step.targets), why = vocabSpell(step.why),
    )
    is Build -> step.copy(
        question = vocabSpell(step.question), parts = step.parts.map { vocabSpell(it) }, why = vocabSpell(step.why),
    )
    is Speak -> step.copy(
        arabic = vocabSpell(step.arabic), tip = vocabSpell(step.tip), spans = vocabSpellSpans(step.spans),
    )
}

/** Also used by GrammarContent.kt. */
internal fun vocabSpellStage(stage: Stage): Stage = stage.copy(
    lessons = stage.lessons.map { lesson ->
        Lesson(lesson.id, vocabSpell(lesson.title), vocabSpell(lesson.goal), lesson.steps.map { vocabSpell(it) })
    },
)

val vocabularyStage: Stage by lazy { vocabSpellStage(vocabBuildStage()) }

private fun vocabBuildStage(): Stage {
    return Stage(
        "words",
        Txt("Words you will meet often", "বারবার আসা শব্দ"),
        Txt("Learn common Quran words in small groups.", "কুরআনের পরিচিত শব্দ ছোট ছোট ভাগে শিখুন।"),
        listOf(
            vocabLessonFatihahOne(), vocabLessonFatihahTwo(), vocabLessonNames(), vocabLessonLinks(),
            vocabLessonPeople(), vocabLessonTime(), vocabLessonDeeds(), vocabLessonShortSurahs(),
        ),
    )
}

// ---------- Word table ----------

/** [core] is the part to color. A prefix such as "and" or "with" stays plain. */
private fun vocabRow(
    group: Txt, hue: Hue, word: String, arabic: String, en: String, bn: String, core: String = arabic,
) = VocabWord(Example(arabic, Txt(en, bn), listOf(Span(core, hue)), word), group)

private fun vocabFatihahRows(): List<VocabWord> {
    val g = Txt("Al-Fātiḥah", "সূরা ফাতিহা")
    return listOf(
        vocabRow(g, Hue.NOUN, "1:1:1", "بِسْمِ", "in the name of", "নামে", "سْمِ"),
        vocabRow(g, Hue.NOUN, "1:2:1", "ٱلْحَمْدُ", "all praise", "সব প্রশংসা"),
        vocabRow(g, Hue.NOUN, "1:2:3", "رَبِّ", "Lord", "প্রতিপালক"),
        vocabRow(g, Hue.NOUN, "1:2:4", "ٱلْعَٰلَمِينَ", "the worlds", "জগৎসমূহ"),
        vocabRow(g, Hue.NOUN, "1:4:1", "مَٰلِكِ", "Master", "মালিক"),
        vocabRow(g, Hue.NOUN, "1:4:2", "يَوْمِ", "day", "দিন"),
        vocabRow(g, Hue.NOUN, "1:4:3", "ٱلدِّينِ", "the Judgment", "বিচার"),
        vocabRow(g, Hue.PRONOUN, "1:5:1", "إِيَّاكَ", "You alone", "শুধু আপনাকেই"),
        vocabRow(g, Hue.VERB, "1:5:2", "نَعْبُدُ", "we worship", "আমরা ইবাদত করি"),
        vocabRow(g, Hue.VERB, "1:5:4", "نَسْتَعِينُ", "we ask for help", "আমরা সাহায্য চাই"),
        vocabRow(g, Hue.VERB, "1:6:1", "ٱهْدِنَا", "guide us", "আমাদের পথ দেখান", "ٱهْدِ"),
        vocabRow(g, Hue.NOUN, "1:6:2", "ٱلصِّرَٰطَ", "the path", "পথ"),
        vocabRow(g, Hue.NOUN, "1:6:3", "ٱلْمُسْتَقِيمَ", "the straight", "সরল"),
        vocabRow(g, Hue.NOUN, "1:7:2", "ٱلَّذِينَ", "those who", "যাদের"),
        vocabRow(g, Hue.VERB, "1:7:3", "أَنْعَمْتَ", "You have blessed", "আপনি অনুগ্রহ করেছেন"),
        vocabRow(g, Hue.NOUN, "1:7:5", "غَيْرِ", "not, other than", "নয়, ছাড়া অন্য"),
        vocabRow(g, Hue.NOUN, "1:7:9", "ٱلضَّآلِّينَ", "those who are astray", "যারা পথ হারিয়েছে"),
    )
}

private fun vocabNameRows(): List<VocabWord> {
    val g = Txt("Names and qualities of Allah", "আল্লাহর নাম ও গুণ")
    return listOf(
        vocabRow(g, Hue.NOUN, "1:1:2", "ٱللَّهِ", "Allah", "আল্লাহ"),
        vocabRow(g, Hue.NOUN, "1:1:3", "ٱلرَّحْمَٰنِ", "the Most Merciful", "পরম করুণাময়"),
        vocabRow(g, Hue.NOUN, "1:1:4", "ٱلرَّحِيمِ", "the Ever Merciful", "অতি দয়ালু"),
        vocabRow(g, Hue.NOUN, "112:1:4", "أَحَدٌ", "One", "এক"),
        vocabRow(g, Hue.NOUN, "112:2:2", "ٱلصَّمَدُ", "the One all depend on", "যাঁর ওপর সবাই নির্ভর করে"),
        vocabRow(g, Hue.NOUN, "114:2:1", "مَلِكِ", "King", "অধিপতি"),
        vocabRow(g, Hue.NOUN, "114:3:1", "إِلَٰهِ", "God", "উপাস্য"),
        vocabRow(g, Hue.NOUN, "96:3:3", "ٱلْأَكْرَمُ", "the Most Generous", "পরম দানশীল"),
        vocabRow(g, Hue.NOUN, "95:8:4", "ٱلْحَٰكِمِينَ", "the judges", "বিচারকগণ"),
        vocabRow(g, Hue.NOUN, "110:1:3", "نَصْرُ", "help", "সাহায্য"),
    )
}

private fun vocabLinkRows(): List<VocabWord> {
    val g = Txt("Little connecting words", "ছোট সংযোগকারী শব্দ")
    return listOf(
        vocabRow(g, Hue.PARTICLE, "114:4:1", "مِن", "from", "থেকে"),
        vocabRow(g, Hue.PARTICLE, "97:1:3", "فِي", "in", "মধ্যে"),
        vocabRow(g, Hue.PARTICLE, "104:7:3", "عَلَى", "over", "ওপর"),
        vocabRow(g, Hue.PARTICLE, "96:8:2", "إِلَىٰ", "to", "দিকে"),
        vocabRow(g, Hue.NOUN, "94:5:2", "مَعَ", "with", "সঙ্গে"),
        vocabRow(g, Hue.PARTICLE, "112:3:1", "لَمْ", "did not", "করেননি (অতীতের না)"),
        vocabRow(g, Hue.PARTICLE, "109:2:1", "لَآ", "not", "না"),
        vocabRow(g, Hue.PARTICLE, "96:6:2", "إِنَّ", "indeed", "নিশ্চয়ই"),
        vocabRow(g, Hue.PARTICLE, "103:3:1", "إِلَّا", "except", "তবে ... ছাড়া"),
        vocabRow(g, Hue.NOUN, "113:3:4", "إِذَا", "when", "যখন"),
        vocabRow(g, Hue.PARTICLE, "97:5:3", "حَتَّىٰ", "until", "পর্যন্ত"),
        vocabRow(g, Hue.PARTICLE, "102:4:1", "ثُمَّ", "then", "তারপর"),
        vocabRow(g, Hue.NOUN, "113:2:3", "مَا", "what", "যা"),
        vocabRow(g, Hue.PRONOUN, "112:1:2", "هُوَ", "He", "তিনি"),
        vocabRow(g, Hue.NOUN, "114:5:1", "ٱلَّذِي", "the one who", "যে"),
    )
}

private fun vocabPeopleRows(): List<VocabWord> {
    val g = Txt("People and creation", "মানুষ ও সৃষ্টি")
    return listOf(
        vocabRow(g, Hue.NOUN, "114:1:4", "ٱلنَّاسِ", "the people", "মানুষেরা"),
        vocabRow(g, Hue.NOUN, "96:2:2", "ٱلْإِنسَٰنَ", "the human being", "মানুষ"),
        vocabRow(g, Hue.VERB, "96:2:1", "خَلَقَ", "He created", "তিনি সৃষ্টি করেছেন"),
        vocabRow(g, Hue.NOUN, "96:10:1", "عَبْدًا", "a servant", "একজন বান্দা"),
        vocabRow(g, Hue.NOUN, "114:6:2", "ٱلْجِنَّةِ", "the jinn", "জিন"),
        vocabRow(g, Hue.NOUN, "93:9:2", "ٱلْيَتِيمَ", "the orphan", "এতিম"),
        vocabRow(g, Hue.NOUN, "93:10:2", "ٱلسَّآئِلَ", "the one who asks", "যে চায়"),
        vocabRow(g, Hue.NOUN, "107:3:5", "ٱلْمِسْكِينِ", "the poor person", "অভাবী মানুষ"),
        vocabRow(g, Hue.NOUN, "97:4:2", "ٱلْمَلَٰٓئِكَةُ", "the angels", "ফেরেশতারা"),
        vocabRow(g, Hue.NOUN, "114:5:4", "صُدُورِ", "chests", "বুক (বহুবচন)"),
        vocabRow(g, Hue.NOUN, "105:1:7", "ٱلْفِيلِ", "the elephant", "হাতি"),
        vocabRow(g, Hue.NOUN, "105:3:3", "طَيْرًا", "birds", "পাখি"),
    )
}

private fun vocabTimeRows(): List<VocabWord> {
    val g = Txt("Time and nature", "সময় ও প্রকৃতি")
    return listOf(
        vocabRow(g, Hue.NOUN, "93:1:1", "وَٱلضُّحَىٰ", "by the morning light", "সকালের আলোর শপথ", "ٱلضُّحَىٰ"),
        vocabRow(g, Hue.NOUN, "93:2:1", "وَٱلَّيْلِ", "by the night", "রাতের শপথ", "ٱلَّيْلِ"),
        vocabRow(g, Hue.NOUN, "103:1:1", "وَٱلْعَصْرِ", "by time", "সময়ের শপথ", "ٱلْعَصْرِ"),
        vocabRow(g, Hue.NOUN, "97:1:4", "لَيْلَةِ", "night", "রাত"),
        vocabRow(g, Hue.NOUN, "97:5:5", "ٱلْفَجْرِ", "the dawn", "ফজর"),
        vocabRow(g, Hue.NOUN, "113:1:4", "ٱلْفَلَقِ", "the daybreak", "ভোরের আলো"),
        vocabRow(g, Hue.NOUN, "97:3:5", "أَلْفِ", "a thousand", "এক হাজার"),
        vocabRow(g, Hue.NOUN, "97:3:6", "شَهْرٍ", "months", "মাস"),
        vocabRow(g, Hue.NOUN, "99:1:3", "ٱلْأَرْضُ", "the earth", "পৃথিবী"),
        vocabRow(g, Hue.NOUN, "101:5:2", "ٱلْجِبَالُ", "the mountains", "পাহাড়গুলো"),
        vocabRow(g, Hue.NOUN, "98:8:9", "ٱلْأَنْهَٰرُ", "the rivers", "নদীগুলো"),
        vocabRow(g, Hue.NOUN, "106:2:3", "ٱلشِّتَآءِ", "the winter", "শীতকাল"),
        vocabRow(g, Hue.NOUN, "106:2:4", "وَٱلصَّيْفِ", "and the summer", "এবং গ্রীষ্মকাল", "ٱلصَّيْفِ"),
        vocabRow(g, Hue.NOUN, "101:11:1", "نَارٌ", "a fire", "আগুন"),
        vocabRow(g, Hue.NOUN, "95:3:2", "ٱلْبَلَدِ", "the city", "শহর"),
    )
}

private fun vocabDeedRows(): List<VocabWord> {
    val g = Txt("Belief and deeds", "ঈমান ও কাজ")
    return listOf(
        vocabRow(g, Hue.VERB, "103:3:3", "ءَامَنُوا", "they believed", "তারা ঈমান এনেছে"),
        vocabRow(g, Hue.VERB, "103:3:4", "وَعَمِلُوا", "and they did", "এবং তারা করেছে", "عَمِلُوا"),
        vocabRow(g, Hue.NOUN, "103:3:5", "ٱلصَّٰلِحَٰتِ", "good deeds", "ভালো কাজ"),
        vocabRow(g, Hue.NOUN, "103:3:7", "بِٱلْحَقِّ", "to the truth", "সত্যের", "ٱلْحَقِّ"),
        vocabRow(g, Hue.NOUN, "103:3:9", "بِٱلصَّبْرِ", "to patience", "ধৈর্যের", "ٱلصَّبْرِ"),
        vocabRow(g, Hue.NOUN, "98:5:11", "ٱلصَّلَوٰةَ", "the prayer", "নামাজ"),
        vocabRow(g, Hue.NOUN, "98:5:13", "ٱلزَّكَوٰةَ", "the zakah", "যাকাত"),
        vocabRow(g, Hue.NOUN, "98:1:7", "ٱلْكِتَٰبِ", "the Book", "কিতাব"),
        vocabRow(g, Hue.NOUN, "95:6:7", "أَجْرٌ", "a reward", "প্রতিদান"),
        vocabRow(g, Hue.VERB, "96:1:1", "ٱقْرَأْ", "read, recite", "পড়ুন"),
        vocabRow(g, Hue.VERB, "96:4:2", "عَلَّمَ", "He taught", "তিনি শিখিয়েছেন"),
        vocabRow(g, Hue.NOUN, "96:4:3", "بِٱلْقَلَمِ", "by the pen", "কলম দিয়ে", "ٱلْقَلَمِ"),
        vocabRow(g, Hue.VERB, "109:2:2", "أَعْبُدُ", "I worship", "আমি ইবাদত করি"),
        vocabRow(g, Hue.VERB, "110:3:1", "فَسَبِّحْ", "so glorify", "তাই পবিত্রতা ঘোষণা করুন", "سَبِّحْ"),
        vocabRow(g, Hue.VERB, "110:3:4", "وَٱسْتَغْفِرْهُ", "and ask His forgiveness", "এবং তাঁর কাছে ক্ষমা চান", "ٱسْتَغْفِرْ"),
    )
}

private fun vocabShortSurahRows(): List<VocabWord> {
    val g = Txt("Words of the short surahs", "ছোট সূরার শব্দ")
    return listOf(
        vocabRow(g, Hue.VERB, "112:1:1", "قُلْ", "say", "বলুন"),
        vocabRow(g, Hue.VERB, "113:1:2", "أَعُوذُ", "I seek refuge", "আমি আশ্রয় চাই"),
        vocabRow(g, Hue.NOUN, "113:2:2", "شَرِّ", "evil, harm", "অনিষ্ট"),
        vocabRow(g, Hue.NOUN, "113:5:3", "حَاسِدٍ", "an envier", "হিংসুক"),
        vocabRow(g, Hue.NOUN, "114:4:3", "ٱلْوَسْوَاسِ", "the whisperer", "কুমন্ত্রণাদাতা"),
        vocabRow(g, Hue.NOUN, "94:5:3", "ٱلْعُسْرِ", "the hardship", "কষ্ট"),
        vocabRow(g, Hue.NOUN, "94:5:4", "يُسْرًا", "ease", "স্বস্তি"),
        vocabRow(g, Hue.NOUN, "103:2:4", "خُسْرٍ", "loss", "ক্ষতি"),
        vocabRow(g, Hue.VERB, "108:1:2", "أَعْطَيْنَٰكَ", "We have given you", "আমরা আপনাকে দিয়েছি", "أَعْطَيْ"),
        vocabRow(g, Hue.VERB, "108:2:1", "فَصَلِّ", "so pray", "তাই নামাজ পড়ুন", "صَلِّ"),
        vocabRow(g, Hue.VERB, "110:1:2", "جَآءَ", "comes", "আসে"),
        vocabRow(g, Hue.NOUN, "110:1:5", "وَٱلْفَتْحُ", "and the victory", "এবং বিজয়", "ٱلْفَتْحُ"),
        vocabRow(g, Hue.NOUN, "111:2:4", "مَالُهُۥ", "his wealth", "তার সম্পদ", "مَالُ"),
        vocabRow(g, Hue.NOUN, "106:3:4", "ٱلْبَيْتِ", "the House", "ঘর"),
        vocabRow(g, Hue.NOUN, "106:4:4", "جُوعٍ", "hunger", "ক্ষুধা"),
        vocabRow(g, Hue.NOUN, "109:6:2", "دِينُكُمْ", "your religion", "তোমাদের দ্বীন", "دِينُ"),
    )
}

// ---------- Step helpers. Each one reads the word table, so meanings stay the same everywhere. ----------

private fun vocabEx(word: String): Example = vocabularyTable.first { it.example.word == word }.example

private fun vocabTeach(title: Txt, body: Txt, vararg words: String) =
    Teach(title, body, examples = words.map { vocabEx(it) })

private fun vocabOptions(word: String, at: Int, others: Array<out String>): List<Example> {
    val list = others.map { vocabEx(it) }.toMutableList()
    list.add(at, vocabEx(word))
    return list
}

/** Shows an Arabic word. The learner picks its meaning. */
private fun vocabMeaning(word: String, at: Int, vararg others: String): Choose {
    val target = vocabEx(word)
    val options = vocabOptions(word, at, others).map { choice ->
        val why = if (choice.word == word) {
            Txt(
                "Yes. ${target.arabic} means “${target.label.en}”.",
                "ঠিক। ${target.arabic} অর্থ “${target.label.bn}”।",
            )
        } else {
            Txt(
                "“${choice.label.en}” is the meaning of ${choice.arabic}. Compare its letters with ${target.arabic}.",
                "“${choice.label.bn}” হলো ${choice.arabic} শব্দের অর্থ। ${target.arabic} শব্দের হরফের সঙ্গে মিলিয়ে দেখুন।",
            )
        }
        Option(choice.label, why)
    }
    return Choose(
        Txt("What does this word mean here?", "এখানে শব্দটির অর্থ কী?"),
        options, at, target.arabic, target.spans, target.word,
    )
}

/** Shows a meaning. The learner picks the Arabic word. */
private fun vocabPick(word: String, at: Int, vararg others: String): Choose {
    val target = vocabEx(word)
    val options = vocabOptions(word, at, others).map { choice ->
        val why = if (choice.word == word) {
            Txt(
                "Yes. ${choice.arabic} means “${choice.label.en}”.",
                "ঠিক। ${choice.arabic} অর্থ “${choice.label.bn}”।",
            )
        } else {
            Txt(
                "${choice.arabic} means “${choice.label.en}”. We need “${target.label.en}”.",
                "${choice.arabic} অর্থ “${choice.label.bn}”। আমরা খুঁজছি “${target.label.bn}”।",
            )
        }
        Option(Txt(choice.arabic, choice.arabic), why)
    }
    return Choose(
        Txt("Which word means “${target.label.en}”?", "কোন শব্দের অর্থ “${target.label.bn}”?"),
        options, at,
    )
}

private fun vocabListen(word: String, at: Int, vararg others: String): Listen {
    val target = vocabEx(word)
    return Listen(
        vocabOptions(word, at, others), at,
        Txt(
            "You heard ${target.arabic}. It means “${target.label.en}”.",
            "আপনি শুনেছেন ${target.arabic}। এর অর্থ “${target.label.bn}”।",
        ),
    )
}

private fun vocabMatch(vararg words: String) =
    Match(Txt("Match each word to its meaning.", "শব্দের সঙ্গে অর্থ মেলান।"), words.map { vocabEx(it) })

// ---------- Lessons ----------

private fun vocabLessonFatihahOne() = Lesson(
    "words-1",
    Txt("Al-Fātiḥah: the opening", "সূরা ফাতিহা: শুরুর অংশ"),
    Txt("Know the main words of verses 1 to 4.", "১ থেকে ৪ আয়াতের মূল শব্দগুলো চিনুন।"),
    listOf(
        vocabTeach(
            Txt("In the name of", "নামে"),
            Txt("The colored part means “name”. The small بِ in front adds “in” or “with”.", "রঙিন অংশের অর্থ “নাম”। সামনের ছোট بِ যোগ করে “সঙ্গে” বা “-এ”।"),
            "1:1:1",
        ),
        vocabTeach(
            Txt("Praise", "প্রশংসা"),
            Txt("You may know this word from al-ḥamdu lillāh. It means all praise.", "আলহামদুলিল্লাহ বলার সময় এই শব্দটি বলেন। এর অর্থ সব প্রশংসা।"),
            "1:2:1",
        ),
        vocabTeach(
            Txt("Lord of the worlds", "জগৎসমূহের প্রতিপালক"),
            Txt("These two words stand side by side in verse 2. Read the first, then the second.", "২ নম্বর আয়াতে শব্দ দুটি পাশাপাশি আছে। আগে প্রথমটি, পরে দ্বিতীয়টি পড়ুন।"),
            "1:2:3", "1:2:4",
        ),
        vocabMeaning("1:2:1", 1, "1:2:3", "1:2:4"),
        vocabTeach(
            Txt("Master of the Day", "দিনের মালিক"),
            Txt("Verse 4 has three words. Together they say “Master of the Day of Judgment”.", "৪ নম্বর আয়াতে তিনটি শব্দ। একসঙ্গে অর্থ “বিচার দিনের মালিক”।"),
            "1:4:1", "1:4:2", "1:4:3",
        ),
        vocabMatch("1:2:3", "1:4:2", "1:2:1", "1:2:4"),
        vocabListen("1:4:2", 2, "1:2:3", "1:4:3"),
        Build(
            Txt("Put verse 4 in order: Master, Day, the Judgment.", "৪ নম্বর আয়াত সাজান: মালিক, দিন, বিচার।"),
            listOf("مَٰلِكِ", "يَوْمِ", "ٱلدِّينِ"),
            Txt("“Master” comes first. “Day” and “the Judgment” follow it.", "প্রথমে “মালিক”। তারপর “দিন” ও “বিচার”।"),
        ),
        Tap(
            Txt("Tap the word that means “Lord”.", "যে শব্দের অর্থ “প্রতিপালক”, সেটিতে চাপুন।"),
            "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
            listOf(Span("رَبِّ", Hue.NOUN)),
            Txt("رَبِّ means Lord. It stands just before “the worlds”.", "رَبِّ অর্থ প্রতিপালক। এটি “জগৎসমূহ” শব্দের ঠিক আগে আছে।"),
        ),
        vocabPick("1:4:3", 0, "1:4:1", "1:2:4"),
    ),
)

private fun vocabLessonFatihahTwo() = Lesson(
    "words-2",
    Txt("Al-Fātiḥah: asking for guidance", "সূরা ফাতিহা: পথ চাওয়া"),
    Txt("Know the main words of verses 5 to 7.", "৫ থেকে ৭ আয়াতের মূল শব্দগুলো চিনুন।"),
    listOf(
        vocabTeach(
            Txt("You alone", "শুধু আপনাকেই"),
            Txt("This word comes at the front of verse 5. That place adds the sense of “only You”.", "৫ নম্বর আয়াতের শুরুতেই এই শব্দ। শুরুতে বসায় অর্থ হয় “শুধু আপনাকেই”।"),
            "1:5:1",
        ),
        vocabTeach(
            Txt("Two things we do", "আমাদের দুটি কাজ"),
            Txt("Both words start with نَ. Here that letter means “we”.", "দুটি শব্দই نَ দিয়ে শুরু। এখানে এই হরফের অর্থ “আমরা”।"),
            "1:5:2", "1:5:4",
        ),
        vocabMeaning("1:5:4", 2, "1:5:1", "1:5:2"),
        vocabTeach(
            Txt("The request", "যা চাওয়া হয়"),
            Txt("Verse 6 asks for one thing: guide us to the straight path.", "৬ নম্বর আয়াতে একটি চাওয়া: আমাদের সরল পথ দেখান।"),
            "1:6:1", "1:6:2", "1:6:3",
        ),
        Build(
            Txt("Build verse 6: guide us, the path, the straight.", "৬ নম্বর আয়াত সাজান: আমাদের দেখান, পথ, সরল।"),
            listOf("ٱهْدِنَا", "ٱلصِّرَٰطَ", "ٱلْمُسْتَقِيمَ"),
            Txt("In Arabic “the path” comes first. Its description, “the straight”, comes after it.", "আরবিতে আগে “পথ” আসে। তার বর্ণনা “সরল” পরে আসে।"),
        ),
        vocabListen("1:6:2", 0, "1:6:3", "1:6:1"),
        vocabTeach(
            Txt("Whose path?", "কাদের পথ?"),
            Txt("Verse 7 describes people. These words help you follow it.", "৭ নম্বর আয়াতে মানুষের বর্ণনা আছে। এই শব্দগুলো চিনলে বুঝতে সহজ হয়।"),
            "1:7:2", "1:7:3", "1:7:5", "1:7:9",
        ),
        vocabMatch("1:7:3", "1:6:1", "1:7:9", "1:5:2"),
        Tap(
            Txt("Tap the word that means “we worship”.", "যে শব্দের অর্থ “আমরা ইবাদত করি”, সেটিতে চাপুন।"),
            "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
            listOf(Span("نَعْبُدُ", Hue.VERB)),
            Txt("نَعْبُدُ means we worship. The other verb, نَسْتَعِينُ, means we ask for help.", "نَعْبُدُ অর্থ আমরা ইবাদত করি। অন্য ক্রিয়া نَسْتَعِينُ অর্থ আমরা সাহায্য চাই।"),
        ),
        vocabPick("1:7:2", 1, "1:7:5", "1:7:9"),
    ),
)

private fun vocabLessonNames() = Lesson(
    "words-3",
    Txt("Names and qualities of Allah", "আল্লাহর নাম ও গুণ"),
    Txt("Recognize names of Allah in short verses.", "ছোট আয়াতে আল্লাহর নাম চিনুন।"),
    listOf(
        vocabTeach(
            Txt("The name Allah", "আল্লাহ নাম"),
            Txt("Look for the doubled lām and the round هِ at the end.", "শাদ্দাযুক্ত লাম আর শেষের গোল هِ দেখুন।"),
            "1:1:2",
        ),
        vocabTeach(
            Txt("Two words of mercy", "দয়ার দুটি শব্দ"),
            Txt("Both share the letters ر ح م. Those letters carry the idea of mercy.", "দুটিতেই ر ح م হরফ আছে। এই হরফগুলো দয়ার অর্থ বহন করে।"),
            "1:1:3", "1:1:4",
        ),
        Tap(
            Txt("Tap the two words of mercy.", "দয়ার শব্দ দুটিতে চাপুন।"),
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            listOf(Span("ٱلرَّحْمَٰنِ", Hue.NOUN), Span("ٱلرَّحِيمِ", Hue.NOUN)),
            Txt("They are the last two words. Each has ر then ح then م.", "শেষের শব্দ দুটি। প্রতিটিতে পরপর ر ح م আছে।"),
        ),
        vocabTeach(
            Txt("King and God", "অধিপতি ও উপাস্য"),
            Txt("Surah an-Nās uses these words one verse after the other.", "সূরা নাসে পরপর দুই আয়াতে শব্দ দুটি আছে।"),
            "114:2:1", "114:3:1",
        ),
        vocabMeaning("114:2:1", 0, "114:3:1", "1:1:4"),
        vocabTeach(
            Txt("Words of al-Ikhlāṣ", "সূরা ইখলাসের শব্দ"),
            Txt("The first word ends verse 1. The second ends verse 2.", "প্রথমটি ১ নম্বর আয়াতের শেষে। দ্বিতীয়টি ২ নম্বর আয়াতের শেষে।"),
            "112:1:4", "112:2:2",
        ),
        Build(
            Txt("Build the first verse: Say, He, Allah, One.", "প্রথম আয়াত সাজান: বলুন, তিনি, আল্লাহ, এক।"),
            listOf("قُلْ", "هُوَ", "ٱللَّهُ", "أَحَدٌ"),
            Txt("The verse starts with “say” and ends with “One”.", "আয়াতটি “বলুন” দিয়ে শুরু, “এক” দিয়ে শেষ।"),
        ),
        vocabListen("112:2:2", 1, "112:1:4", "114:3:1"),
        vocabTeach(
            Txt("Three more words", "আরও তিনটি শব্দ"),
            Txt("“The judges” is plural. Its verse calls Allah the most just of the judges. “Help” is from the phrase “the help of Allah”.", "“বিচারকগণ” বহুবচন। ওই আয়াতে আল্লাহকে শ্রেষ্ঠ বিচারক বলা হয়েছে। “সাহায্য” এসেছে “আল্লাহর সাহায্য” কথায়।"),
            "96:3:3", "95:8:4", "110:1:3",
        ),
        vocabMatch("112:1:4", "96:3:3", "110:1:3", "114:3:1"),
        vocabPick("96:3:3", 2, "95:8:4", "1:1:3"),
    ),
)

private fun vocabLessonLinks() = Lesson(
    "words-4",
    Txt("Little connecting words", "ছোট সংযোগকারী শব্দ"),
    Txt("Spot the small words that hold a verse together.", "যে ছোট শব্দগুলো বাক্য জোড়ে, সেগুলো চিনুন।"),
    listOf(
        vocabTeach(
            Txt("From, in, over", "থেকে, মধ্যে, ওপর"),
            Txt("These words tell you where. You will see them on almost every page.", "এই শব্দগুলো জায়গা বোঝায়। প্রায় প্রতি পৃষ্ঠায় এদের পাবেন।"),
            "114:4:1", "97:1:3", "104:7:3",
        ),
        vocabTeach(
            Txt("To and with", "দিকে ও সঙ্গে"),
            Txt("The first points to a goal. The second keeps things together.", "প্রথমটি গন্তব্য দেখায়। দ্বিতীয়টি একসঙ্গে থাকা বোঝায়।"),
            "96:8:2", "94:5:2",
        ),
        vocabMatch("97:1:3", "96:8:2", "114:4:1", "94:5:2"),
        vocabTeach(
            Txt("Two ways to say no", "না বলার দুটি শব্দ"),
            Txt("Both make a sentence negative. لَمْ speaks about the past.", "দুটিই বাক্যে না যোগ করে। لَمْ অতীতের কথা বলে।"),
            "109:2:1", "112:3:1",
        ),
        vocabMeaning("112:3:1", 1, "109:2:1", "96:8:2"),
        vocabTeach(
            Txt("Look twice", "ভালো করে দেখুন"),
            Txt("These two look alike. The first has a doubled ن. The second has a doubled ل.", "শব্দ দুটি দেখতে কাছাকাছি। প্রথমটিতে ن দ্বিগুণ। দ্বিতীয়টিতে ل দ্বিগুণ।"),
            "96:6:2", "103:3:1",
        ),
        vocabPick("103:3:1", 2, "96:6:2", "96:8:2"),
        vocabTeach(
            Txt("When, until, then", "যখন, পর্যন্ত, তারপর"),
            Txt("These words put events in order.", "এই শব্দগুলো ঘটনার সময় ও ক্রম দেখায়।"),
            "113:3:4", "97:5:3", "102:4:1",
        ),
        vocabListen("102:4:1", 0, "97:5:3", "113:3:4"),
        vocabTeach(
            Txt("What, He, the one who", "যা, তিনি, যে"),
            Txt("These words point to someone or something.", "এই শব্দগুলো কাউকে বা কিছুকে দেখায়।"),
            "113:2:3", "112:1:2", "114:5:1",
        ),
        Build(
            Txt("Build: from, the evil of, what, He created.", "সাজান: থেকে, অনিষ্ট, যা, তিনি সৃষ্টি করেছেন।"),
            listOf("مِن", "شَرِّ", "مَا", "خَلَقَ"),
            Txt("“From” starts the verse. “What” comes just before “He created”.", "“থেকে” দিয়ে শুরু। “যা” আসে “তিনি সৃষ্টি করেছেন” কথার ঠিক আগে।"),
        ),
        Tap(
            Txt("Tap the word that means “in”.", "যে শব্দের অর্থ “মধ্যে”, সেটিতে চাপুন।"),
            "ٱلَّذِي يُوَسْوِسُ فِي صُدُورِ ٱلنَّاسِ",
            listOf(Span("فِي", Hue.PARTICLE)),
            Txt("فِي means in. The next word, “chests”, tells you in what.", "فِي অর্থ মধ্যে। পরের শব্দ “বুক” বলে দেয় কিসের মধ্যে।"),
        ),
    ),
)

private fun vocabLessonPeople() = Lesson(
    "words-5",
    Txt("People and creation", "মানুষ ও সৃষ্টি"),
    Txt("Name people and other creatures in the short surahs.", "ছোট সূরায় মানুষ ও অন্য সৃষ্টির নাম চিনুন।"),
    listOf(
        vocabTeach(
            Txt("People and a person", "মানুষেরা ও মানুষ"),
            Txt("The first word means many people. The second means the human being.", "প্রথম শব্দে অনেক মানুষ বোঝায়। দ্বিতীয়টি মানুষ, একবচন।"),
            "114:1:4", "96:2:2",
        ),
        vocabTeach(
            Txt("Created", "সৃষ্টি করেছেন"),
            Txt("This is an action word. In this verse it comes before “the human being”.", "এটি কাজের শব্দ। এই আয়াতে এটি “মানুষ” শব্দের আগে এসেছে।"),
            "96:2:1",
        ),
        Build(
            Txt("Build: He created, the human being, from, a clinging clot.", "সাজান: তিনি সৃষ্টি করেছেন, মানুষ, থেকে, জমাট রক্ত।"),
            listOf("خَلَقَ", "ٱلْإِنسَٰنَ", "مِنْ", "عَلَقٍ"),
            Txt("The action comes first here. “From” stands before the last word.", "এখানে কাজের শব্দ আগে। “থেকে” শেষ শব্দের আগে বসেছে।"),
        ),
        vocabTeach(
            Txt("People in need", "যাদের সাহায্য দরকার"),
            Txt("Surahs aḍ-Ḍuḥā and al-Māʿūn mention these people.", "সূরা দুহা ও সূরা মাউনে এই মানুষদের কথা আছে।"),
            "93:9:2", "93:10:2", "107:3:5",
        ),
        vocabMatch("93:9:2", "107:3:5", "114:1:4", "93:10:2"),
        vocabTeach(
            Txt("Angels and jinn", "ফেরেশতা ও জিন"),
            Txt("Both words end in the round ة. Look for its two dots.", "দুটি শব্দের শেষেই গোল ة আছে। এর দুই বিন্দু দেখুন।"),
            "97:4:2", "114:6:2",
        ),
        vocabMeaning("97:4:2", 2, "114:6:2", "93:9:2"),
        vocabTeach(
            Txt("Animals of al-Fīl", "সূরা ফিলের প্রাণী"),
            Txt("The surah is named after the first word.", "প্রথম শব্দটি দিয়েই সূরার নাম।"),
            "105:1:7", "105:3:3",
        ),
        vocabListen("105:3:3", 1, "105:1:7", "114:6:2"),
        vocabTeach(
            Txt("A servant and chests", "বান্দা ও বুক"),
            Txt("The first word is one person. The second is plural.", "প্রথম শব্দে একজন মানুষ বোঝায়। দ্বিতীয়টি বহুবচন।"),
            "96:10:1", "114:5:4",
        ),
        vocabPick("96:10:1", 0, "114:5:4", "105:1:7"),
        Tap(
            Txt("Tap the word that means “the people”.", "যে শব্দের অর্থ “মানুষেরা”, সেটিতে চাপুন।"),
            "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ",
            listOf(Span("ٱلنَّاسِ", Hue.NOUN)),
            Txt("ٱلنَّاسِ means the people. The وَ before it means “and”.", "ٱلنَّاسِ অর্থ মানুষেরা। আগের وَ অর্থ “এবং”।"),
        ),
    ),
)

private fun vocabLessonTime() = Lesson(
    "words-6",
    Txt("Time and nature", "সময় ও প্রকৃতি"),
    Txt("Know words for day, night, earth and seasons.", "দিন, রাত, পৃথিবী ও ঋতুর শব্দ চিনুন।"),
    listOf(
        vocabTeach(
            Txt("An oath at the start", "শুরুতে শপথ"),
            Txt("Some surahs open with an oath. There وَ means “by”, not “and”.", "কিছু সূরা শপথ দিয়ে শুরু হয়। সেখানে وَ অর্থ “শপথ”, “এবং” নয়।"),
            "93:1:1", "93:2:1", "103:1:1",
        ),
        vocabTeach(
            Txt("First light", "ভোরের সময়"),
            Txt("Both words are about the start of the day.", "দুটি শব্দই দিনের শুরুর কথা বলে।"),
            "97:5:5", "113:1:4",
        ),
        Build(
            Txt("Build: until, the rising of, the dawn.", "সাজান: পর্যন্ত, উদয়, ফজর।"),
            listOf("حَتَّىٰ", "مَطْلَعِ", "ٱلْفَجْرِ"),
            Txt("“Until” leads. “The dawn” ends the verse.", "“পর্যন্ত” আগে। “ফজর” দিয়ে আয়াত শেষ।"),
        ),
        vocabTeach(
            Txt("A night and a thousand months", "এক রাত ও হাজার মাস"),
            Txt("Surah al-Qadr uses these words. After “a thousand”, Arabic uses the singular word for month.", "সূরা কদরে এই শব্দগুলো আছে। “এক হাজার” এর পর আরবিতে মাস শব্দটি একবচনে বসে।"),
            "97:1:4", "97:3:5", "97:3:6",
        ),
        vocabPick("97:3:6", 1, "97:1:4", "97:3:5"),
        vocabTeach(
            Txt("The land around us", "চারপাশের প্রকৃতি"),
            Txt("The second and third words are plural.", "দ্বিতীয় ও তৃতীয় শব্দ দুটি বহুবচন।"),
            "99:1:3", "101:5:2", "98:8:9",
        ),
        vocabMatch("98:8:9", "99:1:3", "97:5:5", "101:5:2"),
        Tap(
            Txt("Tap the word that means “the mountains”.", "যে শব্দের অর্থ “পাহাড়গুলো”, সেটিতে চাপুন।"),
            "وَتَكُونُ ٱلْجِبَالُ كَٱلْعِهْنِ ٱلْمَنفُوشِ",
            listOf(Span("ٱلْجِبَالُ", Hue.NOUN)),
            Txt("ٱلْجِبَالُ means the mountains. It is the second word.", "ٱلْجِبَالُ অর্থ পাহাড়গুলো। এটি দ্বিতীয় শব্দ।"),
        ),
        vocabTeach(
            Txt("Two seasons", "দুটি ঋতু"),
            Txt("Surah Quraysh mentions a journey in winter and in summer.", "সূরা কুরাইশে শীত ও গ্রীষ্মের সফরের কথা আছে।"),
            "106:2:3", "106:2:4",
        ),
        vocabListen("106:2:3", 2, "106:2:4", "98:8:9"),
        vocabTeach(
            Txt("Fire and city", "আগুন ও শহর"),
            Txt("One word has ٱلْ and means “the city”. The other has no ٱلْ and means “a fire”.", "একটিতে ٱلْ আছে, অর্থ নির্দিষ্ট শহর। অন্যটিতে ٱلْ নেই, অর্থ আগুন।"),
            "101:11:1", "95:3:2",
        ),
        vocabMeaning("95:3:2", 0, "101:11:1", "99:1:3"),
    ),
)

private fun vocabLessonDeeds() = Lesson(
    "words-7",
    Txt("Belief and deeds", "ঈমান ও কাজ"),
    Txt("Know words for believing, praying and learning.", "ঈমান, নামাজ ও শেখার শব্দ চিনুন।"),
    listOf(
        vocabTeach(
            Txt("Believed and did good", "ঈমান ও ভালো কাজ"),
            Txt("These three words often come together in the Quran.", "কুরআনে এই তিনটি শব্দ প্রায়ই একসঙ্গে আসে।"),
            "103:3:3", "103:3:4", "103:3:5",
        ),
        Build(
            Txt("Build: except, those who, believed, and did, good deeds.", "সাজান: তবে ছাড়া, যারা, ঈমান এনেছে, এবং করেছে, ভালো কাজ।"),
            listOf("إِلَّا", "ٱلَّذِينَ", "ءَامَنُوا", "وَعَمِلُوا", "ٱلصَّٰلِحَٰتِ"),
            Txt("“Believed” comes before “and did”. “Good deeds” completes “did”.", "“ঈমান এনেছে” আগে, “এবং করেছে” পরে। কী করেছে তা বলে “ভালো কাজ”।"),
        ),
        vocabTeach(
            Txt("Truth and patience", "সত্য ও ধৈর্য"),
            Txt("Both words have بِ in front. The verse speaks of urging each other to these two things.", "দুটি শব্দের আগেই بِ আছে। আয়াতে একে অন্যকে এই দুটির উপদেশ দেওয়ার কথা আছে।"),
            "103:3:7", "103:3:9",
        ),
        Tap(
            Txt("Tap the word for “patience”. Leave out the بِ.", "“ধৈর্য” শব্দে চাপুন। بِ বাদ দিন।"),
            "وَتَوَاصَوْا بِٱلْحَقِّ وَتَوَاصَوْا بِٱلصَّبْرِ",
            listOf(Span("ٱلصَّبْرِ", Hue.NOUN)),
            Txt("ٱلصَّبْرِ means patience. The بِ before it is a separate small word.", "ٱلصَّبْرِ অর্থ ধৈর্য। আগের بِ আলাদা একটি ছোট শব্দ।"),
        ),
        vocabTeach(
            Txt("Prayer and zakah", "নামাজ ও যাকাত"),
            Txt("Look at the وٰ in both words. You read it as a long ā.", "দুটি শব্দেই وٰ দেখুন। এটি লম্বা আ পড়তে হয়।"),
            "98:5:11", "98:5:13",
        ),
        vocabMeaning("98:5:11", 1, "98:5:13", "103:3:5"),
        vocabTeach(
            Txt("Read, teach, pen", "পড়া, শেখানো, কলম"),
            Txt("These words open Surah al-ʿAlaq.", "সূরা আলাকের শুরুতে এই শব্দগুলো আছে।"),
            "96:1:1", "96:4:2", "96:4:3",
        ),
        vocabListen("96:4:2", 0, "96:1:1", "96:4:3"),
        vocabTeach(
            Txt("Words of worship", "ইবাদতের শব্দ"),
            Txt("The first says what “I” do. The other two tell someone to do something.", "প্রথমটিতে “আমি” কী করি তা আছে। বাকি দুটিতে কিছু করতে বলা হয়েছে।"),
            "109:2:2", "110:3:1", "110:3:4",
        ),
        vocabMatch("110:3:1", "96:1:1", "109:2:2", "103:3:9"),
        vocabTeach(
            Txt("Book and reward", "কিতাব ও প্রতিদান"),
            Txt("The first has ٱلْ. The second ends in a double mark, so it means “a reward”.", "প্রথমটিতে ٱلْ আছে। দ্বিতীয়টির শেষে দুই পেশ, তাই এটি অনির্দিষ্ট।"),
            "98:1:7", "95:6:7",
        ),
        vocabPick("95:6:7", 2, "98:1:7", "96:4:3"),
    ),
)

private fun vocabLessonShortSurahs() = Lesson(
    "words-8",
    Txt("Words of the short surahs", "ছোট সূরার শব্দ"),
    Txt("Understand key words you may already recite.", "যে সূরাগুলো হয়তো পড়েন, তার মূল শব্দ বুঝুন।"),
    listOf(
        vocabTeach(
            Txt("Say: I seek refuge", "বলুন: আমি আশ্রয় চাই"),
            Txt("Surahs al-Falaq and an-Nās both open with these words.", "সূরা ফালাক ও সূরা নাস এই শব্দ দুটি দিয়ে শুরু।"),
            "112:1:1", "113:1:2",
        ),
        Build(
            Txt("Build: say, I seek refuge, in the Lord of, the daybreak.", "সাজান: বলুন, আমি আশ্রয় চাই, প্রতিপালকের কাছে, ভোরের আলো।"),
            listOf("قُلْ", "أَعُوذُ", "بِرَبِّ", "ٱلْفَلَقِ"),
            Txt("“Say” comes first. “The daybreak” ends the verse.", "“বলুন” আগে। “ভোরের আলো” দিয়ে আয়াত শেষ।"),
        ),
        vocabTeach(
            Txt("Refuge from what?", "কী থেকে আশ্রয়?"),
            Txt("These words name the harm and who brings it.", "এই শব্দগুলো অনিষ্ট এবং কে তা করে, সেটি বোঝায়।"),
            "113:2:2", "113:5:3", "114:4:3",
        ),
        vocabMeaning("113:5:3", 2, "114:4:3", "113:2:2"),
        vocabTeach(
            Txt("Three that look alike", "দেখতে কাছাকাছি তিনটি"),
            Txt("All three end in the letters س ر. The letter before them changes the meaning.", "তিনটির শেষেই س ر হরফ আছে। তার আগের হরফে অর্থ বদলে যায়।"),
            "94:5:3", "94:5:4", "103:2:4",
        ),
        vocabPick("94:5:4", 0, "94:5:3", "103:2:4"),
        vocabTeach(
            Txt("Words of al-Kawthar", "সূরা কাউসারের শব্দ"),
            Txt("One word tells what was given. The other tells the listener to pray.", "একটিতে দেওয়ার কথা আছে। অন্যটিতে নামাজ পড়তে বলা হয়েছে।"),
            "108:1:2", "108:2:1",
        ),
        vocabMatch("108:2:1", "94:5:3", "113:1:2", "108:1:2"),
        vocabTeach(
            Txt("Words of an-Naṣr", "সূরা নাসরের শব্দ"),
            Txt("The first is an action. The second is a thing with “and” in front.", "প্রথমটি একটি কাজ। দ্বিতীয়টি একটি নাম, আগে “এবং” আছে।"),
            "110:1:2", "110:1:5",
        ),
        vocabListen("110:1:5", 1, "110:1:2", "108:1:2"),
        vocabTeach(
            Txt("Wealth, House, hunger, religion", "সম্পদ, ঘর, ক্ষুধা, দ্বীন"),
            Txt("In the first and last words, the plain ending shows whose it is.", "প্রথম ও শেষ শব্দে রঙ ছাড়া শেষ অংশটি বলে জিনিসটি কার।"),
            "111:2:4", "106:3:4", "106:4:4", "109:6:2",
        ),
        Tap(
            Txt("Tap the word that means “his wealth”.", "যে শব্দের অর্থ “তার সম্পদ”, সেটিতে চাপুন।"),
            "مَآ أَغْنَىٰ عَنْهُ مَالُهُۥ وَمَا كَسَبَ",
            listOf(Span("مَالُهُۥ", Hue.NOUN)),
            Txt("مَالُ means wealth. The ending هُۥ means “his”.", "مَالُ অর্থ সম্পদ। শেষের هُۥ অর্থ “তার”।"),
        ),
    ),
)
