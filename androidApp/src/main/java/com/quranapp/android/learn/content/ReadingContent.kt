package com.quranapp.android.learn.content

import com.quranapp.android.learn.Build
import com.quranapp.android.learn.Choose
import com.quranapp.android.learn.Example
import com.quranapp.android.learn.Hue
import com.quranapp.android.learn.Lesson
import com.quranapp.android.learn.Listen
import com.quranapp.android.learn.Option
import com.quranapp.android.learn.Span
import com.quranapp.android.learn.Speak
import com.quranapp.android.learn.Stage
import com.quranapp.android.learn.Tap
import com.quranapp.android.learn.Teach
import com.quranapp.android.learn.Txt

/** The app loads the verse text. [watchFor] names the tajweed points to notice, each with a word that shows it. */
data class PracticeSurah(val chapter: Int, val verses: Int, val name: Txt, val watchFor: List<Pair<Hue, Txt>>)

/** In teaching order. */
val practiceSurahs: List<PracticeSurah> = listOf(
    PracticeSurah(1, 7, Txt("Al-Fātiḥah", "সূরা ফাতিহা"), listOf(
        Hue.SILENT to Txt("In “ٱلرَّحْمَٰنِ” the lām is silent. Go straight to the doubled r.", "“ٱلرَّحْمَٰنِ” শব্দে লাম পড়া হয় না। সরাসরি দ্বিগুণ রা পড়ুন।"),
        Hue.HEAVY to Txt("In “ٱلصِّرَٰطَ” keep ṣād and ṭā heavy.", "“ٱلصِّرَٰطَ” শব্দে সোয়াদ ও ত্বোয়া মোটা রাখুন।"),
        Hue.IZHAR to Txt("In “أَنْعَمْتَ” say the n clearly before ʿayn.", "“أَنْعَمْتَ” শব্দে আইনের আগে নূন স্পষ্ট পড়ুন।"),
        Hue.MADD_6 to Txt("In “ٱلضَّآلِّينَ” hold the first long ā for 6 counts.", "“ٱلضَّآلِّينَ” শব্দে প্রথম দীর্ঘ আ ৬ হরকত টানুন।"),
    )),
    PracticeSurah(114, 6, Txt("An-Nās", "সূরা নাস"), listOf(
        Hue.GHUNNAH to Txt("In “ٱلنَّاسِ” hold the doubled n in the nose for 2 counts.", "“ٱلنَّاسِ” শব্দে দ্বিগুণ নূনে ২ হরকত গুন্নাহ করুন।"),
        Hue.IKHFA to Txt("In “مِن شَرِّ” hide the n before shīn, with ghunnah.", "“مِن شَرِّ” পড়তে শীনের আগে নূন আড়াল করে গুন্নাহ করুন।"),
        Hue.HEAVY to Txt("In “صُدُورِ” start with a heavy ṣād.", "“صُدُورِ” শব্দ মোটা সোয়াদ দিয়ে শুরু করুন।"),
    )),
    PracticeSurah(113, 5, Txt("Al-Falaq", "সূরা ফালাক"), listOf(
        Hue.QALQALAH to Txt("Stop on “ٱلْفَلَقِ” with a bounce on qāf.", "“ٱلْفَلَقِ” শব্দে থামলে ক্বাফে কলকলাহ করুন।"),
        Hue.IKHFA to Txt("“مِن شَرِّ” comes in four verses. Hide the n each time.", "“مِن شَرِّ” চার আয়াতে আছে। প্রতিবার নূন আড়াল করুন।"),
        Hue.IZHAR to Txt("In “غَاسِقٍ إِذَا” keep the tanwīn n clear before hamzah.", "“غَاسِقٍ إِذَا” পড়তে হামযার আগে তানবীনের নূন স্পষ্ট রাখুন।"),
        Hue.GHUNNAH to Txt("In “ٱلنَّفَّٰثَٰتِ” hold the doubled n for 2 counts.", "“ٱلنَّفَّٰثَٰتِ” শব্দে দ্বিগুণ নূনে ২ হরকত গুন্নাহ করুন।"),
    )),
    PracticeSurah(112, 4, Txt("Al-Ikhlāṣ", "সূরা ইখলাস"), listOf(
        Hue.QALQALAH to Txt("“يَلِدْ” and “يُولَدْ” both end with a bounce on dāl.", "“يَلِدْ” ও “يُولَدْ” দুটির শেষেই দালে কলকলাহ হয়।"),
        Hue.HEAVY to Txt("In “هُوَ ٱللَّهُ” the lām of Allah is heavy, because an a sound comes before it.", "“هُوَ ٱللَّهُ” পড়তে আল্লাহ শব্দের লাম মোটা, কারণ আগে যবর আছে।"),
        Hue.IDGHAM to Txt("In “يَكُن لَّهُۥ” the n melts into lām. There is no ghunnah.", "“يَكُن لَّهُۥ” পড়তে নূন লামে মিশে যায়। গুন্নাহ হয় না।"),
    )),
    PracticeSurah(111, 5, Txt("Al-Masad", "সূরা লাহাব"), listOf(
        Hue.QALQALAH to Txt("Stop on “وَتَبَّ” with a strong bounce on the doubled b.", "“وَتَبَّ” শব্দে থামলে দ্বিগুণ বা-তে জোরে কলকলাহ করুন।"),
        Hue.IDGHAM to Txt("In “لَهَبٍ وَتَبَّ” the tanwīn n melts into wāw with ghunnah.", "“لَهَبٍ وَتَبَّ” পড়তে তানবীনের নূন গুন্নাহসহ ওয়াওয়ে মিশে যায়।"),
        Hue.MADD_LONG to Txt("In “يَدَآ أَبِي” stretch the ā 4–5 counts, because hamzah follows.", "“يَدَآ أَبِي” পড়তে আ ৪–৫ হরকত টানুন, কারণ পরে হামযা আছে।"),
    )),
    PracticeSurah(110, 3, Txt("An-Naṣr", "সূরা নাসর"), listOf(
        Hue.MADD_LONG to Txt("In “جَآءَ” stretch the ā 4–5 counts before hamzah.", "“جَآءَ” শব্দে হামযার আগে আ ৪–৫ হরকত টানুন।"),
        Hue.QALQALAH to Txt("In “يَدْخُلُونَ” give dāl a light bounce.", "“يَدْخُلُونَ” শব্দে দালে হালকা কলকলাহ করুন।"),
        Hue.GHUNNAH to Txt("In “إِنَّهُۥ” hold the doubled n for 2 counts.", "“إِنَّهُۥ” শব্দে দ্বিগুণ নূনে ২ হরকত গুন্নাহ করুন।"),
    )),
    PracticeSurah(109, 6, Txt("Al-Kāfirūn", "সূরা কাফিরুন"), listOf(
        Hue.MADD_LONG to Txt("In “يَٰٓأَيُّهَا” stretch yā 4–5 counts before hamzah.", "“يَٰٓأَيُّهَا” শব্দে হামযার আগে ইয়া ৪–৫ হরকত টানুন।"),
        Hue.IKHFA to Txt("In “أَنتُمْ” hide the n before tā, with ghunnah.", "“أَنتُمْ” শব্দে তা-এর আগে নূন আড়াল করে গুন্নাহ করুন।"),
        Hue.IDGHAM to Txt("In “عَبَدتُّمْ” the dāl melts into tā. Say ʿabattum.", "“عَبَدتُّمْ” শব্দে দাল তা-এর সঙ্গে মিশে যায়। পড়ুন আবাত্তুম।"),
    )),
    PracticeSurah(108, 3, Txt("Al-Kawthar", "সূরা কাউসার"), listOf(
        Hue.MADD_LONG to Txt("In “إِنَّآ أَعْطَيْنَٰكَ” stretch the first ā 4–5 counts before hamzah.", "“إِنَّآ أَعْطَيْنَٰكَ” পড়তে হামযার আগে প্রথম আ ৪–৫ হরকত টানুন।"),
        Hue.IZHAR to Txt("In “وَٱنْحَرْ” keep the n clear before ḥā.", "“وَٱنْحَرْ” শব্দে হা-এর আগে নূন স্পষ্ট রাখুন।"),
        Hue.QALQALAH to Txt("In “ٱلْأَبْتَرُ” give bā a light bounce.", "“ٱلْأَبْتَرُ” শব্দে বা-তে হালকা কলকলাহ করুন।"),
    )),
    PracticeSurah(107, 7, Txt("Al-Māʿūn", "সূরা মাঊন"), listOf(
        Hue.HEAVY to Txt("In “يَحُضُّ” the doubled ḍād is heavy.", "“يَحُضُّ” শব্দে দ্বিগুণ দোয়াদ মোটা।"),
        Hue.IKHFA to Txt("In “عَن صَلَاتِهِمْ” hide the n before ṣād, with ghunnah.", "“عَن صَلَاتِهِمْ” পড়তে সোয়াদের আগে নূন আড়াল করে গুন্নাহ করুন।"),
        Hue.MADD_LONG to Txt("In “يُرَآءُونَ” stretch the ā 4–5 counts before hamzah.", "“يُرَآءُونَ” শব্দে হামযার আগে আ ৪–৫ হরকত টানুন।"),
    )),
    PracticeSurah(106, 4, Txt("Quraysh", "সূরা কুরাইশ"), listOf(
        Hue.MADD_LONG to Txt("In “ٱلشِّتَآءِ” stretch the ā 4–5 counts before hamzah.", "“ٱلشِّتَآءِ” শব্দে হামযার আগে আ ৪–৫ হরকত টানুন।"),
        Hue.QALQALAH to Txt("In “أَطْعَمَهُم” give the heavy ṭā a bounce.", "“أَطْعَمَهُم” শব্দে মোটা ত্বোয়ায় কলকলাহ করুন।"),
        Hue.IDGHAM to Txt("In “أَطْعَمَهُم مِّن” one m melts into the next. Hold the ghunnah.", "“أَطْعَمَهُم مِّن” পড়তে এক মীম পরের মীমে মিশে যায়। গুন্নাহ করুন।"),
        Hue.IKHFA to Txt("In “مِّن جُوعٍ” hide the n before jīm, with ghunnah.", "“مِّن جُوعٍ” পড়তে জীমের আগে নূন আড়াল করে গুন্নাহ করুন।"),
    )),
    PracticeSurah(105, 5, Txt("Al-Fīl", "সূরা ফীল"), listOf(
        Hue.QALQALAH to Txt("In “يَجْعَلْ” give jīm a light bounce.", "“يَجْعَلْ” শব্দে জীমে হালকা কলকলাহ করুন।"),
        Hue.IDGHAM to Txt("In “بِحِجَارَةٍ مِّن” the tanwīn n melts into mīm with ghunnah.", "“بِحِجَارَةٍ مِّن” পড়তে তানবীনের নূন গুন্নাহসহ মীমে মিশে যায়।"),
        Hue.IKHFA to Txt("In “مِّن سِجِّيلٍ” hide the n before sīn, with ghunnah.", "“مِّن سِجِّيلٍ” পড়তে সীনের আগে নূন আড়াল করে গুন্নাহ করুন।"),
    )),
    PracticeSurah(97, 5, Txt("Al-Qadr", "সূরা কদর"), listOf(
        Hue.IKHFA to Txt("In “أَنزَلْنَٰهُ” hide the n before zāy, with ghunnah.", "“أَنزَلْنَٰهُ” শব্দে যায়ের আগে নূন আড়াল করে গুন্নাহ করুন।"),
        Hue.QALQALAH to Txt("In “ٱلْقَدْرِ” give dāl a bounce.", "“ٱلْقَدْرِ” শব্দে দালে কলকলাহ করুন।"),
        Hue.MADD_LONG to Txt("In “ٱلْمَلَٰٓئِكَةُ” stretch the ā 4–5 counts before hamzah.", "“ٱلْمَلَٰٓئِكَةُ” শব্দে হামযার আগে আ ৪–৫ হরকত টানুন।"),
        Hue.IZHAR to Txt("In “سَلَٰمٌ هِيَ” keep the tanwīn n clear before hā.", "“سَلَٰمٌ هِيَ” পড়তে হা-এর আগে তানবীনের নূন স্পষ্ট রাখুন।"),
    )),
    PracticeSurah(95, 8, Txt("At-Tīn", "সূরা তীন"), listOf(
        Hue.QALQALAH to Txt("In “لَقَدْ” give the final dāl a bounce.", "“لَقَدْ” শব্দে শেষের দালে কলকলাহ করুন।"),
        Hue.IKHFA to Txt("In “ٱلْإِنسَٰنَ” hide the n before sīn, with ghunnah.", "“ٱلْإِنسَٰنَ” শব্দে সীনের আগে নূন আড়াল করে গুন্নাহ করুন।"),
        Hue.MADD_LONG to Txt("In “فِيٓ أَحْسَنِ” stretch the ī 4–5 counts before hamzah.", "“فِيٓ أَحْسَنِ” পড়তে হামযার আগে ঈ ৪–৫ হরকত টানুন।"),
        Hue.IZHAR to Txt("In “أَجْرٌ غَيْرُ” keep the tanwīn n clear before ghayn.", "“أَجْرٌ غَيْرُ” পড়তে গাইনের আগে তানবীনের নূন স্পষ্ট রাখুন।"),
    )),
    PracticeSurah(94, 8, Txt("Ash-Sharḥ", "সূরা ইনশিরাহ"), listOf(
        Hue.QALQALAH to Txt("In “صَدْرَكَ” give dāl a bounce.", "“صَدْرَكَ” শব্দে দালে কলকলাহ করুন।"),
        Hue.IKHFA to Txt("In “عَنكَ” and “أَنقَضَ” hide the n, with ghunnah.", "“عَنكَ” ও “أَنقَضَ” শব্দে নূন আড়াল করে গুন্নাহ করুন।"),
        Hue.GHUNNAH to Txt("In “فَإِنَّ” hold the doubled n for 2 counts.", "“فَإِنَّ” শব্দে দ্বিগুণ নূনে ২ হরকত গুন্নাহ করুন।"),
    )),
    PracticeSurah(93, 11, Txt("Aḍ-Ḍuḥā", "সূরা দুহা"), listOf(
        Hue.HEAVY to Txt("In “وَٱلضُّحَىٰ” the doubled ḍād is heavy.", "“وَٱلضُّحَىٰ” শব্দে দ্বিগুণ দোয়াদ মোটা।"),
        Hue.QALQALAH to Txt("In “يَجِدْكَ” give dāl a bounce.", "“يَجِدْكَ” শব্দে দালে কলকলাহ করুন।"),
        Hue.GHUNNAH to Txt("In “فَأَمَّا” hold the doubled m for 2 counts.", "“فَأَمَّا” শব্দে দ্বিগুণ মীমে ২ হরকত গুন্নাহ করুন।"),
        Hue.MADD_LONG to Txt("In “ٱلسَّآئِلَ” stretch the ā 4–5 counts before hamzah.", "“ٱلسَّآئِلَ” শব্দে হামযার আগে আ ৪–৫ হরকত টানুন।"),
    )),
)

