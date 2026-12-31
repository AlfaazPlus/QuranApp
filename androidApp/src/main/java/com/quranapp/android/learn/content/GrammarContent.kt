package com.quranapp.android.learn.content

import com.quranapp.android.learn.*

/** [vocabSpellStage] puts Arabic marks in the same order as the Quran text. */
val grammarStage: Stage by lazy { vocabSpellStage(grammarBuildStage()) }

private fun grammarBuildStage(): Stage {
    return Stage(
        "grammar",
        Txt("How Arabic builds meaning", "আরবিতে অর্থ তৈরি হয় যেভাবে"),
        Txt("See how small parts of a word change what it says.", "শব্দের ছোট অংশ কীভাবে অর্থ বদলায় তা দেখুন।"),
        listOf(
            grammarLessonKinds(), grammarLessonThe(), grammarLessonCount(), grammarLessonPronouns(),
            grammarLessonAttached(), grammarLessonPrepositions(), grammarLessonPairs(), grammarLessonRoots(),
            grammarLessonPast(), grammarLessonPresent(), grammarLessonCommands(), grammarLessonEndings(),
        ),
    )
}

// ---------- Helpers ----------

/** A word from the Quran with its recording. */
private fun grammarEx(word: String, arabic: String, en: String, bn: String, vararg spans: Span) =
    Example(arabic, Txt(en, bn), spans.toList(), word)

/** A phrase or a practice form. It has no recording. */
private fun grammarPhrase(arabic: String, en: String, bn: String, vararg spans: Span) =
    Example(arabic, Txt(en, bn), spans.toList())

private fun grammarOption(en: String, bn: String, whyEn: String, whyBn: String) =
    Option(Txt(en, bn), Txt(whyEn, whyBn))

private fun grammarArabic(arabic: String, whyEn: String, whyBn: String) =
    Option(Txt(arabic, arabic), Txt(whyEn, whyBn))

// ---------- Lessons ----------

private fun grammarLessonKinds() = Lesson(
    "grammar-1",
    Txt("Three kinds of words", "তিন ধরনের শব্দ"),
    Txt("Tell a naming word, an action word and a linking word apart.", "নাম, কাজ ও সংযোগের শব্দ আলাদা করুন।"),
    listOf(
        Teach(
            Txt("Every word has a job", "প্রতিটি শব্দের কাজ আছে"),
            Txt("Arabic sorts its words into three kinds. Each kind has its own color here.", "আরবি শব্দ তিন ধরনের। এখানে প্রতিটি ধরনের আলাদা রঙ আছে।"),
            examples = listOf(
                grammarEx("105:1:7", "ٱلْفِيلِ", "the elephant: a name", "হাতি: একটি নাম", Span("ٱلْفِيلِ", Hue.NOUN)),
                grammarEx("96:1:5", "خَلَقَ", "He created: an action", "তিনি সৃষ্টি করেছেন: একটি কাজ", Span("خَلَقَ", Hue.VERB)),
                grammarEx("114:4:1", "مِن", "from: a link", "থেকে: একটি সংযোগ", Span("مِن", Hue.PARTICLE)),
            ),
        ),
        Teach(
            Txt("Words that name", "যে শব্দ নাম বোঝায়"),
            Txt("These words name a person, a thing or a quality. This kind is called a noun, or ism.", "এই শব্দ মানুষ, জিনিস বা গুণের নাম বোঝায়। একে বিশেষ্য বা ইসম বলে।"),
            examples = listOf(
                grammarEx("112:1:3", "ٱللَّهُ", "Allah", "আল্লাহ", Span("ٱللَّهُ", Hue.NOUN)),
                grammarEx("99:1:3", "ٱلْأَرْضُ", "the earth", "পৃথিবী", Span("ٱلْأَرْضُ", Hue.NOUN)),
                grammarEx("1:1:4", "ٱلرَّحِيمِ", "the Ever Merciful", "অতি দয়ালু", Span("ٱلرَّحِيمِ", Hue.NOUN)),
            ),
        ),
        Teach(
            Txt("Words for actions", "যে শব্দ কাজ বোঝায়"),
            Txt("These words say what someone does or did. This kind is called a verb, or fiʿl.", "কে কী করে বা করেছে, তা এই শব্দ বলে। একে ক্রিয়া বা ফিল বলে।"),
            examples = listOf(
                grammarEx("1:5:2", "نَعْبُدُ", "we worship", "আমরা ইবাদত করি", Span("نَعْبُدُ", Hue.VERB)),
                grammarEx("104:2:2", "جَمَعَ", "he gathered", "সে জমা করেছে", Span("جَمَعَ", Hue.VERB)),
            ),
        ),
        Choose(
            Txt("Which word is an action?", "কোন শব্দটি একটি কাজ?"),
            listOf(
                grammarArabic("ٱلْفِيلِ", "This names an animal, the elephant. It is a noun.", "এটি একটি প্রাণীর নাম, হাতি। এটি বিশেষ্য।"),
                grammarArabic("خَلَقَ", "Yes. “He created” is an action, so it is a verb.", "ঠিক। “তিনি সৃষ্টি করেছেন” একটি কাজ, তাই এটি ক্রিয়া।"),
                grammarArabic("فِي", "This means “in”. It links words and shows no action.", "এর অর্থ “মধ্যে”। এটি শব্দ জোড়ে, কাজ বোঝায় না।"),
            ),
            1,
        ),
        Teach(
            Txt("Words that link", "যে শব্দ জোড়ে"),
            Txt("“In” feels unfinished on its own. In what? A linking word needs another word. It is called a particle, or ḥarf.", "শুধু “মধ্যে” বললে কথা শেষ হয় না। কিসের মধ্যে? এই শব্দের সঙ্গে আরেকটি শব্দ লাগে। একে অব্যয় বা হরফ বলে।"),
            examples = listOf(
                grammarEx("97:1:3", "فِي", "in", "মধ্যে", Span("فِي", Hue.PARTICLE)),
                grammarEx("102:4:1", "ثُمَّ", "then", "তারপর", Span("ثُمَّ", Hue.PARTICLE)),
            ),
        ),
        Match(
            Txt("Match each word to its kind.", "শব্দের সঙ্গে তার ধরন মেলান।"),
            listOf(
                grammarEx("104:2:2", "جَمَعَ", "Verb: an action", "ক্রিয়া: একটি কাজ"),
                grammarEx("102:4:1", "ثُمَّ", "Particle: a link", "অব্যয়: একটি সংযোগ"),
                grammarEx("99:1:3", "ٱلْأَرْضُ", "Noun: a name", "বিশেষ্য: একটি নাম"),
            ),
        ),
        Tap(
            Txt("Tap the particle that means “from”.", "“থেকে” অর্থের অব্যয়টিতে চাপুন।"),
            "خَلَقَ ٱلْإِنسَٰنَ مِنْ عَلَقٍ",
            listOf(Span("مِنْ", Hue.PARTICLE)),
            Txt("مِنْ means from. It links “He created” to the last word.", "مِنْ অর্থ থেকে। এটি “তিনি সৃষ্টি করেছেন” কথাটিকে শেষ শব্দের সঙ্গে জোড়ে।"),
        ),
        Listen(
            listOf(
                grammarEx("97:1:3", "فِي", "in", "মধ্যে"),
                grammarEx("105:1:7", "ٱلْفِيلِ", "the elephant", "হাতি"),
                grammarEx("104:2:2", "جَمَعَ", "he gathered", "সে জমা করেছে"),
            ),
            2,
            Txt("You heard جَمَعَ, “he gathered”. It is a verb.", "আপনি শুনেছেন جَمَعَ, “সে জমা করেছে”। এটি ক্রিয়া।"),
        ),
        Teach(
            Txt("Words that replace a name", "নামের বদলে যে শব্দ"),
            Txt("“He” can stand in place of a name. This is a pronoun. Traditional grammar counts it as a noun, but this app gives it its own color.", "নামের বদলে “তিনি” বসতে পারে। একে সর্বনাম বলে। আরবি ব্যাকরণে এটি বিশেষ্যের মধ্যে পড়ে, তবে এই অ্যাপে এর আলাদা রঙ আছে।"),
            arabic = "هُوَ", spans = listOf(Span("هُوَ", Hue.PRONOUN)), word = "112:1:2",
        ),
        Choose(
            Txt("In traditional grammar, which kind does هُوَ belong to?", "আরবি ব্যাকরণে هُوَ কোন ধরনের মধ্যে পড়ে?"),
            listOf(
                grammarOption("Nouns", "বিশেষ্য", "Yes. It stands for a name, so it is grouped with the nouns.", "ঠিক। এটি নামের বদলে বসে, তাই বিশেষ্যের দলে।"),
                grammarOption("Verbs", "ক্রিয়া", "A verb tells an action. “He” tells who, not what was done.", "ক্রিয়া কাজ বোঝায়। “তিনি” কে তা বলে, কী করা হলো তা নয়।"),
                grammarOption("Particles", "অব্যয়", "A particle links words, like “in”. “He” points to someone.", "অব্যয় শব্দ জোড়ে, যেমন “মধ্যে”। “তিনি” কাউকে বোঝায়।"),
            ),
            0, "هُوَ", listOf(Span("هُوَ", Hue.PRONOUN)), "112:1:2",
        ),
        Build(
            Txt("Build: action, noun, particle, noun.", "সাজান: ক্রিয়া, বিশেষ্য, অব্যয়, বিশেষ্য।"),
            listOf("خَلَقَ", "ٱلْإِنسَٰنَ", "مِنْ", "عَلَقٍ"),
            Txt("He created, the human being, from, a clinging clot. All three kinds are here.", "তিনি সৃষ্টি করেছেন, মানুষ, থেকে, জমাট রক্ত। তিন ধরনের শব্দই এখানে আছে।"),
        ),
    ),
)

private fun grammarLessonThe() = Lesson(
    "grammar-2",
    Txt("“The” and “a”", "নির্দিষ্ট ও অনির্দিষ্ট"),
    Txt("Spot ٱلْ at the start and the double mark at the end.", "শুরুতে ٱلْ আর শেষে দুই যবর, দুই যের বা দুই পেশ চিনুন।"),
    listOf(
        Teach(
            Txt("ٱلْ means “the”", "ٱلْ নির্দিষ্ট করে"),
            Txt("ٱلْ joins the front of a noun. It points to a known thing. Its name is the definite article.", "ٱلْ বিশেষ্যের শুরুতে যুক্ত হয়। এতে নির্দিষ্ট জিনিস বোঝায়, যেমন বাংলায় “ঘরটি”।"),
            arabic = "ٱلْبَيْتِ", spans = listOf(Span("ٱلْ", Hue.FOCUS)), word = "106:3:4",
        ),
        Teach(
            Txt("Sometimes the ل is quiet", "কখনো ل শোনা যায় না"),
            Txt("ٱل is still written here, but you hear a double ن. The meaning “the” stays.", "এখানেও ٱل লেখা আছে, কিন্তু শোনা যায় দ্বিগুণ ن। অর্থ নির্দিষ্টই থাকে।"),
            arabic = "ٱلنَّاسِ", spans = listOf(Span("ٱل", Hue.FOCUS)), word = "114:1:4",
        ),
        Tap(
            Txt("Tap ٱل in both words.", "দুটি শব্দেই ٱل খুঁজে চাপুন।"),
            "ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ",
            listOf(Span("ٱل", Hue.FOCUS), Span("ٱلْ", Hue.FOCUS)),
            Txt("Both words start with it: the path, the straight.", "দুটি শব্দই এটি দিয়ে শুরু। দুটিই নির্দিষ্ট।"),
        ),
        Teach(
            Txt("A double mark often means “a”", "দুই পেশ, দুই যবর, দুই যের"),
            Txt("The last vowel is doubled and adds an n sound. It often works like “a” in English. Its name is tanwīn.", "শেষের স্বরচিহ্ন দুটি হয়, ন্ ধ্বনি যোগ হয়। এটি প্রায়ই অনির্দিষ্ট জিনিস বোঝায়। একে তানবীন বলে।"),
            examples = listOf(
                grammarEx("101:11:1", "نَارٌ", "a fire", "একটি আগুন", Span("رٌ", Hue.FOCUS)),
                grammarEx("96:10:1", "عَبْدًا", "a servant", "একজন বান্দা", Span("دًا", Hue.FOCUS)),
                grammarEx("113:5:3", "حَاسِدٍ", "an envier", "একজন হিংসুক", Span("دٍ", Hue.FOCUS)),
            ),
        ),
        Choose(
            Txt("Which one means “the House”?", "কোনটি নির্দিষ্ট “ঘর” বোঝায়?"),
            listOf(
                grammarArabic("بَيْتٌ", "This practice form ends in a double mark. It means “a house”.", "অনুশীলনের এই রূপের শেষে দুই পেশ। অর্থ “একটি ঘর”।"),
                grammarArabic("نَارٌ", "This means “a fire”. It has no ٱلْ.", "এর অর্থ “একটি আগুন”। এতে ٱلْ নেই।"),
                grammarArabic("ٱلْبَيْتِ", "Yes. ٱلْ at the front makes it “the House”.", "ঠিক। শুরুর ٱلْ একে নির্দিষ্ট করেছে।"),
            ),
            2,
        ),
        Teach(
            Txt("One or the other", "যেকোনো একটি"),
            Txt("A noun does not take ٱلْ and tanwīn together. If you see ٱلْ, expect a single vowel at the end.", "একই বিশেষ্যে ٱلْ আর তানবীন একসঙ্গে বসে না। ٱلْ থাকলে শেষে একটি স্বরচিহ্ন থাকে।"),
            examples = listOf(
                grammarEx("106:3:4", "ٱلْبَيْتِ", "the House", "নির্দিষ্ট ঘর", Span("ٱلْ", Hue.FOCUS)),
                grammarPhrase("بَيْتٍ", "a house (practice form)", "একটি ঘর (অনুশীলনের রূপ)", Span("تٍ", Hue.FOCUS)),
            ),
        ),
        Choose(
            Txt("Why does this word end in one fatḥah, not two?", "এই শব্দের শেষে দুই যবর নয়, এক যবর কেন?"),
            listOf(
                grammarOption("It starts with ٱلْ", "এর শুরুতে ٱلْ আছে", "Yes. ٱلْ and tanwīn do not come together.", "ঠিক। ٱلْ আর তানবীন একসঙ্গে বসে না।"),
                grammarOption("It is a verb", "এটি ক্রিয়া", "It names the human being, so it is a noun.", "এটি মানুষের নাম বোঝায়, তাই এটি বিশেষ্য।"),
                grammarOption("It is a particle", "এটি অব্যয়", "A particle links words. This word names someone.", "অব্যয় শব্দ জোড়ে। এই শব্দ একটি নাম।"),
            ),
            0, "ٱلْإِنسَٰنَ", listOf(Span("ٱلْ", Hue.FOCUS), Span("نَ", Hue.FATHA)), "96:2:2",
        ),
        Match(
            Txt("Match each word to its meaning.", "শব্দের সঙ্গে অর্থ মেলান।"),
            listOf(
                grammarEx("97:5:5", "ٱلْفَجْرِ", "the dawn", "নির্দিষ্ট ভোর"),
                grammarEx("101:11:1", "نَارٌ", "a fire", "একটি আগুন"),
                grammarEx("106:3:4", "ٱلْبَيْتِ", "the House", "নির্দিষ্ট ঘর"),
                grammarEx("96:10:1", "عَبْدًا", "a servant", "একজন বান্দা"),
            ),
        ),
        Listen(
            listOf(
                grammarEx("97:5:5", "ٱلْفَجْرِ", "the dawn", "নির্দিষ্ট ভোর"),
                grammarEx("101:11:1", "نَارٌ", "a fire", "একটি আগুন"),
                grammarEx("106:3:4", "ٱلْبَيْتِ", "the House", "নির্দিষ্ট ঘর"),
            ),
            1,
            Txt("You heard نَارٌ. It has tanwīn and no ٱلْ, so it means “a fire”.", "আপনি শুনেছেন نَارٌ। এতে তানবীন আছে, ٱلْ নেই, তাই অর্থ “একটি আগুন”।"),
        ),
        Tap(
            Txt("Tap the ending with tanwīn.", "তানবীন আছে এমন শেষ অংশে চাপুন।"),
            "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
            listOf(Span("رًا", Hue.FOCUS)),
            Txt("يُسْرًا ends in tanwīn. ٱلْعُسْرِ has ٱلْ, so it has a single vowel.", "يُسْرًا শব্দের শেষে তানবীন। ٱلْعُسْرِ শব্দে ٱلْ আছে, তাই এক স্বরচিহ্ন।"),
        ),
        Build(
            Txt("Build: so indeed, with, the hardship, ease.", "সাজান: তাই নিশ্চয়ই, সঙ্গে, কষ্ট, স্বস্তি।"),
            listOf("فَإِنَّ", "مَعَ", "ٱلْعُسْرِ", "يُسْرًا"),
            Txt("The word with ٱلْ comes first. The word with tanwīn ends the verse.", "আগে ٱلْ যুক্ত শব্দ। তানবীনের শব্দ দিয়ে আয়াত শেষ।"),
        ),
    ),
)

private fun grammarLessonCount() = Lesson(
    "grammar-3",
    Txt("Feminine, one, two, many", "স্ত্রীবাচক, এক, দুই, অনেক"),
    Txt("Use the end of a noun to see its gender and number.", "বিশেষ্যের শেষ দেখে লিঙ্গ ও সংখ্যা বুঝুন।"),
    listOf(
        Teach(
            Txt("The round ة", "গোল ة"),
            Txt("Arabic nouns are masculine or feminine. A round ة at the end usually marks a feminine noun. It is called tāʾ marbūṭah.", "আরবি বিশেষ্য পুরুষবাচক বা স্ত্রীবাচক হয়। শেষে গোল ة সাধারণত স্ত্রীবাচক বোঝায়। একে তা মারবূতা বলে।"),
            arabic = "لَيْلَةُ", spans = listOf(Span("ةُ", Hue.FOCUS)), word = "97:2:4",
        ),
        Teach(
            Txt("A clue, not a full rule", "এটি সূত্র, পুরো নিয়ম নয়"),
            Txt("Most nouns without ة are masculine, like “month”. A few are feminine without it, like “the earth”.", "ة না থাকলে বেশির ভাগ শব্দ পুরুষবাচক, যেমন “মাস”। কিছু শব্দ ة ছাড়াও স্ত্রীবাচক, যেমন “পৃথিবী”।"),
            examples = listOf(
                grammarEx("97:3:6", "شَهْرٍ", "month: masculine", "মাস: পুরুষবাচক", Span("شَهْرٍ", Hue.NOUN)),
                grammarEx("99:1:3", "ٱلْأَرْضُ", "the earth: feminine", "পৃথিবী: স্ত্রীবাচক", Span("ٱلْأَرْضُ", Hue.NOUN)),
            ),
        ),
        Choose(
            Txt("Which word shows a feminine ending?", "কোন শব্দের শেষে স্ত্রীবাচক চিহ্ন আছে?"),
            listOf(
                grammarArabic("شَهْرٍ", "This ends in ر. “Month” is masculine.", "এর শেষে ر। “মাস” পুরুষবাচক।"),
                grammarArabic("ٱلْجَنَّةَ", "Yes. “The garden” ends in the round ة.", "ঠিক। “বাগান” শব্দের শেষে গোল ة আছে।"),
                grammarArabic("ٱلْبَيْتِ", "This ends in an open ت. That letter is part of the word itself.", "এর শেষে লম্বা ت। হরফটি মূল শব্দের অংশ।"),
            ),
            1,
        ),
        Tap(
            Txt("Tap the feminine ending.", "স্ত্রীবাচক চিহ্নে চাপুন।"),
            "فِي لَيْلَةِ ٱلْقَدْرِ",
            listOf(Span("ةِ", Hue.FOCUS)),
            Txt("لَيْلَةِ, “night”, ends in the round ة.", "لَيْلَةِ অর্থ “রাত”। এর শেষে গোল ة আছে।"),
        ),
        Teach(
            Txt("Exactly two", "ঠিক দুটি"),
            Txt("Arabic has a special ending for two: انِ or يْنِ. The round ة opens into ت before it. This form is called the dual.", "আরবিতে ঠিক দুটি বোঝাতে আলাদা শেষ অংশ আছে: انِ বা يْنِ। এর আগে গোল ة খুলে ت হয়। একে দ্বিবচন বলে।"),
            examples = listOf(
                grammarEx("55:46:5", "جَنَّتَانِ", "two gardens", "দুটি বাগান", Span("انِ", Hue.FOCUS)),
                grammarEx("55:17:2", "ٱلْمَشْرِقَيْنِ", "the two easts", "দুই পূর্ব", Span("يْنِ", Hue.FOCUS)),
            ),
        ),
        Teach(
            Txt("Many: ونَ or ينَ", "অনেক: ونَ বা ينَ"),
            Txt("One common plural adds ونَ or ينَ at the end. The word before the ending stays whole.", "বহুবচনের একটি পরিচিত রূপে শেষে ونَ বা ينَ যোগ হয়। আগের শব্দটি প্রায় একই থাকে।"),
            examples = listOf(
                grammarEx("109:3:3", "عَٰبِدُونَ", "worshippers", "ইবাদতকারীরা", Span("ونَ", Hue.FOCUS)),
                grammarEx("1:2:4", "ٱلْعَٰلَمِينَ", "the worlds", "জগৎসমূহ", Span("ينَ", Hue.FOCUS)),
            ),
        ),
        Teach(
            Txt("Many: ات", "অনেক: ات"),
            Txt("Feminine nouns often form the plural with a long ā and an open ت. Here the long ā is the small upright alif.", "স্ত্রীবাচক শব্দের বহুবচনে প্রায়ই লম্বা আ ও লম্বা ت আসে। এখানে লম্বা আ হলো ছোট খাড়া আলিফ।"),
            arabic = "ٱلصَّٰلِحَٰتِ", spans = listOf(Span("حَٰتِ", Hue.FOCUS)), word = "103:3:5",
        ),
        Teach(
            Txt("Many: change inside", "অনেক: ভেতরে বদল"),
            Txt("Some plurals change their middle, like “foot, feet”. Compare the letters ص د ر in both words. This is a broken plural.", "কিছু বহুবচনে শব্দের ভেতরটা বদলে যায়। দুই শব্দেই ص د ر হরফ মিলিয়ে দেখুন। একে ভাঙা বহুবচন বলে।"),
            examples = listOf(
                grammarEx("94:1:4", "صَدْرَكَ", "your chest: one", "আপনার বুক: একটি", Span("صَدْرَ", Hue.ROOT)),
                grammarEx("114:5:4", "صُدُورِ", "chests: many", "বুক: অনেক", Span("صُدُورِ", Hue.ROOT)),
            ),
        ),
        Match(
            Txt("Match each word to its number.", "শব্দের সঙ্গে সংখ্যা মেলান।"),
            listOf(
                grammarEx("114:5:4", "صُدُورِ", "Many: the inside changes", "অনেক: ভেতরে বদল"),
                grammarEx("55:46:5", "جَنَّتَانِ", "Exactly two", "ঠিক দুটি"),
                grammarEx("1:2:4", "ٱلْعَٰلَمِينَ", "Many: ending ينَ", "অনেক: শেষে ينَ"),
                grammarEx("97:2:4", "لَيْلَةُ", "One, feminine", "একটি, স্ত্রীবাচক"),
            ),
        ),
        Choose(
            Txt("How many worshippers does this word mean?", "এই শব্দে কতজন ইবাদতকারী বোঝায়?"),
            listOf(
                grammarOption("One", "একজন", "One worshipper would have no ونَ at the end.", "একজন হলে শেষে ونَ থাকত না।"),
                grammarOption("Two", "দুজন", "Two would end in انِ or يْنِ.", "দুজন হলে শেষে انِ বা يْنِ থাকত।"),
                grammarOption("More than two", "দুজনের বেশি", "Yes. ونَ marks this plural.", "ঠিক। ونَ এই বহুবচনের চিহ্ন।"),
            ),
            2, "عَٰبِدُونَ", listOf(Span("ونَ", Hue.FOCUS)), "109:3:3",
        ),
        Listen(
            listOf(
                grammarEx("55:46:5", "جَنَّتَانِ", "two gardens", "দুটি বাগান"),
                grammarEx("109:3:3", "عَٰبِدُونَ", "worshippers", "ইবাদতকারীরা"),
                grammarEx("97:2:4", "لَيْلَةُ", "a night", "একটি রাত"),
            ),
            0,
            Txt("You heard جَنَّتَانِ. The ending انِ means two.", "আপনি শুনেছেন جَنَّتَانِ। শেষের انِ অর্থ দুটি।"),
        ),
        Build(
            Txt("Build: and what, made you know, what, the night of, Decree.", "সাজান: আর কী, আপনাকে জানাল, কী, রাত, কদর।"),
            listOf("وَمَآ", "أَدْرَىٰكَ", "مَا", "لَيْلَةُ", "ٱلْقَدْرِ"),
            Txt("The feminine word لَيْلَةُ comes just before the last word.", "স্ত্রীবাচক শব্দ لَيْلَةُ শেষ শব্দের ঠিক আগে।"),
        ),
    ),
)