private val newVerse = Lesson(
    "reading-1",
    Txt("How to read a new verse", "নতুন আয়াত পড়ার উপায়"),
    Txt("Use four moves: find, split, join, stop.", "চারটি ধাপ: খুঁজুন, ভাগ করুন, মেলান, থামুন।"),
    listOf(
        Teach(
            Txt("Move 1: find the marks", "ধাপ ১: চিহ্ন খুঁজুন"),
            Txt("Do not read yet. Look for sukūn, shaddah and long vowels. They tell you where to slow down.", "এখনই পড়বেন না। সুকূন, শাদ্দা ও দীর্ঘ স্বর খুঁজুন। কোথায় ধীরে পড়বেন তা এগুলো বলে দেয়।"),
            arabic = "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ",
            spans = listOf(Span("لْ", Hue.SUKUN), Span("عُو", Hue.MADD_2), Span("بِّ", Hue.SHADDA), Span("لْ", Hue.SUKUN, 1)),
        ),
        Tap(
            Txt("Tap both letters with sukūn and the one with shaddah.", "সুকূনওয়ালা দুটি হরফ ও শাদ্দাওয়ালা হরফটিতে চাপুন।"),
            "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ",
            listOf(Span("لْ", Hue.SUKUN), Span("بِّ", Hue.SHADDA), Span("لْ", Hue.SUKUN, 1)),
            Txt("Each lām closes a beat. The bā is said twice: rab-bi.", "দুটি লামই ধ্বনি বন্ধ করে। বা দুবার পড়া হয়: রব্-বি।"),
        ),
        Teach(
            Txt("Move 2: split", "ধাপ ২: ভাগ করুন"),
            Txt("Cut a long word into beats. A letter with shaddah ends one beat and starts the next.", "বড় শব্দকে ছোট ছোট ভাগে কাটুন। শাদ্দার হরফ এক ভাগ শেষ করে, পরের ভাগ শুরু করে।"),
            arabic = "بِرَبِّ",
            spans = listOf(Span("بِّ", Hue.SHADDA)),
            word = "113:1:3",
            examples = listOf(
                Example("بِ", Txt("bi", "বি")),
                Example("رَبْ", Txt("rab", "রব্")),
                Example("بِ", Txt("bi", "বি")),
            ),
        ),
        Choose(
            Txt("Which split is right?", "কোন ভাগটি ঠিক?"),
            listOf(
                Option(Txt("a · ʿū · dhu", "আ · ঊ · যু"), Txt("Right. Three beats, and only the middle one is long.", "ঠিক। তিনটি ভাগ, শুধু মাঝেরটি দীর্ঘ।")),
                Option(Txt("aʿ · wu · dhu", "আ‘ · উ · যু"), Txt("The ʿayn has its own ḍammah, so it cannot close the first beat.", "আইনের নিজের পেশ আছে, তাই এটি প্রথম ভাগ বন্ধ করে না।")),
                Option(Txt("a · ʿu · dhū", "আ · উ · যূ"), Txt("This stretches the last vowel. The wāw comes after ʿayn, not after dhāl.", "এতে শেষের স্বর দীর্ঘ হয়েছে। ওয়াও আইনের পরে, যালের পরে নয়।")),
            ),
            0,
            arabic = "أَعُوذُ",
            word = "113:1:2",
        ),
        Teach(
            Txt("Move 3: join", "ধাপ ৩: মেলান"),
            Txt("The alif with ٱ is silent when you join. The last vowel links to the lām. Say bi-rabbil-falaq.", "মিলিয়ে পড়লে ٱ উচ্চারণ হয় না। আগের স্বর লামের সঙ্গে জোড়ে। পড়ুন বিরব্বিল-ফালাক্ব।"),
            arabic = "بِرَبِّ ٱلْفَلَقِ",
            spans = listOf(Span("ٱ", Hue.SILENT), Span("لْ", Hue.SUKUN)),
        ),
        Teach(
            Txt("Move 4: stop", "ধাপ ৪: থামুন"),
            Txt("At a stop, drop the last short vowel. Here qāf is left without a vowel, so it bounces.", "থামলে শেষের ছোট স্বর বাদ দিন। এখানে ক্বাফ স্বরহীন হয়, তাই কলকলাহ হয়।"),
            arabic = "ٱلْفَلَقِ",
            spans = listOf(Span("قِ", Hue.QALQALAH)),
            word = "113:1:4",
        ),
        Choose(
            Txt("You stop on this word. How does it end?", "এই শব্দে থামলেন। শেষটা কেমন হবে?"),
            listOf(
                Option(Txt("-laqi", "-লাক্বি"), Txt("This keeps the kasrah. That is for joining, not stopping.", "এতে যের থেকে গেছে। সেটা মিলিয়ে পড়ার সময়, থামার সময় নয়।")),
                Option(Txt("-laqī", "-লাক্বী"), Txt("This makes the kasrah longer. No yā follows it, so nothing is stretched.", "এতে যের দীর্ঘ হয়েছে। পরে ইয়া নেই, তাই টান হয় না।")),
                Option(Txt("-laq, with a bounce", "-লাক্ব্, কলকলাহসহ"), Txt("Right. The kasrah drops and qāf bounces.", "ঠিক। যের বাদ যায়, ক্বাফে কলকলাহ হয়।")),
            ),
            2,
            arabic = "ٱلْفَلَقِ",
        ),
        Build(
            Txt("Put the verse in order.", "আয়াতটি সাজান।"),
            listOf("قُلْ", "أَعُوذُ", "بِرَبِّ", "ٱلْفَلَقِ"),
            Txt("Say, I seek refuge, in the Lord, of daybreak.", "বলুন, আমি আশ্রয় চাই, প্রতিপালকের কাছে, ভোরের।"),
        ),
        Listen(
            listOf(
                Example("ٱلنَّاسِ", Txt("an-nāsi", "আন্-নাসি"), word = "114:1:4"),
                Example("ٱلْفَلَقِ", Txt("al-falaqi", "আল-ফালাক্বি"), word = "113:1:4"),
                Example("خَلَقَ", Txt("khalaqa", "খালাক্বা"), word = "113:2:4"),
            ),
            1,
            Txt("You hear a clear lām, then fa-la-qi.", "প্রথমে স্পষ্ট লাম, তারপর ফা-লা-ক্বি শোনা যায়।"),
        ),
        Speak("بِرَبِّ", Txt("Close your lips on the first b. Open them on bi.", "প্রথম বা-তে ঠোঁট বন্ধ করুন। বি বলে খুলুন।"), "113:1:3", listOf(Span("بِّ", Hue.SHADDA))),
        Speak("بِرَبِّ ٱلْفَلَقِ", Txt("Join the two words in one breath.", "দুটি শব্দ এক শ্বাসে মেলান।"), spans = listOf(Span("ٱ", Hue.SILENT))),
        Speak("قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", Txt("Read the whole verse slowly. Stop with a bounce.", "পুরো আয়াত ধীরে পড়ুন। শেষে কলকলাহ করে থামুন।"), spans = listOf(Span("قِ", Hue.QALQALAH))),
    ),
)