private fun grammarLessonPronouns() = Lesson(
    "grammar-4",
    Txt("I, you, he, we", "আমি, তুমি, সে, আমরা"),
    Txt("Know the pronouns that stand alone.", "যে সর্বনাম আলাদা শব্দ হয়ে বসে, সেগুলো চিনুন।"),
    listOf(
        Teach(
            Txt("He", "তিনি বা সে"),
            Txt("هُوَ stands for a masculine name. Here it refers to Allah.", "هُوَ পুরুষবাচক নামের বদলে বসে। এখানে আল্লাহকে বোঝায়।"),
            arabic = "هُوَ", spans = listOf(Span("هُوَ", Hue.PRONOUN)), word = "112:1:2",
        ),
        Teach(
            Txt("She, or it", "সে (স্ত্রীবাচক) বা এটি"),
            Txt("هِيَ stands for a feminine name. In this verse it refers to the night, because لَيْلَة is feminine.", "هِيَ স্ত্রীবাচক নামের বদলে বসে। এই আয়াতে এটি রাতকে বোঝায়, কারণ لَيْلَة স্ত্রীবাচক।"),
            arabic = "هِيَ", spans = listOf(Span("هِيَ", Hue.PRONOUN)), word = "97:5:2",
        ),
        Teach(
            Txt("I and we", "আমি ও আমরা"),
            Txt("These are the speaker’s words. One is for one person. The other is “we”.", "যিনি কথা বলছেন, এগুলো তাঁর শব্দ। একটি “আমি”, অন্যটি “আমরা”।"),
            examples = listOf(
                grammarEx("109:4:2", "أَنَا۠", "I", "আমি", Span("أَنَا۠", Hue.PRONOUN)),
                grammarEx("12:3:1", "نَحْنُ", "we", "আমরা", Span("نَحْنُ", Hue.PRONOUN)),
            ),
        ),
        Choose(
            Txt("Which word means “we”?", "কোন শব্দের অর্থ “আমরা”?"),
            listOf(
                grammarArabic("نَحْنُ", "Yes. نَحْنُ means we.", "ঠিক। نَحْنُ অর্থ আমরা।"),
                grammarArabic("هُوَ", "هُوَ means he. It points to someone else.", "هُوَ অর্থ তিনি বা সে। এটি অন্য কাউকে বোঝায়।"),
                grammarArabic("هِيَ", "هِيَ means she or it.", "هِيَ স্ত্রীবাচক কাউকে বা কিছুকে বোঝায়।"),
            ),
            0,
        ),
        Teach(
            Txt("You, and they", "তুমি, তোমরা ও তারা"),
            Txt("أَنتَ speaks to one male. أَنتُمْ speaks to a group. هُمْ means they. The ending مْ appears in both group words.", "أَنتَ একজন পুরুষকে বলা হয়। أَنتُمْ অনেককে বলা হয়। هُمْ অর্থ তারা। দুটি বহুবচনেই শেষে مْ আছে।"),
            examples = listOf(
                grammarEx("12:101:13", "أَنتَ", "You (one)", "আপনি (একজন)", Span("أَنتَ", Hue.PRONOUN)),
                grammarEx("109:3:2", "أَنتُمْ", "you (a group)", "তোমরা", Span("أَنتُمْ", Hue.PRONOUN)),
                grammarEx("107:5:2", "هُمْ", "they", "তারা", Span("هُمْ", Hue.PRONOUN)),
            ),
        ),
        Match(
            Txt("Match each pronoun to its meaning.", "সর্বনামের সঙ্গে অর্থ মেলান।"),
            listOf(
                grammarEx("109:3:2", "أَنتُمْ", "you (a group)", "তোমরা"),
                grammarEx("112:1:2", "هُوَ", "He", "তিনি"),
                grammarEx("12:3:1", "نَحْنُ", "we", "আমরা"),
                grammarEx("107:5:2", "هُمْ", "they", "তারা"),
            ),
        ),
        Listen(
            listOf(
                grammarEx("107:5:2", "هُمْ", "they", "তারা"),
                grammarEx("109:3:2", "أَنتُمْ", "you (a group)", "তোমরা"),
                grammarEx("12:3:1", "نَحْنُ", "we", "আমরা"),
            ),
            1,
            Txt("You heard أَنتُمْ. It speaks to a group.", "আপনি শুনেছেন أَنتُمْ। এটি অনেককে বলা হয়।"),
        ),
        Teach(
            Txt("No word for “is”", "“হয়” শব্দটি লাগে না"),
            Txt("Two words can make a full sentence. This says “It is peace”, with no word for “is”.", "দুটি শব্দেই পুরো বাক্য হতে পারে। এর অর্থ “এটি শান্তি”। বাংলার মতো এখানেও “হয়” বলা হয় না।"),
            arabic = "سَلَٰمٌ هِيَ", spans = listOf(Span("سَلَٰمٌ", Hue.NOUN), Span("هِيَ", Hue.PRONOUN)),
        ),
        Choose(
            Txt("Where is the “is” in “It is peace”?", "“It is peace” কথার “is” এখানে কোথায়?"),
            listOf(
                grammarOption("In سَلَٰمٌ", "سَلَٰمٌ শব্দে", "سَلَٰمٌ only means “peace”.", "سَلَٰمٌ অর্থ শুধু “শান্তি”।"),
                grammarOption("In هِيَ", "هِيَ শব্দে", "هِيَ only means “it”.", "هِيَ অর্থ শুধু “এটি”।"),
                grammarOption("It is not written", "এটি লেখা নেই", "Yes. Arabic leaves it out and you understand it.", "ঠিক। আরবিতে এটি লেখা হয় না, এমনিতেই বোঝা যায়।"),
            ),
            2, "سَلَٰمٌ هِيَ",
        ),
        Tap(
            Txt("Tap the pronoun.", "সর্বনামটিতে চাপুন।"),
            "وَلَآ أَنتُمْ عَٰبِدُونَ مَآ أَعْبُدُ",
            listOf(Span("أَنتُمْ", Hue.PRONOUN)),
            Txt("أَنتُمْ means you, speaking to a group.", "أَنتُمْ অর্থ তোমরা।"),
        ),
        Build(
            Txt("Build: say, He, Allah, One.", "সাজান: বলুন, তিনি, আল্লাহ, এক।"),
            listOf("قُلْ", "هُوَ", "ٱللَّهُ", "أَحَدٌ"),
            Txt("The pronoun comes right after “say”. No word for “is” is needed.", "“বলুন” এর ঠিক পরে সর্বনাম। “হয়” বোঝাতে আলাদা শব্দ নেই।"),
        ),
    ),
)

private fun grammarLessonAttached() = Lesson(
    "grammar-5",
    Txt("Pronouns that attach", "যুক্ত সর্বনাম"),
    Txt("Read small endings such as “your”, “his” and “us”.", "“আপনার”, “তার”, “আমাদের” অর্থের ছোট শেষ অংশ চিনুন।"),
    listOf(
        Teach(
            Txt("كَ means “your”", "كَ অর্থ “আপনার”"),
            Txt("Cover the last letter and you have “Lord”. Add كَ and it becomes “your Lord”. This is an attached pronoun.", "শেষ হরফটি ঢাকলে থাকে “প্রতিপালক”। كَ যোগ করলে হয় “আপনার প্রতিপালক”। একে যুক্ত সর্বনাম বলে।"),
            arabic = "رَبُّكَ", spans = listOf(Span("كَ", Hue.PRONOUN)), word = "93:3:3",
        ),
        Teach(
            Txt("His and her", "তার: পুরুষ ও স্ত্রী"),
            Txt("هُ means his. هَا means her. Both can also mean “its”.", "هُ পুরুষবাচক “তার”। هَا স্ত্রীবাচক “তার”। জিনিসের বেলায় দুটিই “এর” হতে পারে।"),
            examples = listOf(
                grammarEx("111:2:4", "مَالُهُۥ", "his wealth", "তার (পুরুষ) সম্পদ", Span("هُۥ", Hue.PRONOUN)),
                grammarEx("111:5:2", "جِيدِهَا", "her neck", "তার (স্ত্রী) গলা", Span("هَا", Hue.PRONOUN)),
            ),
        ),
        Teach(
            Txt("Groups", "অনেকের বেলায়"),
            Txt("كُمْ means your, for a group. هِمْ means their. It is هُمْ after some sounds and هِمْ after others.", "كُمْ অর্থ তোমাদের। هِمْ অর্থ তাদের। আগের ধ্বনি অনুযায়ী এটি هُمْ বা هِمْ হয়।"),
            examples = listOf(
                grammarEx("109:6:2", "دِينُكُمْ", "your religion", "তোমাদের দ্বীন", Span("كُمْ", Hue.PRONOUN)),
                grammarEx("107:5:4", "صَلَاتِهِمْ", "their prayer", "তাদের নামাজ", Span("هِمْ", Hue.PRONOUN)),
            ),
        ),
        Choose(
            Txt("What does this word mean?", "এই শব্দের অর্থ কী?"),
            listOf(
                grammarOption("his chest", "তার বুক", "“His” would end in هُ, not كَ.", "“তার” হলে শেষে هُ থাকত, كَ নয়।"),
                grammarOption("your chest", "আপনার বুক", "Yes. كَ means your.", "ঠিক। كَ অর্থ আপনার।"),
                grammarOption("their chest", "তাদের বুক", "“Their” would end in هُمْ.", "“তাদের” হলে শেষে هُمْ থাকত।"),
            ),
            1, "صَدْرَكَ", listOf(Span("كَ", Hue.PRONOUN)), "94:1:4",
        ),
        Match(
            Txt("Match each word to its meaning.", "শব্দের সঙ্গে অর্থ মেলান।"),
            listOf(
                grammarEx("111:5:2", "جِيدِهَا", "her neck", "তার (স্ত্রী) গলা"),
                grammarEx("93:3:3", "رَبُّكَ", "your Lord", "আপনার প্রতিপালক"),
                grammarEx("107:5:4", "صَلَاتِهِمْ", "their prayer", "তাদের নামাজ"),
                grammarEx("111:2:4", "مَالُهُۥ", "his wealth", "তার (পুরুষ) সম্পদ"),
            ),
        ),
        Tap(
            Txt("Tap كَ in both places.", "দুই জায়গায় كَ খুঁজে চাপুন।"),
            "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ",
            listOf(Span("كَ", Hue.PRONOUN, 0), Span("كَ", Hue.PRONOUN, 1)),
            Txt("لَكَ means “for you”. صَدْرَكَ means “your chest”.", "لَكَ অর্থ “আপনার জন্য”। صَدْرَكَ অর্থ “আপনার বুক”।"),
        ),
        Teach(
            Txt("On a verb, it receives the action", "ক্রিয়ার সঙ্গে বসলে"),
            Txt("After a verb, the ending tells who receives the action. نَا here means “us”. كَ here means “you”.", "ক্রিয়ার পরে বসলে বোঝায় কাজটি কার ওপর হলো। এখানে نَا অর্থ “আমাদের”। كَ অর্থ “আপনাকে”।"),
            examples = listOf(
                grammarEx("1:6:1", "ٱهْدِنَا", "guide us", "আমাদের পথ দেখান", Span("ٱهْدِ", Hue.VERB), Span("نَا", Hue.PRONOUN)),
                grammarEx("108:1:2", "أَعْطَيْنَٰكَ", "We have given you", "আমরা আপনাকে দিয়েছি", Span("أَعْطَيْ", Hue.VERB), Span("كَ", Hue.PRONOUN)),
            ),
        ),
        Choose(
            Txt("Who is to be guided in this word?", "এই শব্দে কাকে পথ দেখানোর কথা আছে?"),
            listOf(
                grammarOption("you", "আপনাকে", "“You” would be كَ at the end.", "“আপনাকে” হলে শেষে كَ থাকত।"),
                grammarOption("them", "তাদের", "“Them” would be هُمْ or هِمْ.", "“তাদের” হলে هُمْ বা هِمْ থাকত।"),
                grammarOption("us", "আমাদের", "Yes. The ending نَا means us.", "ঠিক। শেষের نَا অর্থ আমাদের।"),
            ),
            2, "ٱهْدِنَا", listOf(Span("نَا", Hue.PRONOUN)), "1:6:1",
        ),
        Listen(
            listOf(
                grammarEx("109:6:2", "دِينُكُمْ", "your religion", "তোমাদের দ্বীন"),
                grammarEx("107:5:4", "صَلَاتِهِمْ", "their prayer", "তাদের নামাজ"),
                grammarEx("93:3:3", "رَبُّكَ", "your Lord", "আপনার প্রতিপালক"),
            ),
            0,
            Txt("You heard دِينُكُمْ. The ending كُمْ speaks to a group.", "আপনি শুনেছেন دِينُكُمْ। শেষের كُمْ অর্থ তোমাদের।"),
        ),
        Build(
            Txt("Build: for you, your religion, and for me, my religion.", "সাজান: তোমাদের জন্য, তোমাদের দ্বীন, আর আমার জন্য, আমার দ্বীন।"),
            listOf("لَكُمْ", "دِينُكُمْ", "وَلِيَ", "دِينِ"),
            Txt("The two words with كُمْ come first. “And for me” starts the second half.", "আগে كُمْ যুক্ত শব্দ দুটি। “আর আমার জন্য” দিয়ে দ্বিতীয় অংশ শুরু।"),
        ),
    ),
)

private fun grammarLessonPrepositions() = Lesson(
    "grammar-6",
    Txt("Small words that pull a kasrah", "যে অব্যয়ের পরে যের আসে"),
    Txt("See what “in”, “from” and “to” do to the next noun.", "“মধ্যে”, “থেকে”, “দিকে” পরের বিশেষ্যে কী করে দেখুন।"),
    listOf(
        Teach(
            Txt("Look at the next ending", "পরের শব্দের শেষ দেখুন"),
            Txt("مِن means from. The noun after it ends in kasrah. The small word causes that ending.", "مِن অর্থ থেকে। এর পরের বিশেষ্যের শেষে যের। এই ছোট শব্দের কারণেই যের এসেছে।"),
            arabic = "مِن شَرِّ", spans = listOf(Span("مِن", Hue.PARTICLE), Span("رِّ", Hue.KASRA)),
        ),
        Teach(
            Txt("The common ones", "পরিচিত কয়েকটি"),
            Txt("These words come before a noun. In English they are called prepositions. In Arabic they are ḥurūf al-jarr.", "এগুলো বিশেষ্যের আগে বসে। এদের হরফে জার বলে।"),
            examples = listOf(
                grammarEx("97:1:3", "فِي", "in", "মধ্যে", Span("فِي", Hue.PARTICLE)),
                grammarEx("114:4:1", "مِن", "from", "থেকে", Span("مِن", Hue.PARTICLE)),
                grammarEx("96:8:2", "إِلَىٰ", "to", "দিকে", Span("إِلَىٰ", Hue.PARTICLE)),
                grammarEx("104:7:3", "عَلَى", "over, on", "ওপর", Span("عَلَى", Hue.PARTICLE)),
            ),
        ),
        Match(
            Txt("Match each small word to its meaning.", "ছোট শব্দের সঙ্গে অর্থ মেলান।"),
            listOf(
                grammarEx("104:7:3", "عَلَى", "over, on", "ওপর"),
                grammarEx("114:4:1", "مِن", "from", "থেকে"),
                grammarEx("96:8:2", "إِلَىٰ", "to", "দিকে"),
                grammarEx("97:1:3", "فِي", "in", "মধ্যে"),
            ),
        ),
        Teach(
            Txt("Same word, new ending", "একই শব্দ, নতুন শেষ"),
            Txt("“Night” ends in ḍammah in one verse. After فِي it ends in kasrah. The meaning “night” does not change.", "এক আয়াতে “রাত” শব্দের শেষে পেশ। فِي এর পরে শেষে যের। “রাত” অর্থ বদলায় না।"),
            examples = listOf(
                grammarEx("97:2:4", "لَيْلَةُ", "night", "রাত", Span("ةُ", Hue.DAMMA)),
                grammarEx("97:1:4", "لَيْلَةِ", "night, after فِي", "রাত, فِي এর পরে", Span("ةِ", Hue.KASRA)),
            ),
        ),
        Choose(
            Txt("Which form comes after فِي?", "فِي এর পরে কোন রূপটি বসে?"),
            listOf(
                grammarArabic("لَيْلَةُ", "This ends in ḍammah. After فِي the noun needs kasrah.", "এর শেষে পেশ। فِي এর পরে যের লাগে।"),
                grammarArabic("لَيْلَةَ", "This practice form ends in fatḥah. After فِي this noun needs kasrah.", "অনুশীলনের এই রূপের শেষে যবর। فِي এর পরে এখানে যের লাগে।"),
                grammarArabic("لَيْلَةِ", "Yes. فِي gives the noun a kasrah.", "ঠিক। فِي এর কারণে শেষে যের আসে।"),
            ),
            2,
        ),
        Teach(
            Txt("Two that attach", "যে দুটি যুক্ত হয়ে বসে"),
            Txt("بِ means with or by. لِ means for or to. They are one letter long, so they join the noun.", "بِ অর্থ দিয়ে বা সঙ্গে। لِ অর্থ জন্য বা উদ্দেশে। এক হরফের বলে এরা বিশেষ্যের সঙ্গে জুড়ে যায়।"),
            examples = listOf(
                grammarEx("96:4:3", "بِٱلْقَلَمِ", "by the pen", "কলম দিয়ে", Span("بِ", Hue.PARTICLE), Span("مِ", Hue.KASRA)),
                grammarEx("108:2:2", "لِرَبِّكَ", "to your Lord", "আপনার প্রতিপালকের উদ্দেশে", Span("لِ", Hue.PARTICLE), Span("بِّ", Hue.KASRA)),
            ),
        ),
        Choose(
            Txt("Why does this word end in kasrah?", "এই শব্দের শেষে যের কেন?"),
            listOf(
                grammarOption("It has ٱلْ", "এতে ٱلْ আছে", "ٱلْ means “the”. It does not choose the ending.", "ٱلْ শব্দকে নির্দিষ্ট করে। শেষের স্বর ঠিক করে না।"),
                grammarOption("بِ comes before it", "আগে بِ আছে", "Yes. بِ is a preposition, so the noun takes kasrah.", "ঠিক। بِ হরফে জার, তাই বিশেষ্যে যের আসে।"),
                grammarOption("It is plural", "এটি বহুবচন", "“The pen” is one pen.", "এখানে কলম একটি।"),
            ),
            1, "بِٱلْقَلَمِ", listOf(Span("بِ", Hue.PARTICLE), Span("مِ", Hue.KASRA)), "96:4:3",
        ),
        Teach(
            Txt("When you cannot see it", "কখনো যের দেখা যায় না"),
            Txt("Some words end in a long vowel and cannot show the kasrah. The rule still applies. A noun in this state is called majrūr.", "কিছু শব্দের শেষে লম্বা স্বর থাকে, তাই যের দেখা যায় না। নিয়মটি তবু চলে। এই অবস্থার বিশেষ্যকে মাজরূর বলে।"),
            arabic = "عَلَى ٱلْهُدَىٰٓ", spans = listOf(Span("عَلَى", Hue.PARTICLE), Span("ٱلْهُدَىٰٓ", Hue.NOUN)),
        ),
        Tap(
            Txt("Tap the preposition.", "হরফে জারটিতে চাপুন।"),
            "عَلَىٰ طَعَامِ ٱلْمِسْكِينِ",
            listOf(Span("عَلَىٰ", Hue.PARTICLE)),
            Txt("عَلَىٰ is the preposition. The next noun, طَعَامِ, ends in kasrah.", "عَلَىٰ হরফে জার। পরের বিশেষ্য طَعَامِ শব্দের শেষে যের।"),
        ),
        Listen(
            listOf(
                grammarEx("97:2:4", "لَيْلَةُ", "night, with ḍammah", "রাত, শেষে পেশ"),
                grammarEx("97:1:4", "لَيْلَةِ", "night, with kasrah", "রাত, শেষে যের"),
                grammarEx("96:4:3", "بِٱلْقَلَمِ", "by the pen", "কলম দিয়ে"),
            ),
            1,
            Txt("You heard لَيْلَةِ. Its last sound is a short i.", "আপনি শুনেছেন لَيْلَةِ। এর শেষ ধ্বনি ছোট ই।"),
        ),
        Build(
            Txt("Build: the one who, whispers, in, the chests of, the people.", "সাজান: যে, কুমন্ত্রণা দেয়, মধ্যে, বুকের, মানুষের।"),
            listOf("ٱلَّذِي", "يُوَسْوِسُ", "فِي", "صُدُورِ", "ٱلنَّاسِ"),
            Txt("فِي stands just before صُدُورِ and gives it a kasrah.", "فِي বসেছে صُدُورِ শব্দের ঠিক আগে, তাই শেষে যের।"),
        ),
    ),
)