private val fatihahOne = Lesson(
    "reading-2",
    Txt("Al-Fātiḥah, verses 1–4", "সূরা ফাতিহা, আয়াত ১–৪"),
    Txt("Join al- smoothly and stop on -īn and -īm.", "আল মসৃণভাবে মেলান, আর -ঈন ও -ঈম শেষে থামুন।"),
    listOf(
        Teach(
            Txt("The silent lām", "অনুচ্চারিত লাম"),
            Txt("Before r, the lām of al- is silent. When you join, the alif is silent too. Go straight to the doubled r.", "রা-এর আগে আল-এর লাম পড়া হয় না। মিলিয়ে পড়লে আলিফও না। সরাসরি দ্বিগুণ রা পড়ুন।"),
            arabic = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            spans = listOf(Span("ٱل", Hue.SILENT, 1), Span("ٱل", Hue.SILENT, 2)),
        ),
        Teach(
            Txt("A light Allah", "চিকন আল্লাহ"),
            Txt("An i sound comes just before the name Allah here. So its lām is light.", "এখানে আল্লাহ নামের ঠিক আগে যের আছে। তাই লাম চিকন।"),
            arabic = "بِسْمِ ٱللَّهِ",
            spans = listOf(Span("مِ", Hue.KASRA), Span("للَّهِ", Hue.LIGHT)),
        ),
        Tap(
            Txt("Before you read, tap the two doubled letters.", "পড়ার আগে দ্বিগুণ হরফ দুটিতে চাপুন।"),
            "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
            listOf(Span("لَّ", Hue.SHADDA), Span("بِّ", Hue.SHADDA)),
            Txt("Say lil-lāhi, then rab-bi. Do not rush a doubled letter.", "পড়ুন লিল্-লাহি, তারপর রব্-বি। দ্বিগুণ হরফে তাড়াহুড়া করবেন না।"),
        ),
        Build(
            Txt("Put verse 2 in order.", "২ নম্বর আয়াতটি সাজান।"),
            listOf("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ"),
            Txt("All praise, is for Allah, Lord, of the worlds.", "সব প্রশংসা, আল্লাহর জন্য, প্রতিপালক, জগৎসমূহের।"),
        ),
        Teach(
            Txt("Stopping after a long vowel", "দীর্ঘ স্বরের পরে থামা"),
            Txt("Drop the last vowel and stop on n. The ī before it may be 2, 4 or 6 counts. Pick one length and keep it.", "শেষের স্বর বাদ দিয়ে নূনে থামুন। আগের ঈ ২, ৪ বা ৬ হরকত হতে পারে। একটি মাপ বেছে সেটাই রাখুন।"),
            arabic = "ٱلْعَٰلَمِينَ",
            spans = listOf(Span("مِي", Hue.MADD_2)),
            word = "1:2:4",
        ),
        Choose(
            Txt("You stop on this word. How does it end?", "এই শব্দে থামলেন। শেষটা কেমন হবে?"),
            listOf(
                Option(Txt("-mīna", "-মীনা"), Txt("This keeps the last fatḥah. Say it only when you join.", "এতে শেষের যবর রয়ে গেছে। এটি শুধু মিলিয়ে পড়ার সময়।")),
                Option(Txt("-mīn", "-মীন্"), Txt("Right. The fatḥah drops, and the n stays.", "ঠিক। যবর বাদ যায়, নূন থাকে।")),
                Option(Txt("-mī", "-মী"), Txt("This drops the whole n. Only its vowel should go.", "এতে পুরো নূন বাদ গেছে। শুধু তার স্বর বাদ যাবে।")),
            ),
            1,
            arabic = "ٱلْعَٰلَمِينَ",
        ),
        Choose(
            Txt("How do you join these two words?", "এই দুটি শব্দ কীভাবে মেলাবেন?"),
            listOf(
                Option(Txt("yawmi al-dīn", "ইয়াওমি আল্-দীন"), Txt("This starts again on the alif. The alif is silent in a join.", "এতে আলিফ থেকে আবার শুরু হয়েছে। মিলিয়ে পড়লে আলিফ উচ্চারণ হয় না।")),
                Option(Txt("yawmil-dīn", "ইয়াওমিল্-দীন"), Txt("This sounds the lām. Dāl is a sun letter, so the lām is silent.", "এতে লাম শোনা যাচ্ছে। দাল সূর্য হরফ, তাই লাম পড়া হয় না।")),
                Option(Txt("yawmid-dīn", "ইয়াওমিদ্-দীন"), Txt("Right. The mi goes straight into the doubled d.", "ঠিক। মি সরাসরি দ্বিগুণ দালে যায়।")),
            ),
            2,
            arabic = "يَوْمِ ٱلدِّينِ",
            spans = listOf(Span("ٱل", Hue.SILENT), Span("دِّ", Hue.SHADDA)),
        ),
        Listen(
            listOf(
                Example("مَٰلِكِ", Txt("māliki: long first beat", "মা-লিকি: প্রথম ভাগ দীর্ঘ"), listOf(Span("مَٰ", Hue.MADD_2)), "1:4:1"),
                Example("مَلِكِ", Txt("maliki: short first beat", "মালিকি: প্রথম ভাগ ছোট"), listOf(Span("مَ", Hue.FATHA)), "114:2:1"),
                Example("ٱلْمَلِكِ", Txt("al-maliki: starts with al-", "আল-মালিকি: শুরুতে আল"), word = "12:72:4"),
            ),
            0,
            Txt("The small upright alif makes the first beat two counts long.", "ছোট খাড়া আলিফের জন্য প্রথম ভাগ দুই হরকত দীর্ঘ।"),
        ),
        Speak("ٱلرَّحْمَٰنِ", Txt("Start with ar-, then ḥ from the middle of the throat.", "আর্ দিয়ে শুরু করুন, তারপর গলার মাঝ থেকে হা।"), "1:3:1", listOf(Span("رَّ", Hue.SHADDA), Span("مَٰ", Hue.MADD_2))),
        Speak("رَبِّ ٱلْعَٰلَمِينَ", Txt("Join: rabbil-ʿālamīn. Stop on n.", "মিলিয়ে পড়ুন: রব্বিল-আলামীন। নূনে থামুন।"), spans = listOf(Span("ٱ", Hue.SILENT))),
        Speak("مَٰلِكِ يَوْمِ ٱلدِّينِ", Txt("Stretch mā. Then join yawmid-dīn.", "মা টানুন। তারপর ইয়াওমিদ্-দীন মেলান।"), spans = listOf(Span("مَٰ", Hue.MADD_2), Span("ٱل", Hue.SILENT))),
    ),
)