private fun grammarLessonPairs() = Lesson(
    "grammar-7",
    Txt("Two nouns side by side", "পাশাপাশি দুটি বিশেষ্য"),
    Txt("Tell “X of Y” from “a noun and its description”.", "“কার বা কিসের” আর “কেমন” আলাদা করুন।"),
    listOf(
        Teach(
            Txt("“Of” without a word", "“এর” বোঝাতে শব্দ লাগে না"),
            Txt("Put two nouns together and you get “X of Y”: Day of the Judgment. This is called iḍāfah.", "দুটি বিশেষ্য পাশাপাশি বসে “বিচারের দিন” অর্থ দেয়। একে ইযাফা বলে।"),
            arabic = "يَوْمِ ٱلدِّينِ", spans = listOf(Span("يَوْمِ", Hue.NOUN), Span("ٱلدِّينِ", Hue.FOCUS)),
        ),
        Teach(
            Txt("The second noun takes kasrah", "দ্বিতীয় শব্দে যের"),
            Txt("Look at the last letter of the second noun. In “X of Y”, the Y ends in kasrah.", "দ্বিতীয় বিশেষ্যের শেষ হরফ দেখুন। এই জোড়ায় দ্বিতীয় শব্দের শেষে যের থাকে।"),
            arabic = "مَلِكِ ٱلنَّاسِ", spans = listOf(Span("مَلِكِ", Hue.NOUN), Span("سِ", Hue.KASRA)),
        ),
        Teach(
            Txt("The first noun stays light", "প্রথম শব্দ হালকা থাকে"),
            Txt("The first noun has no ٱلْ and no tanwīn. Its own last vowel can change with its job.", "প্রথম বিশেষ্যে ٱلْ বা তানবীন থাকে না। বাক্যে কাজ অনুযায়ী তার শেষ স্বর বদলাতে পারে।"),
            arabic = "لَيْلَةُ ٱلْقَدْرِ", spans = listOf(Span("لَيْلَةُ", Hue.NOUN), Span("رِ", Hue.KASRA)),
        ),
        Choose(
            Txt("What does this pair mean?", "এই জোড়ার অর্থ কী?"),
            listOf(
                grammarOption("the help of Allah", "আল্লাহর সাহায্য", "Yes. Two nouns side by side, and the second ends in kasrah.", "ঠিক। দুটি বিশেষ্য পাশাপাশি, দ্বিতীয়টির শেষে যের।"),
                grammarOption("help and Allah", "সাহায্য ও আল্লাহ", "“And” would need وَ between them.", "“ও” বোঝাতে মাঝে وَ লাগত।"),
                grammarOption("Allah helped", "আল্লাহ সাহায্য করেছেন", "That needs a verb. نَصْرُ here is a noun, “help”.", "এর জন্য ক্রিয়া লাগে। এখানে نَصْرُ বিশেষ্য, অর্থ “সাহায্য”।"),
            ),
            0, "نَصْرُ ٱللَّهِ", listOf(Span("نَصْرُ", Hue.NOUN), Span("هِ", Hue.KASRA)),
        ),
        Build(
            Txt("Build: Master of, the Day of, the Judgment.", "সাজান: মালিক, দিনের, বিচার।"),
            listOf("مَٰلِكِ", "يَوْمِ", "ٱلدِّينِ"),
            Txt("This is a chain of two “of” links. Only the last word has ٱلْ.", "এখানে পরপর দুটি “এর” সম্পর্ক। শুধু শেষ শব্দে ٱلْ আছে।"),
        ),
        Teach(
            Txt("A describing word comes after", "বর্ণনা পরে আসে"),
            Txt("Arabic says “the path, the straight”. The describing word is an adjective, or ṣifah.", "আরবিতে আগে “পথ”, পরে “সরল”। বর্ণনার শব্দকে বিশেষণ বা সিফাত বলে।"),
            arabic = "ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", spans = listOf(Span("ٱلصِّرَٰطَ", Hue.NOUN), Span("ٱلْمُسْتَقِيمَ", Hue.FOCUS)),
        ),
        Teach(
            Txt("It copies its noun", "এটি বিশেষ্যকে অনুসরণ করে"),
            Txt("If the noun has ٱلْ, the adjective has ٱلْ. If the noun has ة and tanwīn, the adjective takes them too.", "বিশেষ্যে ٱلْ থাকলে বিশেষণেও ٱلْ থাকে। এখানে ة ও তানবীনও দুটিতে একই।"),
            examples = listOf(
                grammarPhrase("ٱلْبَلَدِ ٱلْأَمِينِ", "the secure city", "নিরাপদ শহর", Span("ٱلْ", Hue.FOCUS, 0), Span("ٱلْ", Hue.FOCUS, 1)),
                grammarPhrase("نَاصِيَةٍ كَٰذِبَةٍ", "a lying forelock", "মিথ্যাবাদী কপালের চুল", Span("ةٍ", Hue.FOCUS, 0), Span("ةٍ", Hue.FOCUS, 1)),
            ),
        ),
        Tap(
            Txt("Tap the word that describes the city.", "যে শব্দ শহরের বর্ণনা দেয়, সেটিতে চাপুন।"),
            "وَهَٰذَا ٱلْبَلَدِ ٱلْأَمِينِ",
            listOf(Span("ٱلْأَمِينِ", Hue.NOUN)),
            Txt("ٱلْأَمِينِ means secure. It follows “the city” and also has ٱلْ.", "ٱلْأَمِينِ অর্থ নিরাপদ। এটি “শহর” শব্দের পরে এসেছে, এতেও ٱلْ আছে।"),
        ),
        Choose(
            Txt("How do these two words fit together?", "এই দুটি শব্দের সম্পর্ক কী?"),
            listOf(
                grammarOption("“X of Y”", "“কার বা কিসের”", "In “X of Y” the first noun has no ٱلْ. Here both words have it.", "ওই জোড়ায় প্রথম শব্দে ٱلْ থাকে না। এখানে দুটিতেই আছে।"),
                grammarOption("An action and its doer", "কাজ ও যে কাজ করে", "There is no verb here. “Path” is a noun.", "এখানে ক্রিয়া নেই। “পথ” বিশেষ্য।"),
                grammarOption("A noun and its description", "বিশেষ্য ও তার বর্ণনা", "Yes. Both have ٱلْ and both end in fatḥah.", "ঠিক। দুটিতেই ٱلْ আছে, দুটির শেষেই যবর।"),
            ),
            2, "ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ",
        ),
        Match(
            Txt("Match each pair to its meaning.", "শব্দজোড়ার সঙ্গে অর্থ মেলান।"),
            listOf(
                grammarPhrase("مَلِكِ ٱلنَّاسِ", "King of the people", "মানুষের অধিপতি"),
                grammarPhrase("ٱلْبَلَدِ ٱلْأَمِينِ", "the secure city", "নিরাপদ শহর"),
                grammarPhrase("نَصْرُ ٱللَّهِ", "the help of Allah", "আল্লাহর সাহায্য"),
                grammarPhrase("يَوْمِ ٱلدِّينِ", "Day of the Judgment", "বিচারের দিন"),
            ),
        ),
        Listen(
            listOf(
                grammarEx("95:3:3", "ٱلْأَمِينِ", "the secure", "নিরাপদ"),
                grammarEx("1:6:3", "ٱلْمُسْتَقِيمَ", "the straight", "সরল"),
                grammarEx("1:4:3", "ٱلدِّينِ", "the Judgment", "বিচার"),
            ),
            1,
            Txt("You heard ٱلْمُسْتَقِيمَ. It describes “the path”.", "আপনি শুনেছেন ٱلْمُسْتَقِيمَ। এটি “পথ” শব্দের বর্ণনা।"),
        ),
    ),
)