private val fatihahTwo = Lesson(
    "reading-3",
    Txt("Al-Fātiḥah, verses 5–7", "সূরা ফাতিহা, আয়াত ৫–৭"),
    Txt("Read the heavy letters and the 6-count stretch.", "মোটা হরফ ও ৬ হরকতের মাদ পড়ুন।"),
    listOf(
        Tap(
            Txt("One doubled letter comes twice. Tap both.", "একটি দ্বিগুণ হরফ দুবার আছে। দুটিতেই চাপুন।"),
            "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
            listOf(Span("يَّ", Hue.SHADDA), Span("يَّ", Hue.SHADDA, 1)),
            Txt("Say iy-yāka each time. The doubled y must be heard.", "প্রতিবার ইয়্-ইয়াকা পড়ুন। দ্বিগুণ ইয়া যেন শোনা যায়।"),
        ),
        Teach(
            Txt("A long vowel gets short", "দীর্ঘ স্বর ছোট হয়"),
            Txt("The ā of nā is long on its own. When al- follows, it loses its stretch. Say ihdinaṣ-ṣirāṭa.", "একা পড়লে না-এর আ দীর্ঘ। পরে আল এলে টান থাকে না। পড়ুন ইহ্দিনাস্-সিরাতা।"),
            arabic = "ٱهْدِنَا ٱلصِّرَٰطَ",
            spans = listOf(Span("ا", Hue.SILENT), Span("ٱل", Hue.SILENT), Span("صِّ", Hue.SHADDA)),
        ),
        Choose(
            Txt("What happens to نَا at this join?", "এই জোড়ায় نَا-এর কী হয়?"),
            listOf(
                Option(Txt("It is stretched for 2 counts.", "২ হরকত টানা হয়।"), Txt("That is only when you stop on the word. Here a silent alif and a doubled letter follow.", "সেটা শুধু ওই শব্দে থামলে। এখানে পরে দ্বিগুণ হরফ আছে।")),
                Option(Txt("It becomes a short na.", "ছোট না হয়ে যায়।"), Txt("Right. The short na links to the doubled ṣād.", "ঠিক। ছোট না দ্বিগুণ সোয়াদের সঙ্গে জোড়ে।")),
                Option(Txt("The whole نَا drops.", "পুরো نَا বাদ যায়।"), Txt("Only the stretch goes. The n and its short a must be heard.", "শুধু টান বাদ যায়। নূন ও তার যবর শোনা যাবে।")),
            ),
            1,
            arabic = "ٱهْدِنَا ٱلصِّرَٰطَ",
        ),
        Teach(
            Txt("Keep it heavy", "মোটা রাখুন"),
            Txt("Lift the back of the tongue for ṣād and ṭā. The r with an a sound is heavy too.", "সোয়াদ ও ত্বোয়ায় জিহ্বার পেছন দিক তুলুন। যবরওয়ালা রা-ও মোটা।"),
            arabic = "ٱلصِّرَٰطَ",
            spans = listOf(Span("صِّ", Hue.HEAVY), Span("رَٰ", Hue.HEAVY), Span("طَ", Hue.HEAVY)),
            word = "1:6:2",
        ),
        Listen(
            listOf(
                Example("ٱلصِّرَٰطَ", Txt("aṣ-ṣirāṭa: doubled ṣ", "আস্-সিরাতা: সোয়াদ দ্বিগুণ"), word = "1:6:2"),
                Example("صِرَٰطٍ", Txt("ṣirāṭin: ends in -in", "সিরাতিন্: শেষে ইন্"), word = "36:4:2"),
                Example("صِرَٰطَ", Txt("ṣirāṭa: single ṣ, ends in a", "সিরাতা: এক সোয়াদ, শেষে আ"), word = "1:7:1"),
            ),
            2,
            Txt("There is no al- at the start, and it ends with a short a.", "শুরুতে আল নেই, শেষে ছোট আ।"),
        ),
        Teach(
            Txt("A clear n", "স্পষ্ট নূন"),
            Txt("ʿAyn is a throat letter. So the n before it is clear and quick.", "আইন গলার হরফ। তাই আগের নূন স্পষ্ট ও দ্রুত।"),
            arabic = "أَنْعَمْتَ",
            spans = listOf(Span("نْ", Hue.IZHAR)),
            word = "1:7:3",
        ),
        Teach(
            Txt("The longest stretch", "সবচেয়ে লম্বা মাদ"),
            Txt("The long ā meets a doubled lām. Hold it for 6 counts. Then press into the double l.", "দীর্ঘ আ-এর পরেই দ্বিগুণ লাম। ৬ হরকত টানুন। তারপর দ্বিগুণ লামে যান।"),
            arabic = "ٱلضَّآلِّينَ",
            spans = listOf(Span("ضَّآ", Hue.MADD_6), Span("لِّ", Hue.SHADDA)),
            word = "1:7:9",
        ),
        Choose(
            Txt("Why is this ā 6 counts?", "এই আ ৬ হরকত কেন?"),
            listOf(
                Option(Txt("A doubled letter follows it in the same word.", "একই শব্দে পরে দ্বিগুণ হরফ আছে।"), Txt("Right. That always gives 6 counts.", "ঠিক। এতে সব সময় ৬ হরকত হয়।")),
                Option(Txt("A hamzah follows it.", "পরে হামযা আছে।"), Txt("A hamzah would give 4–5 counts. The next letter here is lām.", "হামযা থাকলে ৪–৫ হরকত হতো। এখানে পরের হরফ লাম।")),
                Option(Txt("It is the last word of the verse.", "এটি আয়াতের শেষ শব্দ।"), Txt("The stop affects the ī near the end. It does not affect this ā.", "থামার প্রভাব শেষের ঈ-তে পড়ে, এই আ-তে নয়।")),
            ),
            0,
            arabic = "ٱلضَّآلِّينَ",
            word = "1:7:9",
        ),
        Build(
            Txt("Put the end of verse 7 in order.", "৭ নম্বর আয়াতের শেষ অংশ সাজান।"),
            listOf("غَيْرِ", "ٱلْمَغْضُوبِ", "عَلَيْهِمْ", "وَلَا", "ٱلضَّآلِّينَ"),
            Txt("Not of those who earned anger, and not of those who went astray.", "তাদের পথ নয় যাদের ওপর গজব এসেছে, আর পথভ্রষ্টদেরও নয়।"),
        ),
        Speak("ٱلْمَغْضُوبِ", Txt("Keep gh and ḍ heavy. Do not bounce the gh.", "গাইন ও দোয়াদ মোটা রাখুন। গাইনে কলকলাহ করবেন না।"), "1:7:6", listOf(Span("غْ", Hue.HEAVY), Span("ضُ", Hue.HEAVY))),
        Speak("ٱلضَّآلِّينَ", Txt("Count six on your fingers during the ā.", "আ টানার সময় আঙুলে ছয় গুনুন।"), "1:7:9", listOf(Span("ضَّآ", Hue.MADD_6))),
        Speak("ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", Txt("Say ihdinaṣ-ṣirāṭal-mustaqīm.", "পড়ুন ইহ্দিনাস্-সিরাতাল-মুস্তাক্বীম।")),
        Speak("غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ", Txt("At the last join, lā becomes short: walaḍ-ḍāllīn.", "শেষ জোড়ায় লা ছোট হয়: ওয়ালাদ্-দাল্লীন।"), spans = listOf(Span("ضَّآ", Hue.MADD_6))),
    ),
)

private val ikhlas = Lesson(
    "reading-4",
    Txt("Al-Ikhlāṣ", "সূরা ইখলাস"),
    Txt("End each verse with a bounce on dāl.", "প্রতি আয়াতের শেষে দালে কলকলাহ করুন।"),
    listOf(
        Teach(
            Txt("A heavy Allah", "মোটা আল্লাহ"),
            Txt("Huwa ends in a. After an a sound, the lām of Allah is heavy. Join: huwallāhu.", "হুয়া-র শেষে যবর। যবরের পরে আল্লাহ নামের লাম মোটা। মিলিয়ে পড়ুন: হুয়াল্লাহু।"),
            arabic = "هُوَ ٱللَّهُ",
            spans = listOf(Span("وَ", Hue.FATHA), Span("ٱ", Hue.SILENT), Span("للَّهُ", Hue.HEAVY)),
        ),
        Teach(
            Txt("Stopping on tanwīn", "তানবীনে থামা"),
            Txt("At a stop, drop the whole -un. Dāl is left bare, so it bounces.", "থামলে পুরো উন্ বাদ দিন। দাল স্বরহীন হয়, তাই কলকলাহ হয়।"),
            arabic = "أَحَدٌ",
            spans = listOf(Span("دٌ", Hue.QALQALAH)),
            word = "112:1:4",
        ),
        Choose(
            Txt("You stop at the end of verse 1. What do you say?", "১ নম্বর আয়াতের শেষে থামলেন। কী পড়বেন?"),
            listOf(
                Option(Txt("aḥadun", "আহাদুন্"), Txt("This keeps the tanwīn. It is only for joining.", "এতে তানবীন রয়ে গেছে। এটি শুধু মিলিয়ে পড়ার সময়।")),
                Option(Txt("aḥad, with a bounce", "আহাদ্, কলকলাহসহ"), Txt("Right. The tanwīn goes and dāl bounces.", "ঠিক। তানবীন বাদ যায়, দালে কলকলাহ হয়।")),
                Option(Txt("aḥada", "আহাদা"), Txt("This adds a new vowel. A bounce is an echo, not an a sound.", "এতে নতুন স্বর যোগ হয়েছে। কলকলাহ প্রতিধ্বনি, আ ধ্বনি নয়।")),
            ),
            1,
            arabic = "قُلْ هُوَ ٱللَّهُ أَحَدٌ",
        ),
        Tap(
            Txt("Tap the two letters that bounce.", "যে দুটি হরফে কলকলাহ হবে সেগুলোতে চাপুন।"),
            "لَمْ يَلِدْ وَلَمْ يُولَدْ",
            listOf(Span("دْ", Hue.QALQALAH), Span("دْ", Hue.QALQALAH, 1)),
            Txt("Both dāls have sukūn. The mīms have sukūn too, but m never bounces.", "দুটি দালেই সুকূন। মীমেও সুকূন আছে, কিন্তু মীমে কলকলাহ হয় না।"),
        ),
        Speak("يَلِدْ", Txt("Two short beats, then a light echo.", "দুটি ছোট ভাগ, তারপর হালকা প্রতিধ্বনি।"), "112:3:2", listOf(Span("دْ", Hue.QALQALAH))),
        Speak("يُولَدْ", Txt("Stretch yū for 2 counts. Then bounce dāl.", "ইয়ূ ২ হরকত টানুন। তারপর দালে কলকলাহ।"), "112:3:4", listOf(Span("يُو", Hue.MADD_2), Span("دْ", Hue.QALQALAH))),
        Teach(
            Txt("The n melts away", "নূন মিশে যায়"),
            Txt("An n without a vowel meets lām. The n turns into l. There is no ghunnah.", "স্বরহীন নূনের পরে লাম। নূন লাম হয়ে যায়। গুন্নাহ হয় না।"),
            arabic = "يَكُن لَّهُۥ",
            spans = listOf(Span("ن", Hue.IDGHAM), Span("لَّ", Hue.IDGHAM)),
        ),
        Choose(
            Txt("How do these two words sound together?", "শব্দ দুটি একসঙ্গে কেমন শোনায়?"),
            listOf(
                Option(Txt("yakul-lahū", "ইয়াকুল্-লাহূ"), Txt("Right. You hear a double l and no n.", "ঠিক। দ্বিগুণ লাম শোনা যায়, নূন নয়।")),
                Option(Txt("yakun-lahū", "ইয়াকুন্-লাহূ"), Txt("This keeps a clear n. That happens only before throat letters.", "এতে নূন স্পষ্ট। সেটা শুধু গলার হরফের আগে হয়।")),
                Option(Txt("yakum-lahū", "ইয়াকুম্-লাহূ"), Txt("This changes n to m. That happens only before bā.", "এতে নূন মীম হয়েছে। সেটা শুধু বা-এর আগে হয়।")),
            ),
            0,
            arabic = "يَكُن لَّهُۥ",
        ),
        Teach(
            Txt("Clear again", "আবার স্পষ্ট"),
            Txt("The next word starts with hamzah, a throat letter. So the tanwīn n is clear: kufuwan aḥad.", "পরের শব্দ হামযা দিয়ে শুরু, যা গলার হরফ। তাই তানবীনের নূন স্পষ্ট: কুফুওয়ান্ আহাদ।"),
            arabic = "كُفُوًا",
            spans = listOf(Span("وًا", Hue.IZHAR)),
            word = "112:4:4",
        ),
        Build(
            Txt("Put verse 1 in order.", "১ নম্বর আয়াতটি সাজান।"),
            listOf("قُلْ", "هُوَ", "ٱللَّهُ", "أَحَدٌ"),
            Txt("Say, He is, Allah, One.", "বলুন, তিনি, আল্লাহ, এক।"),
        ),
        Listen(
            listOf(
                Example("أَحَدٌ", Txt("aḥadun", "আহাদুন্"), word = "112:1:4"),
                Example("كُفُوًا", Txt("kufuwan", "কুফুওয়ান্"), word = "112:4:4"),
                Example("ٱلصَّمَدُ", Txt("aṣ-ṣamadu", "আস্-সামাদু"), word = "112:2:2"),
            ),
            2,
            Txt("You hear a heavy double ṣād at the start.", "শুরুতে মোটা দ্বিগুণ সোয়াদ শোনা যায়।"),
        ),
        Speak("قُلْ هُوَ ٱللَّهُ أَحَدٌ", Txt("Join huwallāhu. Stop with a bounce.", "হুয়াল্লাহু মেলান। কলকলাহ করে থামুন।"), spans = listOf(Span("للَّهُ", Hue.HEAVY), Span("دٌ", Hue.QALQALAH))),
        Speak("ٱللَّهُ ٱلصَّمَدُ", Txt("Join allāhuṣ-ṣamad. Stop with a bounce.", "আল্লাহুস্-সামাদ মেলান। কলকলাহ করে থামুন।"), spans = listOf(Span("صَّ", Hue.HEAVY), Span("دُ", Hue.QALQALAH))),
        Speak("وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدُۢ", Txt("Stop on aḥad with a bounce. The tiny mīm matters only if you read on.", "আহাদ্ পড়ে কলকলাহ করে থামুন। ছোট মীমটি শুধু না থেমে এগোলে লাগে।"), spans = listOf(Span("ن", Hue.IDGHAM), Span("وًا", Hue.IZHAR))),
    ),
)