private fun grammarLessonRoots() = Lesson(
    "grammar-8",
    Txt("Three root letters", "তিনটি মূল হরফ"),
    Txt("Find the letters that tie a family of words together.", "যে হরফগুলো এক পরিবারের শব্দকে জোড়ে, সেগুলো খুঁজুন।"),
    listOf(
        Teach(
            Txt("Most words hide three letters", "বেশির ভাগ শব্দে তিন হরফ"),
            Txt("ع ب د carry the idea of worship and service. These letters are the root. The other letters shape the word.", "ع ب د হরফে ইবাদত ও দাসত্বের অর্থ আছে। এই হরফগুলো মূল। বাকি হরফ শব্দকে গড়ে।"),
            arabic = "نَعْبُدُ", spans = listOf(Span("عْبُدُ", Hue.ROOT)), word = "1:5:2",
        ),
        Teach(
            Txt("One root, a family", "এক মূল, এক পরিবার"),
            Txt("Follow the colored letters. The order ع then ب then د never changes.", "রঙিন হরফগুলো দেখুন। ع, ب, د ক্রমটি বদলায় না।"),
            examples = listOf(
                grammarEx("1:5:2", "نَعْبُدُ", "we worship", "আমরা ইবাদত করি", Span("عْبُدُ", Hue.ROOT)),
                grammarEx("96:10:1", "عَبْدًا", "a servant", "একজন বান্দা", Span("عَبْدً", Hue.ROOT)),
                grammarEx("109:3:3", "عَٰبِدُونَ", "worshippers", "ইবাদতকারীরা", Span("عَٰبِدُ", Hue.ROOT)),
            ),
        ),
        Tap(
            Txt("Tap the three root letters: خ ل ق.", "তিনটি মূল হরফে চাপুন: خ ل ق।"),
            "خَلَقْنَا",
            listOf(Span("خَ", Hue.ROOT), Span("لَ", Hue.ROOT), Span("قْ", Hue.ROOT)),
            Txt("خ ل ق carry the idea of creating. The ending نَا means “We”.", "خ ل ق হরফে সৃষ্টি করার অর্থ আছে। শেষের نَا অর্থ “আমরা”।"),
        ),
        Teach(
            Txt("The shape adds meaning", "গঠনও অর্থ যোগ করে"),
            Txt("A long ā after the first root letter and an i after the second often mean “the one who does it”. This shape is a pattern.", "প্রথম মূল হরফের পরে লম্বা আ আর দ্বিতীয়টিতে যের থাকলে প্রায়ই অর্থ হয় “যে কাজটি করে”। এই গঠনকে ওজন বলে।"),
            examples = listOf(
                grammarEx("113:5:5", "حَسَدَ", "he envied", "সে হিংসা করেছে", Span("حَسَدَ", Hue.ROOT)),
                grammarEx("113:5:3", "حَاسِدٍ", "an envier", "হিংসুক", Span("حَ", Hue.ROOT), Span("سِدٍ", Hue.ROOT)),
            ),
        ),
        Choose(
            Txt("What is the root of this word?", "এই শব্দের মূল কী?"),
            listOf(
                grammarArabic("ح ا س", "The ا only makes the long ā of the pattern. It is not in the root.", "ا শুধু লম্বা আ-এর জন্য এসেছে। এটি মূলের অংশ নয়।"),
                grammarArabic("ح س د", "Yes. Remove the pattern’s ا and these three remain.", "ঠিক। গঠনের ا বাদ দিলে এই তিনটি থাকে।"),
                grammarArabic("ا س د", "The first letter ح belongs to the root, and ا does not.", "প্রথম হরফ ح মূলের অংশ, ا নয়।"),
            ),
            1, "حَاسِدٍ", word = "113:5:3",
        ),
        Teach(
            Txt("مَ … و …: it receives", "مَ … و …: যার ওপর কাজ হয়"),
            Txt("Here مَ comes first and و comes before the last root letter. This pattern often means “the one the action falls on”.", "এখানে শুরুতে مَ আর শেষ মূল হরফের আগে و আছে। এই গঠনে প্রায়ই বোঝায় যার ওপর কাজটি হয়।"),
            arabic = "ٱلْمَغْضُوبِ", spans = listOf(Span("غْضُ", Hue.ROOT), Span("بِ", Hue.ROOT)), word = "1:7:6",
        ),
        Teach(
            Txt("A root you say often", "যে মূল বারবার পড়েন"),
            Txt("ر ح م carry the idea of mercy. Both words come from them, in two different patterns.", "ر ح م হরফে দয়ার অর্থ আছে। দুটি শব্দই এই মূল থেকে, গঠন আলাদা।"),
            examples = listOf(
                grammarEx("1:3:1", "ٱلرَّحْمَٰنِ", "the Most Merciful", "পরম করুণাময়", Span("رَّحْمَ", Hue.ROOT)),
                grammarEx("1:3:2", "ٱلرَّحِيمِ", "the Ever Merciful", "অতি দয়ালু", Span("رَّحِ", Hue.ROOT), Span("مِ", Hue.ROOT)),
            ),
        ),
        Match(
            Txt("Match each word to its root.", "শব্দের সঙ্গে তার মূল মেলান।"),
            listOf(
                grammarEx("1:2:1", "ٱلْحَمْدُ", "ح م د", "ح م د"),
                grammarEx("113:5:3", "حَاسِدٍ", "ح س د", "ح س د"),
                grammarEx("1:3:2", "ٱلرَّحِيمِ", "ر ح م", "ر ح م"),
                grammarEx("109:3:3", "عَٰبِدُونَ", "ع ب د", "ع ب د"),
            ),
        ),
        Choose(
            Txt("The root ع ل م is about knowing. Which word is from another root?", "ع ل م মূলের অর্থ জানা। কোন শব্দটি অন্য মূলের?"),
            listOf(
                grammarArabic("عَلَقٍ", "Yes. Its letters are ع ل ق. The last one is ق, not م.", "ঠিক। এর হরফ ع ل ق। শেষেরটি ق, م নয়।"),
                grammarArabic("عَلَّمَ", "This has ع ل م. It means “He taught”.", "এতে ع ل م আছে। অর্থ “তিনি শিখিয়েছেন”।"),
                grammarArabic("يَعْلَمْ", "This has ع ل م after the يَ. It means “know”.", "يَ এর পরে ع ل م আছে। অর্থ “জানা”।"),
            ),
            0,
        ),
        Listen(
            listOf(
                grammarEx("96:10:1", "عَبْدًا", "a servant", "একজন বান্দা"),
                grammarEx("1:5:2", "نَعْبُدُ", "we worship", "আমরা ইবাদত করি"),
                grammarEx("109:3:3", "عَٰبِدُونَ", "worshippers", "ইবাদতকারীরা"),
            ),
            2,
            Txt("You heard عَٰبِدُونَ. All three share one root, but the long ā marks this one.", "আপনি শুনেছেন عَٰبِدُونَ। তিনটির মূল এক, তবে এটিতে লম্বা আ আছে।"),
        ),
        Build(
            Txt("Build: He taught, the human being, what, not, he knew.", "সাজান: তিনি শিখিয়েছেন, মানুষকে, যা, না, সে জানত।"),
            listOf("عَلَّمَ", "ٱلْإِنسَٰنَ", "مَا", "لَمْ", "يَعْلَمْ"),
            Txt("The first and last words share the root ع ل م.", "প্রথম ও শেষ শব্দের মূল একই: ع ل م।"),
        ),
    ),
)

private fun grammarLessonPast() = Lesson(
    "grammar-9",
    Txt("Past verbs", "অতীতের ক্রিয়া"),
    Txt("Read the end of a past verb to see who did it.", "অতীতের ক্রিয়ার শেষ দেখে বুঝুন কে কাজটি করেছে।"),
    listOf(
        Teach(
            Txt("The plain form is “he”", "সাধারণ রূপে “সে” বা “তিনি”"),
            Txt("خَلَقَ means “He created”. Nothing is added at the end. This finished-action form is the past verb, or māḍī.", "خَلَقَ অর্থ “তিনি সৃষ্টি করেছেন”। শেষে বাড়তি কিছু নেই। শেষ হয়ে যাওয়া কাজের এই রূপকে মাদী বলে।"),
            arabic = "خَلَقَ", spans = listOf(Span("خَلَقَ", Hue.VERB)), word = "96:1:5",
        ),
        Teach(
            Txt("I and you", "আমি ও আপনি"),
            Txt("تُ means I. تَ means you, for one male. Only the vowel changes.", "تُ অর্থ আমি। تَ অর্থ আপনি বা তুমি, একজন পুরুষ। শুধু স্বর বদলায়।"),
            examples = listOf(
                grammarEx("12:4:7", "رَأَيْتُ", "I saw", "আমি দেখেছি", Span("رَأَيْ", Hue.VERB), Span("تُ", Hue.PRONOUN)),
                grammarEx("1:7:3", "أَنْعَمْتَ", "You have blessed", "আপনি অনুগ্রহ করেছেন", Span("أَنْعَمْ", Hue.VERB), Span("تَ", Hue.PRONOUN)),
            ),
        ),
        Choose(
            Txt("Who did the action in this word?", "এই শব্দে কাজটি কে করেছে?"),
            listOf(
                grammarOption("you", "আপনি", "“You” would end in تَ, with fatḥah.", "“আপনি” হলে শেষে যবরসহ تَ থাকত।"),
                grammarOption("he", "সে", "“He” would have no added ت.", "“সে” হলে বাড়তি ت থাকত না।"),
                grammarOption("I", "আমি", "Yes. تُ with ḍammah means I.", "ঠিক। পেশসহ تُ অর্থ আমি।"),
            ),
            2, "رَأَيْتُ", listOf(Span("تُ", Hue.PRONOUN)), "12:4:7",
        ),
        Teach(
            Txt("We and they", "আমরা ও তারা"),
            Txt("نَا means we. وا means they. The alif after و is written but not read.", "نَا অর্থ আমরা। وا অর্থ তারা। و এর পরের আলিফ লেখা হয়, পড়া হয় না।"),
            examples = listOf(
                grammarEx("95:4:2", "خَلَقْنَا", "We created", "আমরা সৃষ্টি করেছি", Span("خَلَقْ", Hue.VERB), Span("نَا", Hue.PRONOUN)),
                grammarEx("103:3:3", "ءَامَنُوا", "they believed", "তারা ঈমান এনেছে", Span("ءَامَنُ", Hue.VERB), Span("وا", Hue.PRONOUN)),
            ),
        ),
        Teach(
            Txt("She, or it", "সে (স্ত্রীবাচক)"),
            Txt("A quiet تْ at the end means the doer is feminine. Here the verb speaks of scales, a plural of things. Arabic often treats that as feminine.", "শেষে সুকূনসহ تْ থাকলে কর্তা স্ত্রীবাচক। এখানে দাঁড়িপাল্লার কথা, যা জিনিসের বহুবচন। আরবিতে একে প্রায়ই স্ত্রীবাচক ধরা হয়।"),
            arabic = "ثَقُلَتْ", spans = listOf(Span("ثَقُلَ", Hue.VERB), Span("تْ", Hue.FOCUS)), word = "101:6:3",
        ),
        Match(
            Txt("Match each verb to its doer.", "ক্রিয়ার সঙ্গে কর্তা মেলান।"),
            listOf(
                grammarEx("103:3:3", "ءَامَنُوا", "they", "তারা"),
                grammarEx("96:1:5", "خَلَقَ", "He", "তিনি"),
                grammarEx("1:7:3", "أَنْعَمْتَ", "You", "আপনি"),
                grammarEx("95:4:2", "خَلَقْنَا", "We", "আমরা"),
            ),
        ),
        Listen(
            listOf(
                grammarEx("95:4:2", "خَلَقْنَا", "We created", "আমরা সৃষ্টি করেছি"),
                grammarEx("96:1:5", "خَلَقَ", "He created", "তিনি সৃষ্টি করেছেন"),
                grammarEx("103:3:3", "ءَامَنُوا", "they believed", "তারা ঈমান এনেছে"),
            ),
            0,
            Txt("You heard خَلَقْنَا. The ending نَا means We.", "আপনি শুনেছেন خَلَقْنَا। শেষের نَا অর্থ আমরা।"),
        ),
        Tap(
            Txt("Tap the ending that means “We”.", "“আমরা” অর্থের শেষ অংশে চাপুন।"),
            "لَقَدْ خَلَقْنَا ٱلْإِنسَٰنَ",
            listOf(Span("نَا", Hue.PRONOUN)),
            Txt("نَا closes the verb خَلَقْنَا and tells you who did it.", "نَا ক্রিয়া خَلَقْنَا এর শেষে বসে কর্তাকে বোঝায়।"),
        ),
        Teach(
            Txt("The doer can be its own word", "কর্তা আলাদা শব্দও হতে পারে"),
            Txt("Here the verb comes first and the doer follows. The doer, “help”, ends in ḍammah.", "এখানে আগে ক্রিয়া, পরে কর্তা। কর্তা “সাহায্য” শব্দের শেষে পেশ।"),
            arabic = "جَآءَ نَصْرُ ٱللَّهِ", spans = listOf(Span("جَآءَ", Hue.VERB), Span("رُ", Hue.DAMMA)),
        ),
        Choose(
            Txt("Who is speaking in “and the human being said”?", "এই অংশে কে কথা বলেছে?"),
            listOf(
                grammarOption("I", "আমি", "“I” would add تُ to the verb.", "“আমি” হলে ক্রিয়ার শেষে تُ থাকত।"),
                grammarOption("the human being", "মানুষ", "Yes. ٱلْإِنسَٰنُ follows the verb and ends in ḍammah.", "ঠিক। ٱلْإِنسَٰنُ ক্রিয়ার পরে এসেছে, শেষে পেশ।"),
                grammarOption("they", "তারা", "“They” would add وا to the verb.", "“তারা” হলে ক্রিয়ার শেষে وا থাকত।"),
            ),
            1, "وَقَالَ ٱلْإِنسَٰنُ", listOf(Span("قَالَ", Hue.VERB), Span("نُ", Hue.DAMMA)),
        ),
        Build(
            Txt("Build: when, comes, the help of, Allah, and the victory.", "সাজান: যখন, আসে, সাহায্য, আল্লাহর, এবং বিজয়।"),
            listOf("إِذَا", "جَآءَ", "نَصْرُ", "ٱللَّهِ", "وَٱلْفَتْحُ"),
            Txt("The verb is in its past form. After إِذَا, “when”, we translate it as “comes”.", "ক্রিয়াটি অতীতের রূপে আছে। إِذَا বা “যখন” এর পরে আমরা “আসে” অনুবাদ করি।"),
        ),
    ),
)

private fun grammarLessonPresent() = Lesson(
    "grammar-10",
    Txt("Present verbs", "বর্তমানের ক্রিয়া"),
    Txt("Read the first letter of the verb to see who does it.", "ক্রিয়ার প্রথম হরফ দেখে বুঝুন কে কাজটি করে।"),
    listOf(
        Teach(
            Txt("يَ at the front: he", "শুরুতে يَ: সে"),
            Txt("A past verb changes at the end. A present verb starts with an extra letter. يَ often means he. This form is called muḍāriʿ.", "অতীতের ক্রিয়া শেষে বদলায়। বর্তমানের ক্রিয়ায় শুরুতে বাড়তি হরফ বসে। يَ প্রায়ই “সে” বোঝায়। এই রূপকে মুদারি বলে।"),
            arabic = "يَعْلَمُ", spans = listOf(Span("يَ", Hue.FOCUS), Span("عْلَمُ", Hue.VERB)), word = "100:9:2",
        ),
        Teach(
            Txt("أَ is I, نَ is we", "أَ মানে আমি, نَ মানে আমরা"),
            Txt("The rest of the word stays the same. Only the first letter changes.", "শব্দের বাকি অংশ একই থাকে। শুধু প্রথম হরফ বদলায়।"),
            examples = listOf(
                grammarEx("109:2:2", "أَعْبُدُ", "I worship", "আমি ইবাদত করি", Span("أَ", Hue.FOCUS), Span("عْبُدُ", Hue.VERB)),
                grammarEx("1:5:2", "نَعْبُدُ", "we worship", "আমরা ইবাদত করি", Span("نَ", Hue.FOCUS), Span("عْبُدُ", Hue.VERB)),
            ),
        ),
        Choose(
            Txt("Who is doing the action?", "কাজটি কে করছে?"),
            listOf(
                grammarOption("I", "আমি", "Yes. The أَ at the front means I.", "ঠিক। শুরুর أَ অর্থ আমি।"),
                grammarOption("we", "আমরা", "“We” would start with نَ.", "“আমরা” হলে শুরুতে نَ থাকত।"),
                grammarOption("he", "সে", "“He” would start with يَ.", "“সে” হলে শুরুতে يَ থাকত।"),
            ),
            0, "أَعْبُدُ", listOf(Span("أَ", Hue.FOCUS)), "109:2:2",
        ),
        Teach(
            Txt("ونَ at the end: a group", "শেষে ونَ: অনেকজন"),
            Txt("تَ at the front often means you. ونَ at the end shows a group. So تَ … ونَ is “you all”, and يَ … ونَ is “they”.", "শুরুতে تَ প্রায়ই “তুমি” বোঝায়। শেষে ونَ থাকলে অনেকজন। তাই تَ … ونَ অর্থ তোমরা, আর يَ … ونَ অর্থ তারা।"),
            examples = listOf(
                grammarEx("109:2:4", "تَعْبُدُونَ", "you all worship", "তোমরা ইবাদত করো", Span("تَ", Hue.FOCUS), Span("ونَ", Hue.PRONOUN)),
                grammarEx("110:2:3", "يَدْخُلُونَ", "they enter", "তারা প্রবেশ করে", Span("يَ", Hue.FOCUS), Span("ونَ", Hue.PRONOUN)),
            ),
        ),
        Match(
            Txt("Match each verb to its meaning.", "ক্রিয়ার সঙ্গে অর্থ মেলান।"),
            listOf(
                grammarEx("110:2:3", "يَدْخُلُونَ", "they enter", "তারা প্রবেশ করে"),
                grammarEx("1:5:2", "نَعْبُدُ", "we worship", "আমরা ইবাদত করি"),
                grammarEx("100:9:2", "يَعْلَمُ", "he knows", "সে জানে"),
                grammarEx("109:2:4", "تَعْبُدُونَ", "you all worship", "তোমরা ইবাদত করো"),
            ),
        ),
        Tap(
            Txt("Tap the نَ that means “we” in both verbs.", "দুটি ক্রিয়াতেই “আমরা” অর্থের نَ খুঁজে চাপুন।"),
            "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
            listOf(Span("نَ", Hue.FOCUS, 0), Span("نَ", Hue.FOCUS, 1)),
            Txt("نَعْبُدُ is “we worship”. نَسْتَعِينُ is “we ask for help”.", "نَعْبُدُ অর্থ আমরা ইবাদত করি। نَسْتَعِينُ অর্থ আমরা সাহায্য চাই।"),
        ),
        Teach(
            Txt("لَمْ turns it into “did not”", "لَمْ যোগ হলে “করেনি”"),
            Txt("لَمْ comes before a present verb but speaks of the past. The verb here ends in sukūn.", "لَمْ বর্তমানের ক্রিয়ার আগে বসে, কিন্তু অর্থ হয় অতীতের। এখানে ক্রিয়ার শেষে সুকূন আসে।"),
            arabic = "لَمْ يَلِدْ", spans = listOf(Span("لَمْ", Hue.PARTICLE), Span("دْ", Hue.SUKUN)),
        ),
        Choose(
            Txt("How do we translate لَمْ in “lam yalid”?", "এখানে لَمْ এর অর্থ কী?"),
            listOf(
                grammarOption("does not", "করেন না", "لَا gives “does not”. لَمْ points to the past.", "“করেন না” বোঝায় لَا। لَمْ অতীতের কথা বলে।"),
                grammarOption("did not", "করেননি", "Yes. لَمْ makes a past “not”.", "ঠিক। لَمْ অতীতের “না” বোঝায়।"),
                grammarOption("will not", "করবেন না", "لَنْ gives “will not”. It ends in ن, not م.", "“করবেন না” বোঝায় لَنْ। এর শেষে ن, م নয়।"),
            ),
            1, "لَمْ يَلِدْ", listOf(Span("لَمْ", Hue.PARTICLE)),
        ),
        Listen(
            listOf(
                grammarEx("109:2:2", "أَعْبُدُ", "I worship", "আমি ইবাদত করি"),
                grammarEx("109:2:4", "تَعْبُدُونَ", "you all worship", "তোমরা ইবাদত করো"),
                grammarEx("1:5:2", "نَعْبُدُ", "we worship", "আমরা ইবাদত করি"),
            ),
            2,
            Txt("You heard نَعْبُدُ. It starts with نَ, so it means we worship.", "আপনি শুনেছেন نَعْبُدُ। শুরুতে نَ, তাই অর্থ আমরা ইবাদত করি।"),
        ),
        Build(
            Txt("Build: not, I worship, what, you all worship.", "সাজান: না, আমি ইবাদত করি, যার, তোমরা ইবাদত করো।"),
            listOf("لَآ", "أَعْبُدُ", "مَا", "تَعْبُدُونَ"),
            Txt("The أَ verb, “I”, comes first. The تَ verb, “you all”, comes last.", "আগে أَ দিয়ে “আমি”। শেষে تَ দিয়ে “তোমরা”।"),
        ),
    ),
)

private fun grammarLessonCommands() = Lesson(
    "grammar-11",
    Txt("Do, and do not", "করুন ও করবেন না"),
    Txt("Recognize a command and a “do not”.", "আদেশ ও নিষেধ চিনুন।"),
    listOf(
        Teach(
            Txt("One word that asks", "এক শব্দের আদেশ"),
            Txt("قُلْ means say. It tells one person to act, and it ends in sukūn. This form is the command, or amr.", "قُلْ অর্থ বলুন। এটি একজনকে কাজ করতে বলে, শেষে সুকূন আছে। এই রূপকে আমর বলে।"),
            arabic = "قُلْ", spans = listOf(Span("قُ", Hue.VERB), Span("لْ", Hue.SUKUN)), word = "112:1:1",
        ),
        Teach(
            Txt("Many start with ٱ", "অনেকগুলো ٱ দিয়ে শুরু"),
            Txt("A helping alif makes the word easy to start. The same form is used for a request, as in “guide us”.", "সহজে শুরু করার জন্য আগে একটি আলিফ বসে। অনুরোধেও একই রূপ, যেমন “আমাদের পথ দেখান”।"),
            examples = listOf(
                grammarEx("96:1:1", "ٱقْرَأْ", "read, recite", "পড়ুন", Span("ٱ", Hue.FOCUS), Span("قْرَأْ", Hue.VERB)),
                grammarEx("1:6:1", "ٱهْدِنَا", "guide us", "আমাদের পথ দেখান", Span("ٱ", Hue.FOCUS), Span("هْدِ", Hue.VERB)),
            ),
        ),
        Choose(
            Txt("Which word is a command?", "কোন শব্দটি আদেশ?"),
            listOf(
                grammarArabic("خَلَقَ", "This is a past verb: He created.", "এটি অতীতের ক্রিয়া: তিনি সৃষ্টি করেছেন।"),
                grammarArabic("نَعْبُدُ", "This is a present verb. نَ means we.", "এটি বর্তমানের ক্রিয়া। نَ অর্থ আমরা।"),
                grammarArabic("ٱقْرَأْ", "Yes. It tells one person: read.", "ঠিক। এটি একজনকে বলে: পড়ুন।"),
            ),
            2,
        ),
        Teach(
            Txt("Commands to a group", "অনেককে আদেশ"),
            Txt("وا at the end speaks to many people. The final alif is not read.", "শেষে وا থাকলে অনেককে বলা হয়। শেষের আলিফ পড়া হয় না।"),
            arabic = "ٱعْبُدُوا", spans = listOf(Span("ٱعْبُدُ", Hue.VERB), Span("وا", Hue.PRONOUN)), word = "2:21:3",
        ),
        Teach(
            Txt("“So” can join the front", "শুরুতে “তাই” যুক্ত হতে পারে"),
            Txt("فَ means so. It is a separate small word, attached in writing.", "فَ অর্থ তাই। এটি আলাদা ছোট শব্দ, শুধু জুড়ে লেখা হয়।"),
            examples = listOf(
                grammarEx("108:2:1", "فَصَلِّ", "so pray", "তাই নামাজ পড়ুন", Span("فَ", Hue.PARTICLE), Span("صَلِّ", Hue.VERB)),
                grammarEx("110:3:1", "فَسَبِّحْ", "so glorify", "তাই পবিত্রতা ঘোষণা করুন", Span("فَ", Hue.PARTICLE), Span("سَبِّحْ", Hue.VERB)),
            ),
        ),
        Match(
            Txt("Match each command to its meaning.", "আদেশের সঙ্গে অর্থ মেলান।"),
            listOf(
                grammarEx("108:2:1", "فَصَلِّ", "so pray", "তাই নামাজ পড়ুন"),
                grammarEx("112:1:1", "قُلْ", "say", "বলুন"),
                grammarEx("110:3:1", "فَسَبِّحْ", "so glorify", "তাই পবিত্রতা ঘোষণা করুন"),
                grammarEx("96:1:1", "ٱقْرَأْ", "read, recite", "পড়ুন"),
            ),
        ),
        Teach(
            Txt("Do not", "করবেন না"),
            Txt("To say “do not” to one person, use لَا, then a verb with تَ that ends in sukūn. This is called nahy.", "একজনকে নিষেধ করতে لَا বসে, তারপর تَ দিয়ে শুরু ক্রিয়া, যার শেষে সুকূন। একে নাহি বলে।"),
            arabic = "فَلَا تَقْهَرْ", spans = listOf(Span("لَا", Hue.PARTICLE), Span("تَ", Hue.FOCUS), Span("رْ", Hue.SUKUN)),
        ),
        Choose(
            Txt("Here the verb means “be harsh with”. What does the phrase say?", "এখানে ক্রিয়ার অর্থ “কঠোর হওয়া”। পুরো কথার অর্থ কী?"),
            listOf(
                grammarOption("so he was not harsh", "তাই সে কঠোর হয়নি", "“He” would start with يَ, and the past “not” is لَمْ.", "“সে” হলে শুরুতে يَ থাকত, আর অতীতের “না” হলো لَمْ।"),
                grammarOption("so do not be harsh", "তাই কঠোর হবেন না", "Yes. لَا, then تَ, then sukūn at the end.", "ঠিক। لَا, তারপর تَ, আর শেষে সুকূন।"),
                grammarOption("so be harsh", "তাই কঠোর হোন", "لَا means not, so this is not a “do”.", "لَا অর্থ না, তাই এটি করতে বলা নয়।"),
            ),
            1, "فَلَا تَقْهَرْ", listOf(Span("لَا", Hue.PARTICLE), Span("رْ", Hue.SUKUN)),
        ),
        Tap(
            Txt("Tap the word that means “not”.", "“না” অর্থের শব্দে চাপুন।"),
            "وَأَمَّا ٱلسَّآئِلَ فَلَا تَنْهَرْ",
            listOf(Span("لَا", Hue.PARTICLE)),
            Txt("لَا means not. The فَ before it means “so”.", "لَا অর্থ না। আগের فَ অর্থ “তাই”।"),
        ),
        Listen(
            listOf(
                grammarEx("96:1:1", "ٱقْرَأْ", "read, recite", "পড়ুন"),
                grammarEx("112:1:1", "قُلْ", "say", "বলুন"),
                grammarEx("108:2:1", "فَصَلِّ", "so pray", "তাই নামাজ পড়ুন"),
            ),
            0,
            Txt("You heard ٱقْرَأْ, “read”. It ends in a hamzah with sukūn.", "আপনি শুনেছেন ٱقْرَأْ, “পড়ুন”। এর শেষে সুকূনসহ হামযা।"),
        ),
        Build(
            Txt("Build: read, in the name of, your Lord, the One who, created.", "সাজান: পড়ুন, নামে, আপনার প্রতিপালকের, যিনি, সৃষ্টি করেছেন।"),
            listOf("ٱقْرَأْ", "بِٱسْمِ", "رَبِّكَ", "ٱلَّذِي", "خَلَقَ"),
            Txt("The command opens the verse. The past verb closes it.", "আদেশ দিয়ে আয়াত শুরু। অতীতের ক্রিয়া দিয়ে শেষ।"),
        ),
    ),
)