private val falaq = Lesson(
    "reading-5",
    Txt("Al-Falaq", "সূরা ফালাক"),
    Txt("Hide the n in min sharri and bounce at each stop.", "মিন শাররি-তে নূন আড়াল করুন, প্রতি থামায় কলকলাহ করুন।"),
    listOf(
        Teach(
            Txt("One phrase, four verses", "এক কথা, চার আয়াতে"),
            Txt("This phrase is in verses 2, 3, 4 and 5. Hide the n before shīn. Hold the nose sound for 2 counts.", "এই কথাটি ২, ৩, ৪ ও ৫ নম্বর আয়াতে আছে। শীনের আগে নূন আড়াল করুন। ২ হরকত গুন্নাহ করুন।"),
            arabic = "مِن شَرِّ",
            spans = listOf(Span("ن", Hue.IKHFA), Span("رِّ", Hue.SHADDA)),
        ),
        Speak("مِن شَرِّ", Txt("Do not press the tongue for n. Get ready for sh.", "নূনের জন্য জিহ্বা চেপে ধরবেন না। শীনের জন্য তৈরি হোন।"), spans = listOf(Span("ن", Hue.IKHFA))),
        Tap(
            Txt("Two places here have an n sound. Tap both.", "এখানে দুই জায়গায় নূনের ধ্বনি আছে। দুটিতেই চাপুন।"),
            "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ",
            listOf(Span("ن", Hue.IKHFA), Span("قٍ", Hue.IZHAR)),
            Txt("The first n is hidden before shīn. The tanwīn n is clear before hamzah.", "প্রথম নূন শীনের আগে আড়াল হয়। তানবীনের নূন হামযার আগে স্পষ্ট।"),
        ),
        Choose(
            Txt("How do you join these two words?", "এই দুটি শব্দ কীভাবে মেলাবেন?"),
            listOf(
                Option(Txt("ghāsiq idhā, dropping -in", "গাসিক্ব ইযা, ইন্ বাদ দিয়ে"), Txt("Tanwīn drops only when you stop. Here you keep going.", "তানবীন শুধু থামলে বাদ যায়। এখানে আপনি এগোচ্ছেন।")),
                Option(Txt("ghāsiqin idhā, clear n", "গাসিক্বিন্ ইযা, স্পষ্ট নূন"), Txt("Right. Hamzah is a throat letter, so the n is clear.", "ঠিক। হামযা গলার হরফ, তাই নূন স্পষ্ট।")),
                Option(Txt("ghāsiqin idhā, long nose sound", "গাসিক্বিন্ ইযা, লম্বা গুন্নাহ"), Txt("A long nose sound is for hiding or merging. Hamzah calls for a quick, clear n.", "লম্বা গুন্নাহ ইখফা বা ইদগামে হয়। হামযার আগে নূন দ্রুত ও স্পষ্ট।")),
            ),
            1,
            arabic = "غَاسِقٍ إِذَا",
            spans = listOf(Span("قٍ", Hue.IZHAR)),
        ),
        Teach(
            Txt("Take the long word in steps", "লম্বা শব্দ ধাপে ধাপে"),
            Txt("Say an-naf-fā-thā-ti. Hold the double n. Then stretch fā and thā for 2 counts each.", "পড়ুন আন্-নাফ্-ফা-ছা-তি। দ্বিগুণ নূনে গুন্নাহ করুন। তারপর ফা ও ছা ২ হরকত করে টানুন।"),
            arabic = "ٱلنَّفَّٰثَٰتِ",
            spans = listOf(Span("نَّ", Hue.GHUNNAH), Span("فَّٰ", Hue.MADD_2), Span("ثَٰ", Hue.MADD_2)),
            word = "113:4:3",
        ),
        Speak("ٱلنَّفَّٰثَٰتِ", Txt("Go slowly. For th, put the tongue tip between the teeth.", "ধীরে পড়ুন। ছা পড়তে জিহ্বার ডগা দাঁতের মাঝে রাখুন।"), "113:4:3", listOf(Span("نَّ", Hue.GHUNNAH))),
        Build(
            Txt("Put verse 4 in order.", "৪ নম্বর আয়াতটি সাজান।"),
            listOf("وَمِن", "شَرِّ", "ٱلنَّفَّٰثَٰتِ", "فِي", "ٱلْعُقَدِ"),
            Txt("And from, the evil of, those who blow, on, knots.", "এবং থেকে, অনিষ্ট, ফুঁ দানকারীদের, মধ্যে, গিঁটের।"),
        ),
        Choose(
            Txt("How do you join these two words?", "এই দুটি শব্দ কীভাবে মেলাবেন?"),
            listOf(
                Option(Txt("fī al-ʿuqad", "ফী আল্-উক্বাদ"), Txt("This restarts on the alif. In a join the alif is silent.", "এতে আলিফ থেকে আবার শুরু হয়েছে। মিলিয়ে পড়লে আলিফ উচ্চারণ হয় না।")),
                Option(Txt("fiʿ-ʿuqad", "ফি‘-‘উক্বাদ"), Txt("This drops the lām. ʿAyn is a moon letter, so the lām is clear.", "এতে লাম বাদ গেছে। আইন চন্দ্র হরফ, তাই লাম স্পষ্ট।")),
                Option(Txt("fil-ʿuqad", "ফিল্-‘উক্বাদ"), Txt("Right. The long ī gets short, then you hear the lām.", "ঠিক। দীর্ঘ ঈ ছোট হয়, তারপর লাম শোনা যায়।")),
            ),
            2,
            arabic = "فِي ٱلْعُقَدِ",
            spans = listOf(Span("ي", Hue.SILENT), Span("ٱ", Hue.SILENT)),
        ),
        Teach(
            Txt("Every verse ends in a bounce", "প্রতি আয়াতের শেষে কলকলাহ"),
            Txt("The verses end in qāf, bā or dāl. All three bounce when you stop. Drop the last vowel first.", "আয়াতগুলো ক্বাফ, বা ও দালে শেষ হয়। থামলে তিনটিতেই কলকলাহ হয়। আগে শেষের স্বর বাদ দিন।"),
            examples = listOf(
                Example("خَلَقَ", Txt("Stop: khalaq", "থামলে: খালাক্ব্"), listOf(Span("قَ", Hue.QALQALAH)), "113:2:4"),
                Example("وَقَبَ", Txt("Stop: waqab", "থামলে: ওয়াক্বাব্"), listOf(Span("بَ", Hue.QALQALAH)), "113:3:5"),
                Example("حَسَدَ", Txt("Stop: ḥasad", "থামলে: হাসাদ্"), listOf(Span("دَ", Hue.QALQALAH)), "113:5:5"),
            ),
        ),
        Listen(
            listOf(
                Example("وَقَبَ", Txt("waqaba", "ওয়াক্বাবা"), word = "113:3:5"),
                Example("حَسَدَ", Txt("ḥasada", "হাসাদা"), word = "113:5:5"),
                Example("خَلَقَ", Txt("khalaqa", "খালাক্বা"), word = "113:2:4"),
            ),
            1,
            Txt("It starts with a breathy ḥā and has a light s in the middle.", "শুরুতে গলার মাঝের হা, মাঝে চিকন সীন।"),
        ),
        Speak("وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", Txt("Hidden n, clear n, then a bounce.", "আড়াল করা নূন, স্পষ্ট নূন, শেষে কলকলাহ।"), spans = listOf(Span("ن", Hue.IKHFA), Span("قٍ", Hue.IZHAR), Span("بَ", Hue.QALQALAH))),
        Speak("وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", Txt("It has the same pattern as verse 3. Try it without help.", "৩ নম্বর আয়াতের মতোই ধরন। সাহায্য ছাড়া পড়ুন।")),
    ),
)

private val nas = Lesson(
    "reading-6",
    Txt("An-Nās", "সূরা নাস"),
    Txt("Hold the ghunnah each time a doubled n comes.", "দ্বিগুণ নূন এলেই গুন্নাহ করুন।"),
    listOf(
        Teach(
            Txt("The word that repeats", "বারবার আসা শব্দ"),
            Txt("Five of the six verses end with this word. Hold the double n for 2 counts. Then stretch the ā.", "ছয় আয়াতের পাঁচটি এই শব্দে শেষ। দ্বিগুণ নূনে ২ হরকত গুন্নাহ করুন। তারপর আ টানুন।"),
            arabic = "ٱلنَّاسِ",
            spans = listOf(Span("نَّ", Hue.GHUNNAH), Span("ا", Hue.MADD_2)),
            word = "114:1:4",
        ),
        Tap(
            Txt("Tap both letters that need ghunnah.", "যে দুটি হরফে গুন্নাহ হবে সেগুলোতে চাপুন।"),
            "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ",
            listOf(Span("نَّ", Hue.GHUNNAH), Span("نَّ", Hue.GHUNNAH, 1)),
            Txt("Both have shaddah. The n in مِنَ has only a fatḥah, so it is quick.", "দুটিতেই শাদ্দা আছে। مِنَ-এর নূনে শুধু যবর, তাই দ্রুত পড়ুন।"),
        ),
        Teach(
            Txt("Short ma, then join", "ছোট মা, তারপর মেলান"),
            Txt("There is no small alif here, so ma is short. The ki goes straight into the double n. Say malikin-nās.", "এখানে খাড়া আলিফ নেই, তাই মা ছোট। কি সরাসরি দ্বিগুণ নূনে যায়। পড়ুন মালিকিন্-নাস।"),
            arabic = "مَلِكِ ٱلنَّاسِ",
            spans = listOf(Span("مَ", Hue.FATHA), Span("ٱل", Hue.SILENT), Span("نَّ", Hue.GHUNNAH)),
        ),
        Listen(
            listOf(
                Example("إِلَّا", Txt("illā: doubled l", "ইল্লা: দ্বিগুণ লাম"), word = "95:6:1"),
                Example("إِلَىٰ", Txt("ilā: ends in long ā", "ইলা: শেষে দীর্ঘ আ"), word = "96:8:2"),
                Example("إِلَٰهِ", Txt("ilāhi: ends in hi", "ইলাহি: শেষে হি"), word = "114:3:1"),
            ),
            2,
            Txt("After the long ā you hear a soft hi.", "দীর্ঘ আ-এর পরে নরম হি শোনা যায়।"),
        ),
        Teach(
            Txt("A whispering word", "ফিসফিস করা শব্দ"),
            Txt("Say al-was-wā-si. The first wa is short and the second wā is long. Keep both s sounds light.", "পড়ুন আল-ওয়াস্-ওয়া-সি। প্রথম ওয়া ছোট, দ্বিতীয়টি দীর্ঘ। দুটি সীনই চিকন রাখুন।"),
            arabic = "ٱلْوَسْوَاسِ",
            spans = listOf(Span("سْ", Hue.LIGHT), Span("وَا", Hue.MADD_2), Span("سِ", Hue.LIGHT)),
            word = "114:4:3",
        ),
        Speak("ٱلْوَسْوَاسِ", Txt("Close the first beat on s. Do not add a vowel to it.", "প্রথম ভাগ সীনে বন্ধ করুন। তাতে স্বর যোগ করবেন না।"), "114:4:3", listOf(Span("سْ", Hue.SUKUN))),
        Speak("يُوَسْوِسُ", Txt("Say yu-was-wi-su. Every vowel is short.", "পড়ুন ইউ-ওয়াস্-ওয়ি-সু। সব স্বর ছোট।"), "114:5:2", listOf(Span("سْ", Hue.SUKUN))),
        Choose(
            Txt("Does the ī of fī stay long here?", "এখানে ফী-এর ঈ কি দীর্ঘ থাকে?"),
            listOf(
                Option(Txt("Yes, 2 counts", "হ্যাঁ, ২ হরকত"), Txt("Right. The next letter has its own vowel, so nothing cuts the stretch.", "ঠিক। পরের হরফের নিজের স্বর আছে, তাই টান কাটে না।")),
                Option(Txt("No, it gets short", "না, ছোট হয়"), Txt("That happens before al-, as in fil-ʿuqad. There is no al- here.", "সেটা আল-এর আগে হয়, যেমন ফিল্-‘উক্বাদ। এখানে আল নেই।")),
                Option(Txt("Yes, 4–5 counts", "হ্যাঁ, ৪–৫ হরকত"), Txt("That needs a hamzah next. The next letter here is ṣād.", "সেজন্য পরে হামযা লাগে। এখানে পরের হরফ সোয়াদ।")),
            ),
            0,
            arabic = "فِي صُدُورِ",
            spans = listOf(Span("فِي", Hue.FOCUS)),
        ),
        Build(
            Txt("Put verse 5 in order.", "৫ নম্বর আয়াতটি সাজান।"),
            listOf("ٱلَّذِي", "يُوَسْوِسُ", "فِي", "صُدُورِ", "ٱلنَّاسِ"),
            Txt("The one who, whispers, in, the hearts of, people.", "যে, কুমন্ত্রণা দেয়, মধ্যে, অন্তরের, মানুষের।"),
        ),
        Choose(
            Txt("You stop on this word. How does it end?", "এই শব্দে থামলেন। শেষটা কেমন হবে?"),
            listOf(
                Option(Txt("-nnāsi", "-ন্নাসি"), Txt("This keeps the kasrah. Drop it when you stop.", "এতে যের রয়ে গেছে। থামলে এটি বাদ দিন।")),
                Option(Txt("-nnās, with a bounce", "-ন্নাস্, কলকলাহসহ"), Txt("The vowel is dropped correctly, but sīn never bounces.", "স্বর ঠিকই বাদ গেছে, কিন্তু সীনে কলকলাহ হয় না।")),
                Option(Txt("-nnās, with a soft s", "-ন্নাস্, নরম সীনে"), Txt("Right. End on a plain, light s.", "ঠিক। সাধারণ চিকন সীনে শেষ করুন।")),
            ),
            2,
            arabic = "ٱلْخَنَّاسِ",
            word = "114:4:4",
        ),
        Speak("مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ", Txt("Hide the first n. Hold the double n near the end.", "প্রথম নূন আড়াল করুন। শেষের দ্বিগুণ নূনে গুন্নাহ করুন।"), spans = listOf(Span("ن", Hue.IKHFA), Span("نَّ", Hue.GHUNNAH))),
        Speak("مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ", Txt("Quick na, then two long nose sounds.", "দ্রুত না, তারপর দুটি লম্বা গুন্নাহ।"), spans = listOf(Span("نَّ", Hue.GHUNNAH), Span("نَّ", Hue.GHUNNAH, 1))),
    ),
)

private val kawtharAsr = Lesson(
    "reading-7",
    Txt("Al-Kawthar and al-ʿAṣr", "সূরা কাউসার ও সূরা আসর"),
    Txt("Stretch before hamzah and stop on two closed letters.", "হামযার আগে টানুন, পরপর দুই সাকিন হরফে থামুন।"),
    listOf(
        Teach(
            Txt("Two holds in one word", "এক শব্দে দুবার ধরে রাখা"),
            Txt("Hold the double n for 2 counts. The next word starts with hamzah, so stretch ā for 4–5 counts.", "দ্বিগুণ নূনে ২ হরকত গুন্নাহ করুন। পরের শব্দ হামযা দিয়ে শুরু, তাই আ ৪–৫ হরকত টানুন।"),
            arabic = "إِنَّآ",
            spans = listOf(Span("نَّ", Hue.GHUNNAH), Span("آ", Hue.MADD_LONG)),
            word = "108:1:1",
        ),
        Speak("إِنَّآ أَعْطَيْنَٰكَ ٱلْكَوْثَرَ", Txt("Make the first ā longer than the ā in -nāka.", "প্রথম আ -নাকা-র আ থেকে বেশি টানুন।"), spans = listOf(Span("آ", Hue.MADD_LONG), Span("نَٰ", Hue.MADD_2))),
        Teach(
            Txt("Clear n before ḥā", "হা-এর আগে স্পষ্ট নূন"),
            Txt("Ḥā is a throat letter. Say the n clearly. There is no long nose sound.", "হা গলার হরফ। নূন স্পষ্ট পড়ুন। লম্বা গুন্নাহ নেই।"),
            arabic = "وَٱنْحَرْ",
            spans = listOf(Span("نْ", Hue.IZHAR)),
            word = "108:2:3",
        ),
        Tap(
            Txt("Tap the ghunnah and the bounce.", "গুন্নাহ ও কলকলাহর হরফে চাপুন।"),
            "إِنَّ شَانِئَكَ هُوَ ٱلْأَبْتَرُ",
            listOf(Span("نَّ", Hue.GHUNNAH), Span("بْ", Hue.QALQALAH)),
            Txt("The n is doubled. The bā has sukūn in the middle of the word, so its bounce is light.", "নূন দ্বিগুণ। শব্দের মাঝে বা-তে সুকূন, তাই হালকা কলকলাহ।"),
        ),
        Teach(
            Txt("Stop on two closed letters", "পরপর দুই সাকিনে থামা"),
            Txt("Drop the last i. Now ṣ and r are both without a vowel. Say wal-ʿaṣr, not ʿaṣar.", "শেষের যের বাদ দিন। এখন সোয়াদ ও রা দুটিই স্বরহীন। পড়ুন ওয়াল্-‘আস্র্, আসার নয়।"),
            arabic = "وَٱلْعَصْرِ",
            spans = listOf(Span("صْ", Hue.HEAVY), Span("رِ", Hue.FOCUS)),
            word = "103:1:1",
        ),
        Choose(
            Txt("You stop on this word. What do you say?", "এই শব্দে থামলেন। কী পড়বেন?"),
            listOf(
                Option(Txt("khusrin", "খুসরিন্"), Txt("This keeps the tanwīn. Tanwīn is not read at a stop.", "এতে তানবীন রয়ে গেছে। থামলে দুই যের পড়া হয় না।")),
                Option(Txt("khusr", "খুস্র্"), Txt("Right. The -in drops, and s and r close together.", "ঠিক। ইন্ বাদ যায়, সীন ও রা একসঙ্গে বন্ধ হয়।")),
                Option(Txt("khusur", "খুসুর্"), Txt("This adds a vowel after s. The sīn has sukūn.", "এতে সীনের পরে স্বর যোগ হয়েছে। সীনে সুকূন আছে।")),
            ),
            1,
            arabic = "خُسْرٍ",
            word = "103:2:4",
        ),
        Speak("إِنَّ ٱلْإِنسَٰنَ لَفِي خُسْرٍ", Txt("Hold the double n. Hide the n before sīn. Stop on khusr.", "দ্বিগুণ নূনে গুন্নাহ করুন। সীনের আগে নূন আড়াল করুন। খুস্র্ পড়ে থামুন।"), spans = listOf(Span("نَّ", Hue.GHUNNAH), Span("ن", Hue.IKHFA, 1))),
        Teach(
            Txt("The silent last alif", "শেষের অনুচ্চারিত আলিফ"),
            Txt("The last alif is written but not read. End on the glide aw: wa-tawāṣaw.", "শেষের আলিফ লেখা হয়, পড়া হয় না। আও ধ্বনিতে শেষ করুন: ওয়াতাওয়াসাও।"),
            arabic = "وَتَوَاصَوْا",
            spans = listOf(Span("وَا", Hue.MADD_2), Span("صَوْ", Hue.HEAVY), Span("ا", Hue.SILENT, 1)),
            word = "103:3:6",
        ),
        Speak("وَتَوَاصَوْا", Txt("Say wa-ta-wā-ṣaw. Round your lips at the end.", "পড়ুন ওয়া-তা-ওয়া-সাও। শেষে ঠোঁট গোল করুন।"), "103:3:6", listOf(Span("ا", Hue.SILENT, 1))),
        Listen(
            listOf(
                Example("بِٱلصَّبْرِ", Txt("biṣ-ṣabri", "বিস্-সাবরি"), word = "103:3:9"),
                Example("بِٱلْحَقِّ", Txt("bil-ḥaqqi", "বিল্-হাক্ক্বি"), word = "103:3:7"),
                Example("وَٱلْعَصْرِ", Txt("wal-ʿaṣri", "ওয়াল্-‘আস্রি"), word = "103:1:1"),
            ),
            0,
            Txt("After bi you hear a heavy double ṣād. No lām is heard.", "বি-র পরে মোটা দ্বিগুণ সোয়াদ শোনা যায়। লাম শোনা যায় না।"),
        ),
        Build(
            Txt("Put the end of al-ʿAṣr in order. Truth comes first.", "সূরা আসরের শেষ অংশ সাজান। আগে সত্যের কথা।"),
            listOf("وَتَوَاصَوْا بِٱلْحَقِّ", "وَتَوَاصَوْا", "بِٱلصَّبْرِ"),
            Txt("They urge each other to truth, and they urge each other, to patience.", "তারা একে অন্যকে সত্যের উপদেশ দেয়, আর উপদেশ দেয়, ধৈর্যের।"),
        ),
        Speak("وَتَوَاصَوْا بِٱلْحَقِّ وَتَوَاصَوْا بِٱلصَّبْرِ", Txt("Read in one breath. At the stop, bā and r are both closed: ṣabr.", "এক শ্বাসে পড়ুন। থামলে বা ও রা দুটিই স্বরহীন: সাব্র্।"), spans = listOf(Span("بْ", Hue.QALQALAH))),
    ),
)