private fun grammarLessonEndings() = Lesson(
    "grammar-12",
    Txt("Endings show the job", "শেষ স্বরে শব্দের কাজ"),
    Txt("Use endings to read a full verse of al-Fātiḥah.", "শেষ স্বর দেখে সূরা ফাতিহার একটি আয়াত বুঝুন।"),
    listOf(
        Teach(
            Txt("Ḍammah: the doer", "পেশ: যে কাজ করে"),
            Txt("The human being speaks here, so the word ends in ḍammah. This state is called rafʿ.", "এখানে মানুষ কথা বলছে, তাই শব্দের শেষে পেশ। এই অবস্থাকে রফা বলে।"),
            arabic = "وَقَالَ ٱلْإِنسَٰنُ", spans = listOf(Span("قَالَ", Hue.VERB), Span("نُ", Hue.DAMMA)),
        ),
        Teach(
            Txt("Fatḥah: the receiver", "যবর: যার ওপর কাজ হয়"),
            Txt("Here the human being is what was created. The same word now ends in fatḥah. This state is called naṣb.", "এখানে মানুষকে সৃষ্টি করা হয়েছে। একই শব্দের শেষে এখন যবর। এই অবস্থাকে নাসব বলে।"),
            arabic = "خَلَقَ ٱلْإِنسَٰنَ", spans = listOf(Span("خَلَقَ", Hue.VERB), Span("نَ", Hue.FATHA)),
        ),
        Teach(
            Txt("Kasrah: after a preposition or “of”", "যের: হরফে জার বা “এর” এর পরে"),
            Txt("You already know this one. This state is called jarr.", "এটি আপনি আগেই শিখেছেন। এই অবস্থাকে জার বলে।"),
            arabic = "مَلِكِ ٱلنَّاسِ", spans = listOf(Span("سِ", Hue.KASRA)),
        ),
        Match(
            Txt("One word, three verses. Match the ending to the job.", "এক শব্দ, তিন আয়াত। শেষ স্বরের সঙ্গে কাজ মেলান।"),
            listOf(
                grammarEx("110:2:2", "ٱلنَّاسَ", "The receiver: you see the people", "যার ওপর কাজ হয়: মানুষদের দেখেন", Span("سَ", Hue.FATHA)),
                grammarEx("114:1:4", "ٱلنَّاسِ", "After “of”: Lord of the people", "“এর” সম্পর্ক: মানুষের প্রতিপালক", Span("سِ", Hue.KASRA)),
                grammarEx("99:6:3", "ٱلنَّاسُ", "The doer: the people come forward", "যে কাজ করে: মানুষ বের হয়", Span("سُ", Hue.DAMMA)),
            ),
        ),
        Listen(
            listOf(
                grammarEx("110:2:2", "ٱلنَّاسَ", "ending a: the receiver", "শেষে যবর: যার ওপর কাজ হয়"),
                grammarEx("99:6:3", "ٱلنَّاسُ", "ending u: the doer", "শেষে পেশ: যে কাজ করে"),
                grammarEx("114:1:4", "ٱلنَّاسِ", "ending i: after “of”", "শেষে যের: “এর” সম্পর্ক"),
            ),
            1,
            Txt("You heard ٱلنَّاسُ. The short u marks the doer.", "আপনি শুনেছেন ٱلنَّاسُ। শেষের ছোট উ কর্তাকে বোঝায়।"),
        ),
        Teach(
            Txt("Now a full verse: the first word", "এবার পুরো আয়াত: প্রথম শব্দ"),
            Txt("ٱلْحَمْدُ ends in ḍammah. The sentence is about praise. A noun that opens a sentence like this also takes ḍammah.", "ٱلْحَمْدُ শব্দের শেষে পেশ। বাক্যটি প্রশংসা নিয়ে। এভাবে বাক্যের শুরুতে বসা বিশেষ্যেও পেশ হয়।"),
            arabic = "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", spans = listOf(Span("دُ", Hue.DAMMA)),
        ),
        Teach(
            Txt("The second word", "দ্বিতীয় শব্দ"),
            Txt("لِ means for or belongs to. It is a preposition, so the name Allah ends in kasrah.", "لِ অর্থ জন্য। এটি হরফে জার, তাই আল্লাহ নামের শেষে যের।"),
            arabic = "لِلَّهِ", spans = listOf(Span("لِ", Hue.PARTICLE), Span("هِ", Hue.KASRA)), word = "1:2:2",
        ),
        Choose(
            Txt("رَبِّ gives more detail about Allah. Why does it end in kasrah?", "رَبِّ আল্লাহর পরিচয় দেয়। এর শেষে যের কেন?"),
            listOf(
                grammarOption("It copies the ending of لِلَّهِ", "এটি لِلَّهِ এর শেষকে অনুসরণ করে", "Yes. A describing noun follows the word it describes.", "ঠিক। বর্ণনার শব্দ তার আগের শব্দের শেষকে অনুসরণ করে।"),
                grammarOption("It is a verb", "এটি ক্রিয়া", "رَبِّ means Lord. It is a noun.", "رَبِّ অর্থ প্রতিপালক। এটি বিশেষ্য।"),
                grammarOption("It is the doer", "এটি কর্তা", "The doer would end in ḍammah.", "কর্তা হলে শেষে পেশ থাকত।"),
            ),
            0, "لِلَّهِ رَبِّ", listOf(Span("هِ", Hue.KASRA), Span("بِّ", Hue.KASRA)),
        ),
        Teach(
            Txt("The last two words", "শেষ দুটি শব্দ"),
            Txt("This is “X of Y”: Lord of the worlds. A plural like this shows the state with ينَ instead of a kasrah.", "এটি “এর” সম্পর্ক: জগৎসমূহের প্রতিপালক। এমন বহুবচনে যেরের বদলে ينَ দিয়ে এই অবস্থা বোঝায়।"),
            arabic = "رَبِّ ٱلْعَٰلَمِينَ", spans = listOf(Span("رَبِّ", Hue.NOUN), Span("ينَ", Hue.FOCUS)),
        ),
        Tap(
            Txt("Tap the letter whose ḍammah marks what the sentence is about.", "বাক্যটি যা নিয়ে, তার শেষের পেশযুক্ত হরফে চাপুন।"),
            "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
            listOf(Span("دُ", Hue.DAMMA)),
            Txt("The دُ of ٱلْحَمْدُ. It is the only ḍammah in the verse.", "ٱلْحَمْدُ শব্দের دُ। আয়াতে এটিই একমাত্র পেশ।"),
        ),
        Choose(
            Txt("Which translation follows the endings?", "শেষ স্বর অনুযায়ী কোন অনুবাদটি ঠিক?"),
            listOf(
                grammarOption("Allah praised the worlds", "আল্লাহ জগৎসমূহের প্রশংসা করেছেন", "There is no verb here, and Allah ends in kasrah, not ḍammah.", "এখানে ক্রিয়া নেই, আর আল্লাহ শব্দের শেষে পেশ নয়, যের।"),
                grammarOption("The worlds are for the Lord of praise", "জগৎসমূহ প্রশংসার প্রতিপালকের জন্য", "رَبِّ is joined to ٱلْعَٰلَمِينَ, not to ٱلْحَمْدُ.", "رَبِّ যুক্ত ٱلْعَٰلَمِينَ এর সঙ্গে, ٱلْحَمْدُ এর সঙ্গে নয়।"),
                grammarOption("All praise is for Allah, Lord of the worlds", "সব প্রশংসা আল্লাহর জন্য, যিনি জগৎসমূহের প্রতিপালক", "Yes. Praise is the topic, لِ gives “for”, and رَبِّ joins “the worlds”.", "ঠিক। বাক্যটি প্রশংসা নিয়ে, لِ অর্থ “জন্য”, আর رَبِّ যুক্ত “জগৎসমূহ” এর সঙ্গে।"),
            ),
            2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
        ),
        Build(
            Txt("Build the verse: praise, for Allah, Lord of, the worlds.", "আয়াতটি সাজান: প্রশংসা, আল্লাহর জন্য, প্রতিপালক, জগৎসমূহ।"),
            listOf("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ"),
            Txt("You have now read each word’s job in this verse.", "এই আয়াতের প্রতিটি শব্দের কাজ আপনি এখন চিনলেন।"),
        ),
    ),
)