private val unseen = Lesson(
    "reading-8",
    Txt("Read an unseen verse", "অচেনা আয়াত নিজে পড়ুন"),
    Txt("Use the four moves with no help.", "সাহায্য ছাড়াই চার ধাপ কাজে লাগান।"),
    listOf(
        Teach(
            Txt("Your turn to lead", "এবার আপনি এগোন"),
            Txt("No colors this time. Find the marks, split, join, then stop. Try it quietly before you go on.", "এবার কোনো রং নেই। চিহ্ন খুঁজুন, ভাগ করুন, মেলান, থামুন। এগোনোর আগে মনে মনে পড়ুন।"),
            arabic = "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
        ),
        Tap(
            Txt("Tap the ghunnah. Then tap the ending that becomes a long ā when you stop.", "গুন্নাহর হরফে চাপুন। তারপর থামলে যে শেষ অংশ দীর্ঘ আ হয় সেটিতে চাপুন।"),
            "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
            listOf(Span("نَّ", Hue.GHUNNAH), Span("رًا", Hue.MADD_2)),
            Txt("The n is doubled. At a stop, -an with alif becomes ā.", "নূন দ্বিগুণ। থামলে আলিফসহ দুই যবর দীর্ঘ আ হয়।"),
        ),
        Choose(
            Txt("You stop on this word. What do you say?", "এই শব্দে থামলেন। কী পড়বেন?"),
            listOf(
                Option(Txt("yusrā", "ইউস্রা"), Txt("Right. The n drops and the ā is 2 counts.", "ঠিক। নূন বাদ যায়, আ ২ হরকত হয়।")),
                Option(Txt("yusr", "ইউস্র্"), Txt("That is the rule for -un and -in. The -an ending keeps a long ā.", "এটি দুই পেশ ও দুই যেরের নিয়ম। দুই যবরে দীর্ঘ আ থাকে।")),
                Option(Txt("yusran", "ইউস্রান্"), Txt("This keeps the n. You hear that n only when you join.", "এতে নূন রয়ে গেছে। মিলিয়ে পড়লেই শুধু নূন শোনা যায়।")),
            ),
            0,
            arabic = "يُسْرًا",
            word = "94:5:4",
        ),
        Speak("فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا", Txt("Read it now without a pause in the middle.", "এবার মাঝে না থেমে পড়ুন।")),
        Choose(
            Txt("You stop on this word. How does it end?", "এই শব্দে থামলেন। শেষটা কেমন হবে?"),
            listOf(
                Option(Txt("-ʿatu", "-‘আতু"), Txt("This is the joined ending. The ḍammah drops at a stop.", "এটি মিলিয়ে পড়ার রূপ। থামলে পেশ বাদ যায়।")),
                Option(Txt("-ʿat", "-‘আত্"), Txt("The vowel is gone, but round tā does not stay a t.", "স্বর বাদ গেছে, কিন্তু গোল তা ত থাকে না।")),
                Option(Txt("-ʿah", "-‘আহ্"), Txt("Right. Round tā becomes a soft h at a stop.", "ঠিক। থামলে গোল তা নরম হ হয়।")),
            ),
            2,
            arabic = "ٱلْقَارِعَةُ",
            spans = listOf(Span("ةُ", Hue.FOCUS)),
            word = "101:1:1",
        ),
        Tap(
            Txt("A new verse. Tap three places where a final m or n sound changes.", "নতুন আয়াত। যে তিন জায়গায় শব্দের শেষের মীম বা নূন বদলায় সেখানে চাপুন।"),
            "تَرْمِيهِم بِحِجَارَةٍ مِّن سِجِّيلٍ",
            listOf(Span("م", Hue.IKHFA, 1), Span("ةٍ", Hue.IDGHAM), Span("ن", Hue.IKHFA)),
            Txt("The m is hidden before bā. The tanwīn melts into mīm. The n is hidden before sīn. Each has ghunnah.", "বা-এর আগে মীম আড়াল হয়। তানবীন মীমে মিশে যায়। সীনের আগে নূন আড়াল হয়। তিনটিতেই গুন্নাহ।"),
        ),
        Choose(
            Txt("How do these two words sound together?", "শব্দ দুটি একসঙ্গে কেমন শোনায়?"),
            listOf(
                Option(Txt("bi-ḥijāratin min", "বিহিজারাতিন্ মিন্"), Txt("This keeps a clear n. Before mīm it must merge.", "এতে নূন স্পষ্ট রয়েছে। মীমের আগে এটি মিশে যায়।")),
                Option(Txt("bi-ḥijāratim-min", "বিহিজারাতিম্-মিন্"), Txt("Right. The n becomes m, held in the nose for 2 counts.", "ঠিক। নূন মীম হয়, ২ হরকত গুন্নাহসহ।")),
                Option(Txt("bi-ḥijārah min", "বিহিজারাহ্ মিন্"), Txt("The h sound is for stopping. Here you join, so keep the t.", "হ ধ্বনি থামার জন্য। এখানে মিলিয়ে পড়ছেন, তাই ত থাকবে।")),
            ),
            1,
            arabic = "بِحِجَارَةٍ مِّن",
        ),
        Build(
            Txt("Put the verse in order.", "আয়াতটি সাজান।"),
            listOf("تَرْمِيهِم", "بِحِجَارَةٍ", "مِّن", "سِجِّيلٍ"),
            Txt("Pelting them, with stones, of, baked clay.", "তাদের ওপর ছুড়ছিল, পাথর, থেকে, পোড়ামাটি।"),
        ),
        Listen(
            listOf(
                Example("سِجِّيلٍ", Txt("sijjīlin", "সিজ্জীলিন্"), word = "105:4:4"),
                Example("تَضْلِيلٍ", Txt("taḍlīlin", "তাদ্লীলিন্"), word = "105:2:5"),
                Example("أَبَابِيلَ", Txt("abābīla", "আবাবীলা"), word = "105:3:4"),
            ),
            1,
            Txt("You hear a heavy ḍād closing the first beat.", "প্রথম ভাগের শেষে মোটা দোয়াদ শোনা যায়।"),
        ),
        Speak("تَرْمِيهِم", Txt("Say tar-mī-him. Stretch mī for 2 counts.", "পড়ুন তার্-মী-হিম্। মী ২ হরকত টানুন।"), "105:4:1"),
        Speak("تَرْمِيهِم بِحِجَارَةٍ مِّن سِجِّيلٍ", Txt("Three nose sounds, one breath. Stop on sijjīl.", "তিনটি গুন্নাহ, এক শ্বাস। সিজ্জীল্ পড়ে থামুন।")),
        Speak("سَلَٰمٌ هِيَ حَتَّىٰ مَطْلَعِ ٱلْفَجْرِ", Txt("Read first. Then check: a clear n before hā, a bounce on ṭā and a bounce on jīm.", "আগে পড়ুন। তারপর মেলান: হা-এর আগে স্পষ্ট নূন, ত্বোয়া ও জীমে কলকলাহ।")),
        Speak("إِذَا جَآءَ نَصْرُ ٱللَّهِ وَٱلْفَتْحُ", Txt("Read first. Then check: a long ā before hamzah and a heavy Allah after u.", "আগে পড়ুন। তারপর মেলান: হামযার আগে লম্বা আ, পেশের পরে মোটা আল্লাহ।")),
    ),
)

val readingStage: Stage = Stage(
    "reading",
    Txt("Read the Quran", "কুরআন পড়ি"),
    Txt("Read short surahs verse by verse, then a verse you have not met.", "ছোট সূরা আয়াত ধরে পড়ুন, তারপর একটি অচেনা আয়াত।"),
    listOf(newVerse, fatihahOne, fatihahTwo, ikhlas, falaq, nas, kawtharAsr, unseen),
)
