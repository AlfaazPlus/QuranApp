package com.quranapp.android.learn.content

import com.quranapp.android.learn.Build
import com.quranapp.android.learn.Choose
import com.quranapp.android.learn.Example
import com.quranapp.android.learn.Hue
import com.quranapp.android.learn.Lesson
import com.quranapp.android.learn.Listen
import com.quranapp.android.learn.Match
import com.quranapp.android.learn.Option
import com.quranapp.android.learn.Place
import com.quranapp.android.learn.Span
import com.quranapp.android.learn.Speak
import com.quranapp.android.learn.Stage
import com.quranapp.android.learn.Step
import com.quranapp.android.learn.Tap
import com.quranapp.android.learn.Teach
import com.quranapp.android.learn.Txt

/** Everything the course says about one letter. [confusedWith] holds the other glyph and how to tell the two apart. */
data class LetterInfo(
    val glyph: String,
    val name: Txt,
    val sound: Txt,
    val mouth: Txt,
    val place: Place,
    val heavy: Boolean,
    val shape: Txt,
    val confusedWith: List<Pair<String, Txt>>,
    val example: Example,
)

/** A recorded Quran word. [focus] is the letter to color. */
private fun word(arabic: String, ref: String, en: String, bn: String, focus: String? = null) = Example(
    arabic = arabic,
    label = Txt(en, bn),
    spans = if (focus == null) emptyList() else listOf(Span(focus, Hue.FOCUS)),
    word = ref,
)

/** The 28 letters in alphabetical order, then hamzah. */
val letterTable: List<LetterInfo> = firstLetters() + middleLetters() + lastLetters()

private fun firstLetters() = listOf(
    LetterInfo(
        glyph = "ا",
        name = Txt("Alif", "আলিফ"),
        sound = Txt("A long “aa”, as in father. It stretches the short a before it.", "লম্বা আ। আগের হরফের যবরকে টেনে লম্বা করে।"),
        mouth = Txt("Open your mouth and let the voice flow. The tongue and lips touch nothing.", "মুখ খুলে স্বর বের হতে দিন। জিহ্বা বা ঠোঁট কোথাও লাগে না।"),
        place = Place.MOUTH_SPACE,
        heavy = false,
        shape = Txt("One straight upright line. It has no dot.", "একটি সোজা খাড়া দাগ। কোনো বিন্দু নেই।"),
        confusedWith = listOf(
            "ل" to Txt("Lām also stands tall, but it hooks at the bottom. Alif is straight all the way down.", "লামও লম্বা, তবে নিচে হুকের মতো বাঁকে। আলিফ নিচ পর্যন্ত সোজা।"),
            "ء" to Txt("Hamzah is a small sign with a short catch in the throat. Alif is a tall line with a long, open sound.", "হামযা ছোট চিহ্ন, পড়তে গলায় ছোট বাধা লাগে। আলিফ লম্বা দাগ, ধ্বনি খোলা ও টানা।"),
        ),
        example = word("قَالَ", "2:30:2", "qāla · he said", "ক্বালা · তিনি বললেন", "ا"),
    ),
    LetterInfo(
        glyph = "ب",
        name = Txt("Bā", "বা"),
        sound = Txt("b as in book.", "বাংলা ব।"),
        mouth = Txt("Press both lips together. Open them with your voice on.", "দুই ঠোঁট চেপে মেলান। স্বরসহ ঠোঁট খুলুন।"),
        place = Place.LIPS,
        heavy = false,
        shape = Txt("A shallow bowl with 1 dot below.", "অগভীর বাটি, নিচে ১ বিন্দু।"),
        confusedWith = listOf(
            "ت" to Txt("Tā has 2 dots above the bowl. Bā has 1 dot below it.", "তা-এর ওপরে ২ বিন্দু। বা-এর নিচে ১ বিন্দু।"),
            "ن" to Txt("Nūn has its 1 dot above, and its bowl is deeper. The dot of bā is below.", "নূনের ১ বিন্দু ওপরে, বাটিও গভীর। বা-এর বিন্দু নিচে।"),
            "ي" to Txt("When joined, yā has 2 dots below. Bā has only 1.", "যুক্ত হলে ইয়ার নিচে ২ বিন্দু। বা-এর নিচে মাত্র ১টি।"),
        ),
        example = word("بَيْنَ", "2:255:29", "bayna · between", "বাইনা · মাঝে", "ب"),
    ),
    LetterInfo(
        glyph = "ت",
        name = Txt("Tā", "তা"),
        sound = Txt("A soft t. The tongue sits closer to the teeth than in English “top”.", "বাংলা ত।"),
        mouth = Txt("Touch the tongue tip to the root of the upper front teeth. Let go with a small puff of air.", "জিহ্বার ডগা ওপরের সামনের দাঁতের গোড়ায় লাগান। হালকা বাতাস দিয়ে ছেড়ে দিন।"),
        place = Place.TONGUE_TIP_GUM,
        heavy = false,
        shape = Txt("A shallow bowl with 2 dots above.", "অগভীর বাটি, ওপরে ২ বিন্দু।"),
        confusedWith = listOf(
            "ث" to Txt("Thā has 3 dots above. Tā has 2.", "ছা-এর ওপরে ৩ বিন্দু। তা-এর ওপরে ২টি।"),
            "ب" to Txt("Bā has 1 dot below. The dots of tā are above.", "বা-এর নিচে ১ বিন্দু। তা-এর বিন্দু ওপরে।"),
            "ط" to Txt("Ṭā is heavy: the back of the tongue lifts. In tā the back of the tongue stays low.", "ত্বোয়া মোটা, জিহ্বার গোড়া ওপরে ওঠে। তা চিকন, জিহ্বার গোড়া নিচে থাকে।"),
        ),
        example = word("تِلْكَ", "12:1:2", "tilka · that", "তিলকা · ওগুলো", "ت"),
    ),
    LetterInfo(
        glyph = "ث",
        name = Txt("Thā", "ছা"),
        sound = Txt("th as in think.", "ইংরেজি think-এর th। বাংলায় এই ধ্বনি নেই। এটি ছ বা স নয়।"),
        mouth = Txt("Put the tongue tip on the edge of the upper front teeth. Blow air softly, with no voice.", "জিহ্বার ডগা ওপরের সামনের দাঁতের আগায় রাখুন। স্বর ছাড়া আস্তে বাতাস ছাড়ুন।"),
        place = Place.TONGUE_TIP_TEETH,
        heavy = false,
        shape = Txt("A shallow bowl with 3 dots above.", "অগভীর বাটি, ওপরে ৩ বিন্দু।"),
        confusedWith = listOf(
            "ت" to Txt("Tā has 2 dots above. Thā has 3.", "তা-এর ওপরে ২ বিন্দু। ছা-এর ওপরে ৩টি।"),
            "س" to Txt("Sīn whistles, with the tongue behind the teeth. Thā is soft, and the tongue tip touches the teeth.", "সীনে শিসের মতো আওয়াজ হয়, জিহ্বা দাঁতের পেছনে থাকে। ছা নরম, জিহ্বার ডগা দাঁতের আগায় লাগে।"),
        ),
        example = word("ثَمُودُ", "91:11:2", "thamūdu · the people of Thamud", "ছামূদু · ছামূদ জাতি", "ث"),
    ),
    LetterInfo(
        glyph = "ج",
        name = Txt("Jīm", "জীম"),
        sound = Txt("j as in jam.", "বাংলা জ।"),
        mouth = Txt("Press the middle of the tongue to the roof of the mouth. Let go with your voice on.", "জিহ্বার মাঝখান ওপরের তালুতে চেপে ধরুন। স্বরসহ ছেড়ে দিন।"),
        place = Place.TONGUE_MIDDLE,
        heavy = false,
        shape = Txt("A big open curve with 1 dot inside.", "বড় খোলা বাঁক, ভেতরে ১ বিন্দু।"),
        confusedWith = listOf(
            "ح" to Txt("Ḥā has the same curve and no dot. Jīm has 1 dot inside.", "বড় হা একই বাঁক, বিন্দু নেই। জীমের ভেতরে ১ বিন্দু।"),
            "خ" to Txt("Khā has its dot above the curve. The dot of jīm is inside.", "খা-এর বিন্দু বাঁকের ওপরে। জীমের বিন্দু ভেতরে।"),
        ),
        example = word("جَعَلَ", "2:22:2", "jaʿala · he made", "জাআলা · তিনি বানিয়েছেন", "ج"),
    ),
    LetterInfo(
        glyph = "ح",
        name = Txt("Ḥā", "বড় হা"),
        sound = Txt("A strong, breathy h. English has no such sound. It is like breathing on glass to fog it.", "জোরালো শ্বাসের হ। বাংলায় এই ধ্বনি নেই। কাচ ঝাপসা করতে যেমন ভাপ দেন, অনেকটা তেমন।"),
        mouth = Txt("Tighten the middle of the throat a little. Push breath through it, with no voice.", "গলার মাঝখান একটু চেপে আনুন। স্বর ছাড়া শ্বাস বের করুন।"),
        place = Place.THROAT_MIDDLE,
        heavy = false,
        shape = Txt("A big open curve with no dot.", "বড় খোলা বাঁক, কোনো বিন্দু নেই।"),
        confusedWith = listOf(
            "ه" to Txt("Hā is a light breath from deep in the throat. Ḥā is tighter, and you hear the air rub.", "ছোট হা গলার নিচ থেকে হালকা শ্বাস। বড় হা-তে গলা চাপা থাকে, বাতাসের ঘষা শোনা যায়।"),
            "خ" to Txt("Khā has 1 dot above and a rough scrape. Ḥā has no dot and no scrape.", "খা-এর ওপরে ১ বিন্দু, আওয়াজ খসখসে। বড় হা-এর বিন্দু নেই, আওয়াজ খসখসে নয়।"),
            "ج" to Txt("Jīm has 1 dot inside the curve. Ḥā has none.", "জীমের বাঁকের ভেতরে ১ বিন্দু। বড় হা-তে বিন্দু নেই।"),
        ),
        example = word("حَسَدَ", "113:5:5", "ḥasada · he envied", "হাসাদা · সে হিংসা করল", "ح"),
    ),
    LetterInfo(
        glyph = "خ",
        name = Txt("Khā", "খা"),
        sound = Txt("ch as in Scottish “loch”. Common English words do not have it.", "খসখসে খ। বাংলা খ থেকে আলাদা: এখানে বাতাস থামে না, ঘষে বের হয়।"),
        mouth = Txt("Bring the top of the throat close to the soft roof of the mouth. Let air scrape through, with no voice.", "গলার ওপরের অংশ নরম তালুর কাছে আনুন। স্বর ছাড়া বাতাস ঘষে বের করুন।"),
        place = Place.THROAT_TOP,
        heavy = true,
        shape = Txt("A big open curve with 1 dot above.", "বড় খোলা বাঁক, ওপরে ১ বিন্দু।"),
        confusedWith = listOf(
            "ح" to Txt("Ḥā has no dot and a smooth breath. Khā has 1 dot above and a rough scrape.", "বড় হা-এর বিন্দু নেই, শ্বাস মসৃণ। খা-এর ওপরে ১ বিন্দু, আওয়াজ খসখসে।"),
            "غ" to Txt("Ghayn is made in the same spot with the voice on. Khā has air only.", "গাইন একই জায়গা থেকে, তবে স্বরসহ। খা-তে শুধু বাতাস।"),
        ),
        example = word("خَلَقَ", "2:29:3", "khalaqa · he created", "খালাক্বা · তিনি সৃষ্টি করেছেন", "خ"),
    ),
    LetterInfo(
        glyph = "د",
        name = Txt("Dāl", "দাল"),
        sound = Txt("A soft d. The tongue sits closer to the teeth than in English “day”.", "বাংলা দ।"),
        mouth = Txt("Touch the tongue tip to the root of the upper front teeth. Let go with your voice on.", "জিহ্বার ডগা ওপরের সামনের দাঁতের গোড়ায় লাগান। স্বরসহ ছেড়ে দিন।"),
        place = Place.TONGUE_TIP_GUM,
        heavy = false,
        shape = Txt("A short bend that sits on the line. It has no dot.", "রেখার ওপরে বসা ছোট বাঁক। বিন্দু নেই।"),
        confusedWith = listOf(
            "ذ" to Txt("Dhāl has 1 dot above. Dāl has none.", "যালের ওপরে ১ বিন্দু। দালে বিন্দু নেই।"),
            "ر" to Txt("Rā slides below the line. Dāl stays on the line.", "রা রেখার নিচে নামে। দাল রেখার ওপরে থাকে।"),
            "ض" to Txt("Ḍād is heavy and uses the side of the tongue. Dāl is light and uses the tip.", "দোয়াদ মোটা, জিহ্বার পাশ দিয়ে হয়। দাল চিকন, জিহ্বার ডগা দিয়ে হয়।"),
        ),
        example = word("دِينِ", "109:6:4", "dīni · my religion", "দীনি · আমার দ্বীন", "د"),
    ),
    LetterInfo(
        glyph = "ذ",
        name = Txt("Dhāl", "যাল"),
        sound = Txt("th as in this.", "ইংরেজি this-এর th। বাংলায় এই ধ্বনি নেই। এটি জ নয়।"),
        mouth = Txt("Put the tongue tip on the edge of the upper front teeth. Let the voice buzz softly.", "জিহ্বার ডগা ওপরের সামনের দাঁতের আগায় রাখুন। স্বরসহ নরম করে পড়ুন।"),
        place = Place.TONGUE_TIP_TEETH,
        heavy = false,
        shape = Txt("A short bend on the line with 1 dot above.", "রেখার ওপরে ছোট বাঁক, ওপরে ১ বিন্দু।"),
        confusedWith = listOf(
            "د" to Txt("Dāl has no dot. Dhāl has 1 dot above.", "দালে বিন্দু নেই। যালের ওপরে ১ বিন্দু।"),
            "ز" to Txt("Zāy slides below the line and whistles. Dhāl sits on the line and sounds soft.", "যায় রেখার নিচে নামে, শিসের মতো শোনায়। যাল রেখার ওপরে থাকে, নরম শোনায়।"),
            "ظ" to Txt("Ẓā is heavy: the back of the tongue lifts. Dhāl is light.", "যোয়া মোটা, জিহ্বার গোড়া ওপরে ওঠে। যাল চিকন।"),
        ),
        example = word("ذَٰلِكَ", "2:2:1", "dhālika · that", "যালিকা · ওটি", "ذ"),
    ),
    LetterInfo(
        glyph = "ر",
        name = Txt("Rā", "রা"),
        sound = Txt("One quick tapped r, like the tt in American “butter”. It is not the English r.", "বাংলা র-এর কাছাকাছি।"),
        mouth = Txt("Tap the tongue tip on the gum behind the upper front teeth. Do not let it shake many times.", "জিহ্বার ডগা ওপরের দাঁতের পেছনের মাড়িতে হালকা ছোঁয়ান। বারবার কাঁপাবেন না।"),
        place = Place.TONGUE_TIP_GUM,
        heavy = false,
        shape = Txt("A curve that slides below the line. It has no dot. Its sound can be heavy or light, depending on the vowels around it.", "রেখার নিচে নামা বাঁক। বিন্দু নেই। আশপাশের হরকত অনুযায়ী এর উচ্চারণ মোটা বা চিকন হয়।"),
        confusedWith = listOf(
            "ز" to Txt("Zāy has 1 dot above. Rā has none.", "যায়ের ওপরে ১ বিন্দু। রায় বিন্দু নেই।"),
            "د" to Txt("Dāl stays on the line. Rā slides below it.", "দাল রেখার ওপরে থাকে। রা নিচে নামে।"),
        ),
        example = word("رَسُولُ", "91:13:3", "rasūlu · messenger", "রাসূলু · রাসূল", "ر"),
    ),
)

private fun middleLetters() = listOf(
    LetterInfo(
        glyph = "ز",
        name = Txt("Zāy", "যায়"),
        sound = Txt("z as in zoo.", "ইংরেজি zoo-এর z। এটি বাংলা জ নয়।"),
        mouth = Txt("Keep the tongue tip close behind the front teeth. Leave a thin gap and let the voice buzz through it.", "জিহ্বার ডগা সামনের দাঁতের পেছনে কাছে রাখুন। সরু ফাঁক দিয়ে স্বরসহ গুঞ্জন করুন।"),
        place = Place.TONGUE_TIP_TEETH,
        heavy = false,
        shape = Txt("A curve that slides below the line, with 1 dot above.", "রেখার নিচে নামা বাঁক, ওপরে ১ বিন্দু।"),
        confusedWith = listOf(
            "ر" to Txt("Rā has no dot. Zāy has 1 dot above.", "রায় বিন্দু নেই। যায়ের ওপরে ১ বিন্দু।"),
            "ذ" to Txt("Dhāl sits on the line, and the tongue touches the teeth. Zāy slides below, and the tongue stays behind the teeth.", "যাল রেখার ওপরে থাকে, জিহ্বা দাঁতে লাগে। যায় নিচে নামে, জিহ্বা দাঁতের পেছনে থাকে।"),
        ),
        example = word("زُلْزِلَتِ", "99:1:2", "zulzilati · it is shaken", "যুলযিলাতি · কাঁপানো হবে", "ز"),
    ),
    LetterInfo(
        glyph = "س",
        name = Txt("Sīn", "সীন"),
        sound = Txt("s as in sun.", "ইংরেজি sun-এর s। দন্ত্য স পরিষ্কার করে পড়ুন, শ নয়।"),
        mouth = Txt("Keep the tongue tip close behind the front teeth. Let thin air whistle out, with no voice.", "জিহ্বার ডগা সামনের দাঁতের পেছনে কাছে রাখুন। স্বর ছাড়া সরু বাতাস শিসের মতো ছাড়ুন।"),
        place = Place.TONGUE_TIP_TEETH,
        heavy = false,
        shape = Txt("Three small teeth, then a bowl. It has no dot.", "তিনটি ছোট দাঁত, তারপর বাটি। বিন্দু নেই।"),
        confusedWith = listOf(
            "ش" to Txt("Shīn has 3 dots above the teeth. Sīn has none.", "শীনের দাঁতের ওপরে ৩ বিন্দু। সীনে বিন্দু নেই।"),
            "ص" to Txt("Ṣād has an oval loop and a heavy sound. Sīn has small teeth and a light sound.", "সোয়াদে ডিম্বাকার ফাঁস, উচ্চারণ মোটা। সীনে ছোট দাঁত, উচ্চারণ চিকন।"),
        ),
        example = word("سَبْعَ", "2:29:14", "sabʿa · seven", "সাবআ · সাত", "س"),
    ),
    LetterInfo(
        glyph = "ش",
        name = Txt("Shīn", "শীন"),
        sound = Txt("sh as in ship.", "বাংলা শ।"),
        mouth = Txt("Raise the middle of the tongue near the roof of the mouth. Do not touch it. Let air spread out, with no voice.", "জিহ্বার মাঝখান তালুর কাছে তুলুন, কিন্তু লাগাবেন না। স্বর ছাড়া বাতাস ছড়িয়ে দিন।"),
        place = Place.TONGUE_MIDDLE,
        heavy = false,
        shape = Txt("Three small teeth, then a bowl, with 3 dots above.", "তিনটি ছোট দাঁত, তারপর বাটি, ওপরে ৩ বিন্দু।"),
        confusedWith = listOf(
            "س" to Txt("Sīn has no dots. Shīn has 3 dots above.", "সীনে বিন্দু নেই। শীনের ওপরে ৩ বিন্দু।"),
            "ث" to Txt("Thā also has 3 dots, but it has one bowl and no row of teeth.", "ছা-তেও ৩ বিন্দু, তবে সেখানে শুধু একটি বাটি, দাঁতের সারি নেই।"),
        ),
        example = word("شَهْرٍ", "97:3:6", "shahrin · month", "শাহরিন · মাস", "ش"),
    ),
    LetterInfo(
        glyph = "ص",
        name = Txt("Ṣād", "সোয়াদ"),
        sound = Txt("A heavy, full s. English and Bangla have no such sound.", "মোটা স। বাংলায় এই ধ্বনি নেই।"),
        mouth = Txt("Put the tongue tip where you put it for s. Lift the back of the tongue so the mouth sounds full.", "জিহ্বার ডগা সীনের জায়গায় রাখুন। জিহ্বার গোড়া ওপরে তুলুন, যেন আওয়াজ মোটা হয়।"),
        place = Place.TONGUE_TIP_TEETH,
        heavy = true,
        shape = Txt("A wide oval loop, then a bowl. It has no dot.", "চওড়া ডিম্বাকার ফাঁস, তারপর বাটি। বিন্দু নেই।"),
        confusedWith = listOf(
            "ض" to Txt("Ḍād has 1 dot above. Ṣād has none.", "দোয়াদের ওপরে ১ বিন্দু। সোয়াদে বিন্দু নেই।"),
            "س" to Txt("Sīn is light, with the back of the tongue low. Ṣād is heavy, with the back of the tongue high.", "সীন চিকন, জিহ্বার গোড়া নিচে। সোয়াদ মোটা, জিহ্বার গোড়া ওপরে।"),
            "ط" to Txt("Ṭā has a tall line on its loop. Ṣād has a bowl after its loop.", "ত্বোয়ার ফাঁসের ওপর লম্বা দাগ। সোয়াদের ফাঁসের পরে বাটি।"),
        ),
        example = word("صُدُورِ", "114:5:4", "ṣudūri · chests, hearts", "সুদূরি · বুক, অন্তর", "ص"),
    ),
    LetterInfo(
        glyph = "ض",
        name = Txt("Ḍād", "দোয়াদ"),
        sound = Txt("A heavy sound with no match in English or Bangla. A plain d is not enough.", "মোটা ধ্বনি। বাংলা বা ইংরেজিতে এর মতো ধ্বনি নেই। সাধারণ দ পড়লে হবে না।"),
        mouth = Txt("Press the side of the tongue against the upper back teeth. Lift the back of the tongue. Keep the voice on.", "জিহ্বার পাশ ওপরের মাড়ির দাঁতে চাপুন। জিহ্বার গোড়া ওপরে তুলুন। স্বরসহ পড়ুন।"),
        place = Place.TONGUE_SIDE,
        heavy = true,
        shape = Txt("A wide oval loop, then a bowl, with 1 dot above.", "চওড়া ডিম্বাকার ফাঁস, তারপর বাটি, ওপরে ১ বিন্দু।"),
        confusedWith = listOf(
            "ص" to Txt("Ṣād has no dot. Ḍād has 1 dot above.", "সোয়াদে বিন্দু নেই। দোয়াদের ওপরে ১ বিন্দু।"),
            "د" to Txt("Dāl uses the tongue tip and is light. Ḍād uses the side of the tongue and is heavy.", "দাল জিহ্বার ডগা দিয়ে, চিকন। দোয়াদ জিহ্বার পাশ দিয়ে, মোটা।"),
            "ظ" to Txt("Ẓā has a tall line, and the tongue tip touches the teeth. Ḍād has no tall line and uses the side of the tongue.", "যোয়ায় লম্বা দাগ আছে, জিহ্বার ডগা দাঁতে লাগে। দোয়াদে লম্বা দাগ নেই, জিহ্বার পাশ লাগে।"),
        ),
        example = word("ضَرِيعٍ", "88:6:6", "ḍarīʿin · a thorny plant", "দ্বারীইন · কাঁটাযুক্ত গাছ", "ض"),
    ),
    LetterInfo(
        glyph = "ط",
        name = Txt("Ṭā", "ত্বোয়া"),
        sound = Txt("A heavy, full t. English and Bangla have no such sound.", "মোটা ত। বাংলায় এই ধ্বনি নেই।"),
        mouth = Txt("Touch the tongue tip where you touch it for tā. Lift the back of the tongue. Let go with no puff of air.", "জিহ্বার ডগা তা-এর জায়গায় লাগান। জিহ্বার গোড়া ওপরে তুলুন। বাতাস না ছেড়ে জিহ্বা সরান।"),
        place = Place.TONGUE_TIP_GUM,
        heavy = true,
        shape = Txt("An oval loop with a tall line on it. It has no dot.", "ডিম্বাকার ফাঁসের ওপর লম্বা দাগ। বিন্দু নেই।"),
        confusedWith = listOf(
            "ظ" to Txt("Ẓā has 1 dot. Ṭā has none.", "যোয়ায় ১ বিন্দু। ত্বোয়ায় বিন্দু নেই।"),
            "ت" to Txt("Tā is light and has a small puff of air. Ṭā is heavy and has no puff.", "তা চিকন, হালকা বাতাস বের হয়। ত্বোয়া মোটা, বাতাস বের হয় না।"),
        ),
        example = word("طَعَامِ", "107:3:4", "ṭaʿāmi · food", "ত্বোয়ামি · খাবার", "ط"),
    ),
    LetterInfo(
        glyph = "ظ",
        name = Txt("Ẓā", "যোয়া"),
        sound = Txt("A heavy version of the th in this. English and Bangla have no such sound.", "this-এর th মোটা করে পড়ুন। বাংলায় এই ধ্বনি নেই।"),
        mouth = Txt("Put the tongue tip on the edge of the upper front teeth. Lift the back of the tongue. Keep the voice on.", "জিহ্বার ডগা ওপরের সামনের দাঁতের আগায় রাখুন। জিহ্বার গোড়া ওপরে তুলুন। স্বরসহ পড়ুন।"),
        place = Place.TONGUE_TIP_TEETH,
        heavy = true,
        shape = Txt("An oval loop with a tall line on it and 1 dot.", "ডিম্বাকার ফাঁসের ওপর লম্বা দাগ, সঙ্গে ১ বিন্দু।"),
        confusedWith = listOf(
            "ط" to Txt("Ṭā has no dot. Ẓā has 1 dot.", "ত্বোয়ায় বিন্দু নেই। যোয়ায় ১ বিন্দু।"),
            "ذ" to Txt("Dhāl is light. For ẓā the back of the tongue lifts, so it sounds heavy.", "যাল চিকন। যোয়ায় জিহ্বার গোড়া ওপরে ওঠে, তাই মোটা শোনায়।"),
        ),
        example = word("ظَهْرَكَ", "94:3:3", "ẓahraka · your back", "যাহরাকা · আপনার পিঠ", "ظ"),
    ),
    LetterInfo(
        glyph = "ع",
        name = Txt("ʿAyn", "আইন"),
        sound = Txt("English and Bangla have no such sound. It is a voiced squeeze in the throat, not a plain “a”.", "বাংলায় এই ধ্বনি নেই। এটি গলা চেপে স্বরসহ পড়তে হয়, সাধারণ আ নয়।"),
        mouth = Txt("Tighten the middle of the throat. Keep the voice flowing through it.", "গলার মাঝখান চেপে আনুন। স্বর চালু রাখুন।"),
        place = Place.THROAT_MIDDLE,
        heavy = false,
        shape = Txt("A small open hook on top of a big curve. It has no dot.", "বড় বাঁকের ওপরে ছোট খোলা হুক। বিন্দু নেই।"),
        confusedWith = listOf(
            "غ" to Txt("Ghayn has 1 dot above. ʿAyn has none.", "গাইনের ওপরে ১ বিন্দু। আইনে বিন্দু নেই।"),
            "ء" to Txt("Hamzah stops the sound for a moment. ʿAyn squeezes, and the sound keeps going.", "হামযায় আওয়াজ একটু থামে। আইনে গলা চাপা থাকে, আওয়াজ চলতে থাকে।"),
        ),
        example = word("عَلَقٍ", "96:2:4", "ʿalaqin · a clinging clot", "আলাক্বিন · জমাট রক্ত", "ع"),
    ),
    LetterInfo(
        glyph = "غ",
        name = Txt("Ghayn", "গাইন"),
        sound = Txt("Like a soft gargle, close to a French r. English has no such sound.", "নরম গড়গড়ার মতো ধ্বনি। বাংলা গ নয়, কারণ গ-এ বাতাস আটকে যায়।"),
        mouth = Txt("Bring the top of the throat close to the soft roof of the mouth. Let the voice rub through.", "গলার ওপরের অংশ নরম তালুর কাছে আনুন। স্বরসহ ঘষে বের করুন।"),
        place = Place.THROAT_TOP,
        heavy = true,
        shape = Txt("A small open hook on top of a big curve, with 1 dot above.", "বড় বাঁকের ওপরে ছোট খোলা হুক, তার ওপরে ১ বিন্দু।"),
        confusedWith = listOf(
            "ع" to Txt("ʿAyn has no dot. Ghayn has 1 dot above.", "আইনে বিন্দু নেই। গাইনের ওপরে ১ বিন্দু।"),
            "خ" to Txt("Khā has air only. Put a hand on your throat: ghayn makes it hum.", "খা-তে শুধু বাতাস। গলায় হাত রাখুন: গাইন পড়লে গলা কাঁপে।"),
        ),
        example = word("غَيْرِ", "1:7:5", "ghayri · other than", "গাইরি · ছাড়া, ভিন্ন", "غ"),
    ),
    LetterInfo(
        glyph = "ف",
        name = Txt("Fā", "ফা"),
        sound = Txt("f as in fan.", "ইংরেজি fan-এর f। বাংলা ফ-এর মতো দুই ঠোঁট মেলাবেন না।"),
        mouth = Txt("Touch the inside of the lower lip to the edge of the upper front teeth. Blow air.", "নিচের ঠোঁটের ভেতরের দিক ওপরের সামনের দাঁতের আগায় লাগান। বাতাস ছাড়ুন।"),
        place = Place.LIPS,
        heavy = false,
        shape = Txt("A small round loop with 1 dot above and a flat tail.", "ছোট গোল ফাঁস, ওপরে ১ বিন্দু, লেজ চ্যাপ্টা।"),
        confusedWith = listOf(
            "ق" to Txt("Qāf has 2 dots and a deep tail. Fā has 1 dot and a flat tail.", "ক্বাফে ২ বিন্দু, লেজ গভীর। ফা-তে ১ বিন্দু, লেজ চ্যাপ্টা।"),
            "غ" to Txt("In the middle of a word, ghayn has a flat top. Fā has a round loop.", "শব্দের মাঝে গাইনের মাথা চ্যাপ্টা। ফা-এর ফাঁস গোল।"),
        ),
        example = word("فِيهِ", "2:2:5", "fīhi · in it", "ফীহি · এতে", "ف"),
    ),
)

private fun lastLetters() = listOf(
    LetterInfo(
        glyph = "ق",
        name = Txt("Qāf", "ক্বাফ"),
        sound = Txt("A deep, heavy k from far back. English and Bangla have no such sound.", "গভীর ও মোটা ক। বাংলায় এই ধ্বনি নেই।"),
        mouth = Txt("Press the very back of the tongue to the soft roof of the mouth. Let go sharply.", "জিহ্বার একদম গোড়া নরম তালুতে চাপুন। তারপর ছেড়ে দিন।"),
        place = Place.TONGUE_BACK,
        heavy = true,
        shape = Txt("A small round loop with 2 dots above and a deep tail.", "ছোট গোল ফাঁস, ওপরে ২ বিন্দু, লেজ গভীর।"),
        confusedWith = listOf(
            "ف" to Txt("Fā has 1 dot. Qāf has 2.", "ফা-তে ১ বিন্দু। ক্বাফে ২টি।"),
            "ك" to Txt("Kāf is light and a little farther forward, with a puff of air. Qāf is heavy and deeper, with no puff.", "কাফ চিকন, একটু সামনে থেকে, বাতাস বের হয়। ক্বাফ মোটা, আরও ভেতর থেকে, বাতাস বের হয় না।"),
        ),
        example = word("قُلْ", "112:1:1", "qul · say", "ক্বুল · বলুন", "ق"),
    ),
    LetterInfo(
        glyph = "ك",
        name = Txt("Kāf", "কাফ"),
        sound = Txt("k as in kite.", "বাংলা ক।"),
        mouth = Txt("Press the back of the tongue to the roof of the mouth, a little in front of qāf. Let go with a small puff of air.", "জিহ্বার গোড়া তালুতে চাপুন, ক্বাফের একটু সামনে। হালকা বাতাস দিয়ে ছেড়ে দিন।"),
        place = Place.TONGUE_BACK,
        heavy = false,
        shape = Txt("A tall side, a flat base and a small mark inside. At the start of a word, a slanted arm sits on top.", "লম্বা পাশ, সমতল নিচ, ভেতরে ছোট চিহ্ন। শব্দের শুরুতে ওপরে হেলানো বাহু থাকে।"),
        confusedWith = listOf(
            "ل" to Txt("Lām has no mark inside, and its bottom is round. Kāf has a small mark and a flat base.", "লামের ভেতরে চিহ্ন নেই, নিচটা গোল। কাফের ভেতরে ছোট চিহ্ন, নিচটা সমতল।"),
            "ق" to Txt("Qāf is deeper and heavy. Kāf is light.", "ক্বাফ আরও ভেতর থেকে, মোটা। কাফ চিকন।"),
        ),
        example = word("كَيْفَ", "2:28:1", "kayfa · how", "কাইফা · কীভাবে", "ك"),
    ),
    LetterInfo(
        glyph = "ل",
        name = Txt("Lām", "লাম"),
        sound = Txt("l as in leaf. In the name Allah it is often heavy.", "বাংলা ল। আল্লাহ শব্দের লাম অনেক সময় মোটা হয়।"),
        mouth = Txt("Press the front edge of the tongue to the gum above the upper front teeth. Let the voice flow past the sides.", "জিহ্বার সামনের কিনারা ওপরের দাঁতের মাড়িতে লাগান। দুই পাশ দিয়ে স্বর বের হতে দিন।"),
        place = Place.TONGUE_TIP_GUM,
        heavy = false,
        shape = Txt("A tall line that hooks at the bottom. It has no dot.", "লম্বা দাগ, নিচে হুকের মতো বাঁকা। বিন্দু নেই।"),
        confusedWith = listOf(
            "ا" to Txt("Alif has no hook, and it never joins the next letter. Lām hooks, and it joins.", "আলিফে হুক নেই, পরের হরফে যুক্ত হয় না। লামে হুক আছে, যুক্ত হয়।"),
            "ك" to Txt("Kāf has a small mark inside. Lām is empty inside.", "কাফের ভেতরে ছোট চিহ্ন। লামের ভেতর খালি।"),
        ),
        example = word("لَكُمْ", "109:6:1", "lakum · for you", "লাকুম · তোমাদের জন্য", "ل"),
    ),
    LetterInfo(
        glyph = "م",
        name = Txt("Mīm", "মীম"),
        sound = Txt("m as in moon.", "বাংলা ম।"),
        mouth = Txt("Close both lips lightly. Let the sound come through the nose.", "দুই ঠোঁট আলতো করে মেলান। আওয়াজ নাক দিয়ে বের হতে দিন।"),
        place = Place.LIPS,
        heavy = false,
        shape = Txt("A small round knot with a tail going down. It has no dot.", "ছোট গোল গিঁট, লেজ নিচে নামে। বিন্দু নেই।"),
        confusedWith = listOf(
            "و" to Txt("The tail of wāw curves to the left. The tail of mīm drops straight down.", "ওয়াওয়ের লেজ বাঁয়ে বাঁকে। মীমের লেজ সোজা নিচে নামে।"),
            "ه" to Txt("When joined, hā shows a bigger open loop. Mīm is a small tight knot.", "যুক্ত হলে ছোট হা-এর ফাঁস বড় ও খোলা। মীম ছোট আঁটসাঁট গিঁট।"),
        ),
        example = word("مَلِكِ", "114:2:1", "maliki · king", "মালিকি · অধিপতি", "م"),
    ),
    LetterInfo(
        glyph = "ن",
        name = Txt("Nūn", "নূন"),
        sound = Txt("n as in noon.", "বাংলা ন।"),
        mouth = Txt("Touch the tongue tip to the gum behind the upper front teeth. Let the sound come through the nose.", "জিহ্বার ডগা ওপরের দাঁতের পেছনের মাড়িতে লাগান। আওয়াজ নাক দিয়ে বের হতে দিন।"),
        place = Place.TONGUE_TIP_GUM,
        heavy = false,
        shape = Txt("A deep round bowl with 1 dot above.", "গভীর গোল বাটি, ওপরে ১ বিন্দু।"),
        confusedWith = listOf(
            "ب" to Txt("Bā has its dot below. The dot of nūn is above.", "বা-এর বিন্দু নিচে। নূনের বিন্দু ওপরে।"),
            "ت" to Txt("When joined, tā has 2 dots above. Nūn has only 1.", "যুক্ত হলে তা-এর ওপরে ২ বিন্দু। নূনের ওপরে মাত্র ১টি।"),
        ),
        example = word("نَعْبُدُ", "1:5:2", "naʿbudu · we worship", "নাবুদু · আমরা ইবাদত করি", "ن"),
    ),
    LetterInfo(
        glyph = "ه",
        name = Txt("Hā", "ছোট হা"),
        sound = Txt("h as in hat.", "বাংলা হ, হালকা শ্বাসের সঙ্গে।"),
        mouth = Txt("Leave the throat open and relaxed. Breathe out gently from deep down.", "গলা খোলা ও ঢিলা রাখুন। গলার নিচ থেকে আলতো শ্বাস ছাড়ুন।"),
        place = Place.THROAT_DEEP,
        heavy = false,
        shape = Txt("A small closed circle when alone. When joined, it shows one or two loops. It has no dot.", "একা থাকলে ছোট বন্ধ গোল। যুক্ত হলে এক বা দুই ফাঁস দেখা যায়। বিন্দু নেই।"),
        confusedWith = listOf(
            "ح" to Txt("Ḥā is a big open curve with a tight, strong breath. Hā is round, with a soft breath.", "বড় হা বড় খোলা বাঁক, শ্বাস চাপা ও জোরালো। ছোট হা গোল, শ্বাস নরম।"),
            "م" to Txt("Mīm is a small knot with a tail going down. Hā has no tail.", "মীম ছোট গিঁট, লেজ নিচে নামে। ছোট হা-এর লেজ নেই।"),
        ),
        example = word("هُوَ", "112:1:2", "huwa · he", "হুওয়া · তিনি", "ه"),
    ),
    LetterInfo(
        glyph = "و",
        name = Txt("Wāw", "ওয়াও"),
        sound = Txt("w as in we. After a short u it makes a long “oo”.", "ওয়া-এর মতো ধ্বনি। পেশের পরে এলে লম্বা উ হয়।"),
        mouth = Txt("Round both lips and leave a small gap. Do not let the lips close.", "দুই ঠোঁট গোল করুন, মাঝে ছোট ফাঁক রাখুন। ঠোঁট পুরো মেলাবেন না।"),
        place = Place.LIPS,
        heavy = false,
        shape = Txt("A small round loop with a tail that curves below the line. It has no dot.", "ছোট গোল ফাঁস, লেজ বেঁকে রেখার নিচে নামে। বিন্দু নেই।"),
        confusedWith = listOf(
            "ر" to Txt("Rā has only the tail. Wāw has a loop at the top.", "রা-তে শুধু লেজ। ওয়াওয়ের মাথায় ফাঁস আছে।"),
            "ف" to Txt("Fā has 1 dot. Wāw has none.", "ফা-তে ১ বিন্দু। ওয়াওয়ে বিন্দু নেই।"),
        ),
        example = word("وَجْهُ", "55:27:2", "wajhu · face", "ওয়াজহু · চেহারা", "و"),
    ),
    LetterInfo(
        glyph = "ي",
        name = Txt("Yā", "ইয়া"),
        sound = Txt("y as in yes. After a short i it makes a long “ee”.", "ইয়া-এর মতো ধ্বনি। যেরের পরে এলে লম্বা ই হয়।"),
        mouth = Txt("Raise the middle of the tongue close to the roof of the mouth. Do not touch it. Keep the voice on.", "জিহ্বার মাঝখান তালুর কাছে তুলুন, কিন্তু লাগাবেন না। স্বরসহ পড়ুন।"),
        place = Place.TONGUE_MIDDLE,
        heavy = false,
        shape = Txt("A wavy tail with 2 dots below. When joined, it is a small tooth with 2 dots below.", "ঢেউয়ের মতো লেজ, নিচে ২ বিন্দু। যুক্ত হলে ছোট দাঁত, নিচে ২ বিন্দু।"),
        confusedWith = listOf(
            "ب" to Txt("Bā has 1 dot below. Yā has 2.", "বা-এর নিচে ১ বিন্দু। ইয়ার নিচে ২টি।"),
            "ت" to Txt("When joined, tā has its 2 dots above. The 2 dots of yā are below.", "যুক্ত হলে তা-এর ২ বিন্দু ওপরে। ইয়ার ২ বিন্দু নিচে।"),
        ),
        example = word("يَوْمِ", "1:4:2", "yawmi · day", "ইয়াওমি · দিন", "ي"),
    ),
    LetterInfo(
        glyph = "ء",
        name = Txt("Hamzah", "হামযা"),
        sound = Txt("The small catch in the middle of “uh-oh”.", "আ, ই বা উ বলার ঠিক আগে গলায় যে ছোট বাধা লাগে।"),
        mouth = Txt("Close the deepest part of the throat for a moment. Open it sharply.", "গলার সবচেয়ে নিচের অংশ এক মুহূর্ত বন্ধ করুন। তারপর খুলে দিন।"),
        place = Place.THROAT_DEEP,
        heavy = false,
        shape = Txt("A tiny hook with a flat base. It can stand alone or sit on ا, و or a yā without dots.", "ছোট হুক, নিচটা সমতল। একা থাকে, অথবা ا, و বা বিন্দুহীন ইয়ার সঙ্গে বসে।"),
        confusedWith = listOf(
            "ع" to Txt("ʿAyn is big and its sound keeps going. Hamzah is tiny and its sound stops short.", "আইন বড়, আওয়াজ চলতে থাকে। হামযা ছোট, আওয়াজ থেমে যায়।"),
            "ا" to Txt("Alif is a tall line with a long, open sound. Hamzah is a tiny hook with a short catch.", "আলিফ লম্বা দাগ, ধ্বনি খোলা ও টানা। হামযা ছোট হুক, ধ্বনি ছোট ও বাধা দেওয়া।"),
        ),
        example = word("ءَامَنَ", "2:13:6", "āmana · he believed", "আমানা · সে ঈমান এনেছে", "ء"),
    ),
)

// Helpers. They reuse the table, so a letter is always described with the same words.

private fun letter(glyph: String) = letterTable.first { it.glyph == glyph }

/** Tatweel shows each joining form in the reader's own Arabic font. */
private fun forms(glyph: String) = when (glyph) {
    "ء" -> "ء  أ  إ  ؤ  ئ"
    "ا", "د", "ذ", "ر", "ز", "و" -> "$glyph  ـ$glyph"
    else -> "$glyph  ${glyph}ـ  ـ${glyph}ـ  ـ$glyph"
}

/** What the letter looks like, with a word that contains it. */
private fun see(glyph: String): Step = letter(glyph).run {
    Teach(title = name, body = shape, arabic = forms(glyph), examples = listOf(example))
}

/** What the mouth does, with the mouth diagram. */
private fun say(glyph: String): Step = letter(glyph).run {
    Teach(
        title = Txt("How to say ${name.en}", "${name.bn} যেভাবে পড়বেন"),
        body = mouth, arabic = example.arabic, spans = example.spans, word = example.word, place = place,
    )
}

/** Pick a letter by its name. Every reason describes the letter that was tapped. */
private fun which(target: String, vararg shown: String): Step {
    val wanted = letter(target).name
    return Choose(
        question = Txt("Which one is ${wanted.en}?", "কোনটি ${wanted.bn}?"),
        options = shown.map { glyph ->
            val it = letter(glyph)
            Option(
                Txt(glyph, glyph),
                if (glyph == target) Txt("Yes, this is ${wanted.en}. ${it.shape.en}", "হ্যাঁ, এটি ${wanted.bn}। ${it.shape.bn}")
                else Txt("This is ${it.name.en}, not ${wanted.en}. ${it.shape.en}", "এটি ${it.name.bn}, ${wanted.bn} নয়। ${it.shape.bn}"),
            )
        },
        correct = shown.indexOf(target),
    )
}

/** Hear the table word of [target]. Do not use it for alif: its word does not start with alif. */
private fun hear(target: String, vararg shown: String): Step = letter(target).run {
    Listen(
        options = shown.map { letter(it).example },
        correct = shown.indexOf(target),
        why = Txt("The word starts with ${name.en}. ${sound.en}", "শব্দটি ${name.bn} দিয়ে শুরু। ${sound.bn}"),
    )
}

/** Where is this letter made? A wrong tap shows which letters belong to that spot. */
private fun where(target: String, vararg shown: Place): Step {
    val info = letter(target)
    return Choose(
        question = Txt("Where do you make ${info.name.en}?", "${info.name.bn} কোথা থেকে উচ্চারণ হয়?"),
        options = shown.map { place ->
            val made = letterTable.filter { it.place == place }.joinToString(" ") { it.glyph }
            Option(
                place.label,
                if (place == info.place) Txt("Yes. ${info.mouth.en}", "হ্যাঁ। ${info.mouth.bn}")
                else Txt("Not here. This spot is for $made.", "এখানে নয়। এই জায়গা থেকে হয় $made।"),
            )
        },
        correct = shown.indexOf(info.place),
        arabic = target,
    )
}

private fun nameMatch(vararg glyphs: String): Step = Match(
    question = Txt("Match each letter to its name.", "হরফের সঙ্গে নাম মেলান।"),
    pairs = glyphs.map { Example(it, letter(it).name) },
)

private fun speak(glyph: String, tip: Txt): Step = letter(glyph).example.run { Speak(arabic, tip, word, spans) }

/** An option whose text is Arabic, so it is the same in both languages. */
private fun arabicOption(text: String, en: String, bn: String) = Option(Txt(text, text), Txt(en, bn))

private fun tap(en: String, bn: String, arabic: String, whyEn: String, whyBn: String, vararg targets: Span): Step =
    Tap(Txt(en, bn), arabic, targets.toList(), Txt(whyEn, whyBn))

private fun focus(text: String, occurrence: Int = 0) = Span(text, Hue.FOCUS, occurrence)

val lettersStages: List<Stage> by lazy {
    listOf(withLetterPractice(shapesStage()), joiningStage(), marksStage(), withPlacePractice(mouthStage()), twinsStage())
}

/** Adds more practice on this lesson's letters, mixed with letters from earlier lessons. */
private fun withLetterPractice(stage: Stage): Stage {
    val earlier = mutableListOf<LetterInfo>()
    return stage.copy(lessons = stage.lessons.map { lesson ->
        val taught = letterTable.filter { info -> lesson.steps.any { it is Teach && it.title == info.name } }
        val mixed = (taught + earlier.takeLast(4).reversed()).distinct()
        val filler = mixed + letterTable.filter { it !in mixed && it.place != Place.MOUTH_SPACE }
        val extra = buildList {
            add(nameMatch(*filler.take(4).map { it.glyph }.toTypedArray()))
            taught.forEachIndexed { n, info ->
                val others = (info.confusedWith.map { it.first } + filler.map { it.glyph }).distinct()
                    .filter { g -> g != info.glyph && letterTable.any { it.glyph == g } }.take(2)
                add(which(info.glyph, *others.toMutableList().apply { add((n + 1) % 3, info.glyph) }.toTypedArray()))
                val span = info.example.spans.firstOrNull()
                if (span != null && info.example.arabic.count { it.toString() == info.glyph } == 1) add(
                    Tap(
                        Txt("Find ${info.name.en} in this word.", "এই শব্দে ${info.name.bn} খুঁজুন।"), info.example.arabic, listOf(span),
                        Txt("${info.name.en}: ${info.shape.en}", "${info.name.bn}: ${info.shape.bn}"),
                    ),
                )
            }
            taught.lastOrNull { it.example.word != null }?.let {
                add(speak(it.glyph, Txt("Listen for ${it.name.en}. ${it.mouth.en}", "${it.name.bn} খেয়াল করুন। ${it.mouth.bn}")))
            }
        }
        earlier += taught
        lesson.copy(steps = (lesson.steps + extra).distinctBy { if (it is Choose) it.question to it.arabic else it })
    })
}

/** Adds a place question for the letters made where the lesson's diagram points. */
private fun withPlacePractice(stage: Stage) = stage.copy(lessons = stage.lessons.map { lesson ->
    val places = lesson.steps.mapNotNull { (it as? Teach)?.place }.distinct()
    val here = letterTable.filter { it.place in places }
    val names = nameMatch(*(here + letterTable.filter { it !in here }).take(4).map { it.glyph }.toTypedArray())
    val extra = listOf(names) + here.take(5).mapIndexed { n, info ->
        val all = Place.entries.filter { p -> p != info.place && letterTable.any { it.place == p } }
        val others = listOf(all[(n * 2) % all.size], all[(n * 2 + 3) % all.size])
        where(info.glyph, *others.toMutableList().apply { add(n % 3, info.place) }.toTypedArray())
    }
    lesson.copy(steps = (lesson.steps + extra).distinctBy { if (it is Choose) it.question to it.arabic else it })
})

private fun shapesStage() = Stage(
    id = "letter-shapes",
    title = Txt("Know the letters by shape", "আকৃতি দেখে হরফ চিনি"),
    summary = Txt("Meet every letter in small groups that look alike.", "দেখতে মিল আছে এমন ছোট ছোট দলে সব হরফ চিনুন।"),
    lessons = listOf(
        Lesson(
            "shapes-1", Txt("Start from the right", "ডান দিক থেকে শুরু"),
            Txt("Read from the right. Tell ا from ل.", "ডান থেকে পড়ুন। ا ও ل আলাদা করুন।"),
            listOf(
                Teach(
                    Txt("Read right to left", "ডান থেকে বামে পড়ুন"),
                    Txt("Arabic starts on the right. The colored letter is read first.", "আরবি ডান দিক থেকে শুরু হয়। রঙিন হরফটি আগে পড়তে হয়।"),
                    arabic = "لَكُمْ", spans = listOf(focus("ل")), word = "109:6:1",
                ),
                Choose(
                    Txt("Which letter do you read first?", "কোন হরফটি আগে পড়বেন?"),
                    listOf(
                        arabicOption("م", "This is the last letter. It is at the far left.", "এটি শেষ হরফ। এটি একদম বাঁয়ে আছে।"),
                        arabicOption("ل", "Yes. It is at the far right, so it comes first.", "হ্যাঁ। এটি একদম ডানে, তাই আগে আসে।"),
                        arabicOption("ك", "This is the middle letter. One letter comes before it.", "এটি মাঝের হরফ। এর আগে আরেকটি হরফ আছে।"),
                    ),
                    correct = 1, arabic = "لَكُمْ", word = "109:6:1",
                ),
                see("ا"), see("ل"),
                which("ا", "ل", "ا", "ك"),
                tap("Tap the alif.", "আলিফে ট্যাপ করুন।", "قَالَ", "Alif is the straight line in the middle. The last letter is ل.", "মাঝের সোজা দাগটি আলিফ। শেষের হরফটি ل।", focus("ا")),
            ),
        ),
        Lesson(
            "shapes-2", Txt("One bowl, three letters", "এক বাটি, তিন হরফ"),
            Txt("Use the dots to tell ب ت ث apart.", "বিন্দু দেখে ب ت ث আলাদা করুন।"),
            listOf(
                Teach(
                    Txt("Look at the dots", "বিন্দু দেখুন"),
                    Txt("These three letters share one bowl. Only the dots change.", "এই তিন হরফের বাটি একই। শুধু বিন্দু বদলায়।"),
                    arabic = "ب  ت  ث",
                ),
                see("ب"), see("ت"), see("ث"),
                which("ت", "ث", "ب", "ت"),
                which("ب", "ب", "ت", "ث"),
                tap("Tap both tā letters.", "দুটি তা-তেই ট্যাপ করুন।", "تَبَّتْ", "The first and last letters have 2 dots above. The middle one has 1 dot below, so it is ب.", "প্রথম ও শেষ হরফের ওপরে ২ বিন্দু। মাঝেরটির নিচে ১ বিন্দু, তাই সেটি ب।", focus("ت"), focus("ت", 1)),
                hear("ب", "ت", "ب", "ث"),
            ),
        ),
        Lesson(
            "shapes-3", Txt("Nūn and yā", "নূন ও ইয়া"),
            Txt("Tell ن and ي from the bowl letters.", "বাটির মতো হরফ থেকে ن ও ي আলাদা করুন।"),
            listOf(
                see("ن"), see("ي"),
                Choose(
                    Txt("Which one has 1 dot above?", "কোনটির ওপরে ১ বিন্দু?"),
                    listOf(
                        arabicOption("ب", "This is bā. Its 1 dot is below.", "এটি বা। এর ১ বিন্দু নিচে।"),
                        arabicOption("ي", "This is yā. It has 2 dots, and they are below.", "এটি ইয়া। এর ২ বিন্দু, আর তা নিচে।"),
                        arabicOption("ن", "Yes, this is nūn. Its 1 dot sits above a deep bowl.", "হ্যাঁ, এটি নূন। গভীর বাটির ওপরে ১ বিন্দু।"),
                    ),
                    correct = 2,
                ),
                which("ي", "ي", "ت", "ن"),
                tap("Tap both nūn letters.", "দুটি নূনেই ট্যাপ করুন।", "نَحْنُ", "The first and last letters are nūn. Each has 1 dot above.", "প্রথম ও শেষ হরফ নূন। প্রতিটির ওপরে ১ বিন্দু।", focus("ن"), focus("ن", 1)),
                hear("ي", "ن", "ي", "ب"),
            ),
        ),
        Lesson(
            "shapes-4", Txt("The big open curve", "বড় খোলা বাঁক"),
            Txt("Use the dot to tell ج ح خ apart.", "বিন্দু দেখে ج ح خ আলাদা করুন।"),
            listOf(
                Teach(
                    Txt("Inside, none, above", "ভেতরে, নেই, ওপরে"),
                    Txt("The curve is the same. From the right: dot inside, no dot, dot above.", "বাঁক একই। ডান থেকে: বিন্দু ভেতরে, বিন্দু নেই, বিন্দু ওপরে।"),
                    arabic = "ج  ح  خ",
                ),
                see("ج"), see("ح"), see("خ"),
                which("ح", "ج", "خ", "ح"),
                which("خ", "خ", "ج", "ح"),
                tap("Tap the letter with a dot inside its curve.", "যে হরফের বাঁকে বিন্দু আছে তাতে ট্যাপ করুন।", "حَاجَةً", "This is ج. The first letter has the same curve but no dot, so it is ح.", "এটি ج। প্রথম হরফের বাঁক একই, কিন্তু বিন্দু নেই, তাই সেটি ح।", focus("ج")),
                hear("خ", "ح", "خ", "ج"),
            ),
        ),
        Lesson(
            "shapes-5", Txt("The short bend", "ছোট বাঁক"),
            Txt("Tell د from ذ.", "د ও ذ আলাদা করুন।"),
            listOf(
                see("د"), see("ذ"),
                which("ذ", "د", "ذ", "ز"),
                which("د", "ر", "ذ", "د"),
                tap("Tap the dāl.", "দালে ট্যাপ করুন।", "أَحَدٌ", "Dāl is the last letter. It is a short bend with no dot. The marks above it are vowel signs.", "শেষ হরফটি দাল। ছোট বাঁক, বিন্দু নেই। ওপরের চিহ্নগুলো হরকত।", focus("د")),
                hear("ذ", "د", "ذ", "ر"),
            ),
        ),
        Lesson(
            "shapes-6", Txt("The curve below the line", "রেখার নিচে নামা বাঁক"),
            Txt("Tell ر from ز, and both from د.", "ر ও ز আলাদা করুন। د থেকেও আলাদা করুন।"),
            listOf(
                see("ر"), see("ز"),
                Teach(
                    Txt("On the line or below it", "রেখার ওপরে না নিচে"),
                    Txt("The right letter, د, sits on the line. The left letter, ر, slides below it.", "ডানের د রেখার ওপরে বসে। বাঁয়ের ر রেখার নিচে নামে।"),
                    arabic = "د  ر",
                ),
                which("ز", "ذ", "ر", "ز"),
                which("ر", "ر", "د", "ز"),
                tap("Tap the zāy.", "যায়ে ট্যাপ করুন।", "رَزَقَكُمُ", "Zāy is the second letter. It has 1 dot above. The first letter is ر, with no dot.", "দ্বিতীয় হরফটি যায়। ওপরে ১ বিন্দু। প্রথমটি ر, বিন্দু নেই।", focus("ز")),
                hear("ز", "ر", "د", "ز"),
            ),
        ),
        Lesson(
            "shapes-7", Txt("Three small teeth", "তিনটি ছোট দাঁত"),
            Txt("Tell س from ش.", "س ও ش আলাদা করুন।"),
            listOf(
                see("س"), see("ش"),
                which("ش", "س", "ث", "ش"),
                which("س", "س", "ش", "ص"),
                tap("Tap the letter with 3 dots.", "৩ বিন্দুর হরফে ট্যাপ করুন।", "ٱلشَّمْسُ", "This is ش. The last letter has the same teeth but no dots, so it is س.", "এটি ش। শেষ হরফে একই দাঁত, কিন্তু বিন্দু নেই, তাই সেটি س।", focus("ش")),
                hear("س", "ش", "س", "ت"),
            ),
        ),
        Lesson(
            "shapes-8", Txt("Oval loop and bowl", "ডিম্বাকার ফাঁস ও বাটি"),
            Txt("Tell ص from ض.", "ص ও ض আলাদা করুন।"),
            listOf(
                see("ص"), see("ض"),
                which("ض", "ض", "ص", "ظ"),
                which("ص", "س", "ض", "ص"),
                tap("Tap the ḍād.", "দোয়াদে ট্যাপ করুন।", "ٱلْأَرْضَ", "Ḍād is the last letter. It has an oval loop and 1 dot above.", "শেষ হরফটি দোয়াদ। ডিম্বাকার ফাঁস, ওপরে ১ বিন্দু।", focus("ض")),
                hear("ص", "ص", "ش", "ض"),
            ),
        ),
        Lesson(
            "shapes-9", Txt("Oval loop and tall line", "ডিম্বাকার ফাঁস ও লম্বা দাগ"),
            Txt("Tell ط from ظ, and both from ص.", "ط ও ظ আলাদা করুন। ص থেকেও আলাদা করুন।"),
            listOf(
                see("ط"), see("ظ"),
                which("ظ", "ط", "ض", "ظ"),
                which("ط", "ص", "ط", "ظ"),
                tap("Tap the ṭā.", "ত্বোয়ায় ট্যাপ করুন।", "صِرَٰطَ", "Ṭā is the last letter. It has a tall line. The first letter, ص, has no tall line.", "শেষ হরফটি ত্বোয়া। এতে লম্বা দাগ আছে। প্রথম হরফ ص-এ লম্বা দাগ নেই।", focus("ط")),
                hear("ط", "ظ", "ط", "ص"),
            ),
        ),
        Lesson(
            "shapes-10", Txt("The small open hook", "ছোট খোলা হুক"),
            Txt("Tell ع from غ.", "ع ও غ আলাদা করুন।"),
            listOf(
                see("ع"), see("غ"),
                which("غ", "ع", "غ", "خ"),
                which("ع", "ح", "غ", "ع"),
                tap("Tap the ghayn.", "গাইনে ট্যাপ করুন।", "غَاسِقٍ", "Ghayn is the first letter. It has an open hook and 1 dot above.", "প্রথম হরফটি গাইন। খোলা হুক, ওপরে ১ বিন্দু।", focus("غ")),
                hear("غ", "غ", "ع", "ف"),
            ),
        ),
        Lesson(
            "shapes-11", Txt("Fā, qāf and kāf", "ফা, ক্বাফ ও কাফ"),
            Txt("Count the dots on ف and ق. Find the small mark in ك.", "ف ও ق-এর বিন্দু গুনুন। ك-এর ভেতরের চিহ্ন খুঁজুন।"),
            listOf(
                see("ف"), see("ق"), see("ك"),
                which("ق", "ف", "ق", "ك"),
                which("ك", "ل", "ق", "ك"),
                tap("Tap the letter with 2 dots.", "২ বিন্দুর হরফে ট্যাপ করুন।", "فَوْقَ", "This is ق. The first letter has a similar loop but 1 dot, so it is ف.", "এটি ق। প্রথম হরফের ফাঁস প্রায় একই, তবে ১ বিন্দু, তাই সেটি ف।", focus("ق")),
                hear("ك", "ف", "ك", "ل"),
            ),
        ),
        Lesson(
            "shapes-12", Txt("Round letters and hamzah", "গোল হরফ ও হামযা"),
            Txt("Know م ه و and the tiny ء.", "م ه و এবং ছোট ء চিনুন।"),
            listOf(
                see("م"), see("ه"), see("و"), see("ء"),
                which("و", "م", "و", "ه"),
                nameMatch("م", "ه", "و", "ء"),
                tap("Tap both mīm letters.", "দুটি মীমেই ট্যাপ করুন।", "مَعَكُمْ", "The first and last letters are mīm. Each is a small knot with no dot.", "প্রথম ও শেষ হরফ মীম। প্রতিটি ছোট গিঁট, বিন্দু নেই।", focus("م"), focus("م", 1)),
                hear("ه", "م", "ه", "و"),
            ),
        ),
    ),
)

private fun joiningStage() = Stage(
    id = "letter-joining",
    title = Txt("Letters join into words", "হরফ জুড়ে শব্দ"),
    summary = Txt("See how a letter changes at the start, middle and end of a word.", "শব্দের শুরু, মাঝে ও শেষে হরফ কীভাবে বদলায় দেখুন।"),
    lessons = listOf(
        Lesson(
            "joining-1", Txt("Four places, one letter", "এক হরফ, চার জায়গা"),
            Txt("Know the start, middle and end form of a letter.", "হরফের শুরু, মাঝ ও শেষের রূপ চিনুন।"),
            listOf(
                Teach(
                    Txt("Bā in four places", "চার জায়গায় বা"),
                    Txt("From the right: alone, start, middle, end. The bowl shrinks. The dot below stays.", "ডান থেকে: একা, শুরু, মাঝ, শেষ। বাটি ছোট হয়। নিচের বিন্দু থাকে।"),
                    arabic = "ب  بـ  ـبـ  ـب",
                ),
                Teach(
                    Txt("Look for the joining line", "জোড়ার দাগ দেখুন"),
                    Txt("A start form has a line on its left. A middle form has a line on both sides.", "শুরুর রূপে বাঁ পাশে দাগ থাকে। মাঝের রূপে দুই পাশেই দাগ থাকে।"),
                    arabic = "بـ  ـبـ",
                ),
                Choose(
                    Txt("Which form goes in the middle of a word?", "শব্দের মাঝে কোন রূপটি বসে?"),
                    listOf(
                        arabicOption("بـ", "This joins only on its left, so it starts a word.", "এটি শুধু বাঁ পাশে জোড়ে, তাই শব্দের শুরুতে বসে।"),
                        arabicOption("ـب", "This joins only on its right, so it ends a word.", "এটি শুধু ডান পাশে জোড়ে, তাই শব্দের শেষে বসে।"),
                        arabicOption("ـبـ", "Yes. It joins on both sides, so letters fit before and after it.", "হ্যাঁ। এটি দুই পাশেই জোড়ে, তাই আগে ও পরে হরফ বসতে পারে।"),
                    ),
                    correct = 2,
                ),
                Match(
                    Txt("Match each form to its place.", "রূপের সঙ্গে জায়গা মেলান।"),
                    listOf(
                        Example("سـ", Txt("Start", "শুরু")),
                        Example("ـسـ", Txt("Middle", "মাঝ")),
                        Example("ـس", Txt("End", "শেষ")),
                    ),
                ),
                Build(
                    Txt("Put the letters of بَيْنَ in reading order.", "بَيْنَ শব্দের হরফগুলো পড়ার ক্রমে সাজান।"),
                    listOf("ب", "ي", "ن"),
                    Txt("From the right: ب has 1 dot below, ي has 2 below, ن has 1 above.", "ডান থেকে: ب-এর নিচে ১ বিন্দু, ي-এর নিচে ২, ن-এর ওপরে ১।"),
                ),
            ),
        ),
        Lesson(
            "joining-2", Txt("Six letters that stop the join", "যে ছয় হরফে জোড়া থামে"),
            Txt("Know why some words have a gap inside.", "কিছু শব্দের ভেতরে ফাঁক কেন থাকে জানুন।"),
            listOf(
                Teach(
                    Txt("They never join on the left", "এরা বাঁ পাশে জোড়ে না"),
                    Txt("These six letters join only the letter before them. A small gap always follows.", "এই ছয় হরফ শুধু আগের হরফের সঙ্গে জোড়ে। এদের পরে সব সময় ছোট ফাঁক থাকে।"),
                    arabic = "ا  د  ذ  ر  ز  و",
                ),
                Teach(
                    Txt("A gap inside one word", "এক শব্দের ভেতরে ফাঁক"),
                    Txt("See the gap after د. This is still one word.", "د-এর পরে ফাঁক দেখুন। তবু এটি একটিই শব্দ।"),
                    arabic = "دِينِ", spans = listOf(focus("د")), word = "109:6:4",
                ),
                Choose(
                    Txt("Which letter leaves a gap after it?", "কোন হরফের পরে ফাঁক থাকে?"),
                    listOf(
                        arabicOption("س", "Sīn joins the next letter: سـ. It leaves no gap.", "সীন পরের হরফে জোড়ে: سـ। ফাঁক থাকে না।"),
                        arabicOption("ر", "Yes. Rā is one of the six, so it stops the join.", "হ্যাঁ। রা ছয় হরফের একটি, তাই এখানে জোড়া থামে।"),
                        arabicOption("ل", "Lām joins the next letter: لـ. It leaves no gap.", "লাম পরের হরফে জোড়ে: لـ। ফাঁক থাকে না।"),
                    ),
                    correct = 1,
                ),
                tap("Tap the 2 letters that leave a gap after them.", "যে ২টি হরফের পরে ফাঁক আছে সেগুলোতে ট্যাপ করুন।", "رَسُولُ", "ر and و are two of the six. The letter س joins و, so it leaves no gap.", "ر ও و ছয় হরফের দুটি। س পরের و-এর সঙ্গে জোড়ে, তাই ফাঁক নেই।", focus("ر"), focus("و")),
                Build(
                    Txt("Put the letters of صُدُورِ in reading order.", "صُدُورِ শব্দের হরফগুলো পড়ার ক্রমে সাজান।"),
                    listOf("ص", "د", "و", "ر"),
                    Txt("ص joins د. After that د, و and ر all stop the join, so each stands apart.", "ص জোড়ে د-এর সঙ্গে। এরপর د, و ও ر তিনটিতেই জোড়া থামে, তাই আলাদা থাকে।"),
                ),
            ),
        ),
        Lesson(
            "joining-3", Txt("Small teeth: trust the dots", "ছোট দাঁত: বিন্দুই চেনায়"),
            Txt("Tell joined ب ت ث ن ي apart.", "যুক্ত অবস্থায় ب ت ث ن ي আলাদা করুন।"),
            listOf(
                Teach(
                    Txt("The same small tooth", "একই ছোট দাঁত"),
                    Txt("At the start of a word these five look the same. Count the dots, then see if they are above or below.", "শব্দের শুরুতে এই পাঁচটি একই দেখায়। বিন্দু গুনুন, তারপর দেখুন ওপরে না নিচে।"),
                    arabic = "بـ  تـ  ثـ  نـ  يـ",
                ),
                Match(
                    Txt("Match each start form to its name.", "শুরুর রূপের সঙ্গে নাম মেলান।"),
                    listOf(
                        Example("بـ", letter("ب").name),
                        Example("تـ", letter("ت").name),
                        Example("نـ", letter("ن").name),
                        Example("يـ", letter("ي").name),
                    ),
                ),
                Choose(
                    Txt("Which start form is yā?", "ইয়ার শুরুর রূপ কোনটি?"),
                    listOf(
                        arabicOption("تـ", "This is tā. It has 2 dots, but they are above.", "এটি তা। ২ বিন্দু আছে, কিন্তু ওপরে।"),
                        arabicOption("يـ", "Yes, this is yā. Its 2 dots are below.", "হ্যাঁ, এটি ইয়া। এর ২ বিন্দু নিচে।"),
                        arabicOption("بـ", "This is bā. It has only 1 dot below.", "এটি বা। নিচে মাত্র ১ বিন্দু।"),
                    ),
                    correct = 1,
                ),
                Choose(
                    Txt("Which letters make this word?", "এই শব্দে কোন কোন হরফ আছে?"),
                    listOf(
                        arabicOption("ت ي ن", "The first letter would need 2 dots above. Here it has 1 dot below.", "তাহলে প্রথম হরফের ওপরে ২ বিন্দু থাকত। এখানে নিচে ১ বিন্দু।"),
                        arabicOption("ب ن ي", "The last two are swapped. The middle letter has 2 dots below, so it is ي.", "শেষ দুটি উল্টে গেছে। মাঝের হরফের নিচে ২ বিন্দু, তাই সেটি ي।"),
                        arabicOption("ب ي ن", "Yes. 1 dot below, then 2 below, then 1 above.", "হ্যাঁ। নিচে ১ বিন্দু, তারপর নিচে ২, তারপর ওপরে ১।"),
                    ),
                    correct = 2, arabic = "بَيْنَ", word = "2:255:29",
                ),
                tap("Tap the bā.", "বা-তে ট্যাপ করুন।", "نَعْبُدُ", "Bā is the tooth with 1 dot below. The first letter has 1 dot above, so it is ن.", "যে দাঁতের নিচে ১ বিন্দু সেটি বা। প্রথম হরফের ওপরে ১ বিন্দু, তাই সেটি ن।", focus("ب")),
            ),
        ),
        Lesson(
            "joining-4", Txt("Letters that change a lot", "যেসব হরফ বেশি বদলায়"),
            Txt("Spot ع ه ك inside a word.", "শব্দের ভেতরে ع ه ك চিনুন।"),
            listOf(
                Teach(
                    Txt("ʿAyn closes in the middle", "মাঝে আইনের মুখ বন্ধ হয়"),
                    Txt("At the start the hook is open. In the middle its top becomes small and closed.", "শুরুতে হুকটি খোলা। মাঝে ওপরের অংশ ছোট ও বন্ধ হয়ে যায়।"),
                    arabic = "عـ  ـعـ  ـع",
                    examples = listOf(word("نَعْبُدُ", "1:5:2", "ʿayn in the middle", "মাঝে আইন", "ع")),
                ),
                Teach(
                    Txt("Hā has several looks", "ছোট হা-এর কয়েক রূপ"),
                    Txt("At the start you see two loops. At the end you see one small closed loop.", "শুরুতে দুটি ফাঁস দেখা যায়। শেষে একটি ছোট বন্ধ ফাঁস।"),
                    arabic = "هـ  ـهـ  ـه",
                    examples = listOf(word("وَجْهُ", "55:27:2", "hā at the end", "শেষে ছোট হা", "ه")),
                ),
                Teach(
                    Txt("Kāf grows an arm", "কাফের বাহু"),
                    Txt("At the start and in the middle, a slanted arm sits on top. At the end, a small mark sits inside.", "শুরুতে ও মাঝে ওপরে হেলানো বাহু থাকে। শেষে ভেতরে ছোট চিহ্ন থাকে।"),
                    arabic = "كـ  ـكـ  ـك",
                    examples = listOf(word("كَيْفَ", "2:28:1", "kāf at the start", "শুরুতে কাফ", "ك")),
                ),
                Choose(
                    Txt("Which one is ʿayn in the middle?", "মাঝের আইন কোনটি?"),
                    listOf(
                        arabicOption("ـعـ", "Yes. The top is small and closed, and there is no dot.", "হ্যাঁ। ওপরের অংশ ছোট ও বন্ধ, বিন্দু নেই।"),
                        arabicOption("ـغـ", "This is ghayn. It has 1 dot above.", "এটি গাইন। ওপরে ১ বিন্দু।"),
                        arabicOption("ـفـ", "This is fā. Its loop is round, and it has 1 dot above.", "এটি ফা। এর ফাঁস গোল, ওপরে ১ বিন্দু।"),
                    ),
                    correct = 0,
                ),
                Match(
                    Txt("Match each form of hā to its place.", "ছোট হা-এর রূপের সঙ্গে জায়গা মেলান।"),
                    listOf(
                        Example("هـ", Txt("Start", "শুরু")),
                        Example("ـهـ", Txt("Middle", "মাঝ")),
                        Example("ـه", Txt("End", "শেষ")),
                    ),
                ),
                Build(
                    Txt("Put the letters of عَلِيمٌ in reading order.", "عَلِيمٌ শব্দের হরফগুলো পড়ার ক্রমে সাজান।"),
                    listOf("ع", "ل", "ي", "م"),
                    Txt("From the right: the open hook, the tall line, the tooth with 2 dots below, then the knot.", "ডান থেকে: খোলা হুক, লম্বা দাগ, নিচে ২ বিন্দুর দাঁত, তারপর গিঁট।"),
                ),
            ),
        ),
        Lesson(
            "joining-5", Txt("Three special shapes", "তিনটি বিশেষ রূপ"),
            Txt("Read لا, ة and ى.", "لا, ة ও ى চিনে পড়ুন।"),
            listOf(
                Teach(
                    Txt("Lām and alif together", "লাম ও আলিফ একসঙ্গে"),
                    Txt("When ا follows ل, they lean into one shape. It is still two letters: lā.", "ل-এর পরে ا এলে দুটি মিলে এক রূপ হয়। তবু হরফ দুটিই: লা।"),
                    arabic = "لَا", word = "2:2:3",
                ),
                Teach(
                    Txt("Round tā", "গোল তা"),
                    Txt("This looks like a final hā with 2 dots above. Say t when you read on. Say a soft h when you stop.", "দেখতে শেষের ছোট হা-এর মতো, ওপরে ২ বিন্দু। মিলিয়ে পড়লে ত। থামলে হালকা হ।"),
                    arabic = "لَيْلَةُ", spans = listOf(focus("ة")), word = "97:3:1",
                ),
                Teach(
                    Txt("Alif that looks like yā", "ইয়ার মতো দেখতে আলিফ"),
                    Txt("This tail has no dots. Here it is read as a long ā, like alif.", "এই লেজে বিন্দু নেই। এখানে এটি আলিফের মতো টেনে আ পড়তে হয়।"),
                    arabic = "عَلَىٰ", spans = listOf(focus("ى")), word = "2:5:2",
                ),
                Choose(
                    Txt("Which one is round tā?", "গোল তা কোনটি?"),
                    listOf(
                        arabicOption("ه", "This is hā. It has no dots above.", "এটি ছোট হা। ওপরে বিন্দু নেই।"),
                        arabicOption("ة", "Yes. It is a small closed circle with 2 dots above.", "হ্যাঁ। ছোট বন্ধ গোল, ওপরে ২ বিন্দু।"),
                        arabicOption("ت", "This is the ordinary tā. Its 2 dots sit over a wide bowl.", "এটি সাধারণ তা। ২ বিন্দু চওড়া বাটির ওপরে।"),
                    ),
                    correct = 1,
                ),
                Match(
                    Txt("Match each shape to how it is read.", "রূপের সঙ্গে পড়ার নিয়ম মেলান।"),
                    listOf(
                        Example("لا", Txt("Two letters: l and long ā", "দুই হরফ: ল ও লম্বা আ")),
                        Example("ة", Txt("t when you read on, soft h when you stop", "মিলিয়ে পড়লে ত, থামলে হালকা হ")),
                        Example("ى", Txt("Long ā with no dots", "বিন্দু নেই, লম্বা আ")),
                    ),
                ),
                Listen(
                    listOf(
                        word("لَا", "2:2:3", "lā · no, not", "লা · না"),
                        word("عَلَىٰ", "2:5:2", "ʿalā · on", "আলা · ওপরে"),
                        word("إِلَىٰ", "2:14:9", "ilā · to", "ইলা · দিকে"),
                    ),
                    correct = 1,
                    why = Txt("You heard ʿa, then a long lā. The word that starts with i is إِلَىٰ.", "প্রথমে আইনে যবর, তারপর টানা লা শুনেছেন। ই দিয়ে শুরু শব্দটি إِلَىٰ।"),
                ),
            ),
        ),
    ),
)

/** One syllable spelled aloud: name the letter, name the mark, then read them together. */
private fun spell(arabic: String, en: String, bn: String, hue: Hue, mark: String) =
    Example(arabic, Txt(en, bn), listOf(Span(mark, hue)))

private fun marksStage() = Stage(
    id = "letter-marks",
    title = Txt("Marks give the letters sound", "হরকত দিয়ে হরফ পড়ি"),
    summary = Txt("Spell each part aloud first. Then read it whole.", "আগে বানান করে বলুন। তারপর একসঙ্গে পড়ুন।"),
    lessons = listOf(
        Lesson(
            "marks-1", Txt("Zabar: short a", "যবর"),
            Txt("Read a letter with a line above it.", "ওপরে দাগ থাকা হরফ পড়ুন।"),
            listOf(
                Teach(
                    Txt("A small line above", "ওপরে ছোট দাগ"),
                    Txt("This line is called zabar, or fatḥah. It gives a short a. Do not stretch it.", "এই দাগের নাম যবর। হরফের সঙ্গে ছোট আ যোগ হয়। টানবেন না।"),
                    arabic = "بَ", spans = listOf(Span("بَ", Hue.FATHA)),
                ),
                Teach(
                    Txt("Spell it, then read it", "বানান করুন, তারপর পড়ুন"),
                    Txt("Say the letter name. Say the mark name. Then say the sound.", "হরফের নাম বলুন। হরকতের নাম বলুন। তারপর ধ্বনিটি পড়ুন।"),
                    examples = listOf(
                        spell("بَ", "bā, zabar: ba", "বা যবর বা", Hue.FATHA, "بَ"),
                        spell("تَ", "tā, zabar: ta", "তা যবর তা", Hue.FATHA, "تَ"),
                        spell("مَ", "mīm, zabar: ma", "মীম যবর মা", Hue.FATHA, "مَ"),
                    ),
                ),
                Teach(
                    Txt("Three zabars in one word", "এক শব্দে তিন যবর"),
                    Txt("ḥā, zabar: ḥa. sīn, zabar: sa. dāl, zabar: da. Together: ḥasada.", "বড় হা যবর হা। সীন যবর সা। দাল যবর দা। একসঙ্গে: হাসাদা।"),
                    arabic = "حَسَدَ", word = "113:5:5",
                    spans = listOf(Span("حَ", Hue.FATHA), Span("سَ", Hue.FATHA), Span("دَ", Hue.FATHA)),
                ),
                Choose(
                    Txt("nūn, zabar: which one?", "নূন যবর: কোনটি?"),
                    listOf(
                        arabicOption("نِ", "The line is below, so this is ni.", "দাগ নিচে, তাই এটি নি।"),
                        arabicOption("نَ", "Yes. The line is above, so this is na.", "হ্যাঁ। দাগ ওপরে, তাই এটি না।"),
                        arabicOption("بَ", "The line is above, but the letter is bā. This is ba.", "দাগ ওপরে ঠিকই, কিন্তু হরফটি বা। এটি বা যবর বা।"),
                    ),
                    correct = 1,
                ),
                Speak("حَسَدَ", Txt("Spell the three parts slowly. Then read them in three equal beats.", "তিনটি অংশ ধীরে বানান করুন। তারপর সমান তালে তিন অংশ পড়ুন।"), "113:5:5"),
            ),
        ),
        Lesson(
            "marks-2", Txt("Zer: short i", "যের"),
            Txt("Read a letter with a line below it.", "নিচে দাগ থাকা হরফ পড়ুন।"),
            listOf(
                Teach(
                    Txt("A small line below", "নিচে ছোট দাগ"),
                    Txt("This line is called zer, or kasrah. It gives a short i, as in sit.", "এই দাগের নাম যের। হরফের সঙ্গে ছোট ই যোগ হয়। টানবেন না।"),
                    arabic = "بِ", spans = listOf(Span("بِ", Hue.KASRA)),
                ),
                Teach(
                    Txt("Spell it, then read it", "বানান করুন, তারপর পড়ুন"),
                    Txt("Look below the letter first.", "আগে হরফের নিচে দেখুন।"),
                    examples = listOf(
                        spell("بِ", "bā, zer: bi", "বা যের বি", Hue.KASRA, "بِ"),
                        spell("تِ", "tā, zer: ti", "তা যের তি", Hue.KASRA, "تِ"),
                        spell("مِ", "mīm, zer: mi", "মীম যের মি", Hue.KASRA, "مِ"),
                    ),
                ),
                Teach(
                    Txt("Zabar and zer together", "যবর ও যের একসঙ্গে"),
                    Txt("mīm, zabar: ma. lām, zer: li. kāf, zer: ki. Together: maliki.", "মীম যবর মা। লাম যের লি। কাফ যের কি। একসঙ্গে: মালিকি।"),
                    arabic = "مَلِكِ", word = "114:2:1",
                    spans = listOf(Span("مَ", Hue.FATHA), Span("لِ", Hue.KASRA), Span("كِ", Hue.KASRA)),
                ),
                Tap(
                    Txt("Tap the 2 letters with zer.", "যের আছে এমন ২টি হরফে ট্যাপ করুন।"), "مَلِكِ",
                    listOf(Span("لِ", Hue.KASRA), Span("كِ", Hue.KASRA)),
                    Txt("ل and ك have a line below. م has its line above, so it has zabar.", "ل ও ك-এর নিচে দাগ। م-এর দাগ ওপরে, তাই সেটিতে যবর।"),
                ),
                Speak("مَلِكِ", Txt("Read ma, li, ki. Keep all three short.", "মা, লি, কি পড়ুন। তিনটিই ছোট রাখুন।"), "114:2:1"),
            ),
        ),
        Lesson(
            "marks-3", Txt("Pesh: short u", "পেশ"),
            Txt("Read a letter with a small curl above it.", "ওপরে ছোট বাঁক থাকা হরফ পড়ুন।"),
            listOf(
                Teach(
                    Txt("A small curl above", "ওপরে ছোট বাঁক"),
                    Txt("This curl is called pesh, or ḍammah. It gives a short u, as in put. Round your lips.", "এই বাঁকের নাম পেশ। হরফের সঙ্গে ছোট উ যোগ হয়। ঠোঁট গোল করুন।"),
                    arabic = "بُ", spans = listOf(Span("بُ", Hue.DAMMA)),
                ),
                Teach(
                    Txt("Spell it, then read it", "বানান করুন, তারপর পড়ুন"),
                    Txt("The curl looks like a tiny و.", "বাঁকটি দেখতে ছোট و-এর মতো।"),
                    examples = listOf(
                        spell("بُ", "bā, pesh: bu", "বা পেশ বু", Hue.DAMMA, "بُ"),
                        spell("تُ", "tā, pesh: tu", "তা পেশ তু", Hue.DAMMA, "تُ"),
                        spell("مُ", "mīm, pesh: mu", "মীম পেশ মু", Hue.DAMMA, "مُ"),
                    ),
                ),
                Match(
                    Txt("Match each one to its spelling.", "হরফের সঙ্গে বানান মেলান।"),
                    listOf(
                        Example("سَ", Txt("sīn, zabar: sa", "সীন যবর সা")),
                        Example("سِ", Txt("sīn, zer: si", "সীন যের সি")),
                        Example("سُ", Txt("sīn, pesh: su", "সীন পেশ সু")),
                    ),
                ),
                Teach(
                    Txt("Read a word", "একটি শব্দ পড়ুন"),
                    Txt("hā, pesh: hu. wāw, zabar: wa. Together: huwa.", "ছোট হা পেশ হু। ওয়াও যবর ওয়া। একসঙ্গে: হুওয়া।"),
                    arabic = "هُوَ", spans = listOf(Span("هُ", Hue.DAMMA), Span("وَ", Hue.FATHA)), word = "112:1:2",
                ),
                Speak("هُوَ", Txt("Round the lips on hu. Open them on wa.", "হু পড়তে ঠোঁট গোল করুন। ওয়া পড়তে ঠোঁট খুলুন।"), "112:1:2"),
            ),
        ),
        Lesson(
            "marks-4", Txt("Jazm: no vowel", "জযম"),
            Txt("Close one letter onto the letter before it.", "এক হরফ আগের হরফের সঙ্গে মিলিয়ে পড়ুন।"),
            listOf(
                Teach(
                    Txt("The letter has no vowel", "হরফে স্বর নেই"),
                    Txt("This sign is called jazm, or sukūn. The letter has no a, i or u. Join it to the letter before.", "এই চিহ্নের নাম জযম। হরফে আ, ই বা উ যোগ হয় না। আগের হরফের সঙ্গে মিলিয়ে পড়ুন।"),
                    arabic = "بَمْ", spans = listOf(Span("مْ", Hue.SUKUN)),
                ),
                Teach(
                    Txt("Spell two letters together", "দুই হরফ মিলিয়ে বানান"),
                    Txt("Say both letter names, then the mark, then read them as one.", "দুই হরফের নাম বলুন, তারপর হরকত, তারপর একসঙ্গে পড়ুন।"),
                    examples = listOf(
                        spell("بَمْ", "bā mīm, zabar: bam", "বা মীম যবর বাম্", Hue.SUKUN, "مْ"),
                        spell("مِنْ", "mīm nūn, zer: min", "মীম নূন যের মিন্", Hue.SUKUN, "نْ"),
                        spell("هُمْ", "hā mīm, pesh: hum", "ছোট হা মীম পেশ হুম্", Hue.SUKUN, "مْ"),
                    ),
                ),
                Teach(
                    Txt("Read a word", "একটি শব্দ পড়ুন"),
                    Txt("qāf lām, pesh: qul. Stop on l. Add no vowel after it.", "ক্বাফ লাম পেশ ক্বুল্। ল্-এ থামুন। পরে কোনো স্বর যোগ করবেন না।"),
                    arabic = "قُلْ", spans = listOf(Span("لْ", Hue.SUKUN)), word = "112:1:1",
                ),
                Choose(
                    Txt("lām mīm, zabar: which one?", "লাম মীম যবর: কোনটি?"),
                    listOf(
                        arabicOption("لَمَ", "Here mīm has zabar, so you read two parts: la-ma.", "এখানে মীমে যবর, তাই দুই অংশ: লা-মা।"),
                        arabicOption("لِمْ", "Here lām has zer, so this is lim.", "এখানে লামে যের, তাই এটি লিম্।"),
                        arabicOption("لَمْ", "Yes. Lām has zabar and mīm has jazm: lam.", "হ্যাঁ। লামে যবর, মীমে জযম: লাম্।"),
                    ),
                    correct = 2,
                ),
                Speak("قُلْ", Txt("Read it in one beat. If you hear qulu, remove the last vowel.", "এক তালে পড়ুন। ক্বুলু শোনা গেলে শেষের উ বাদ দিন।"), "112:1:1"),
            ),
        ),
        Lesson(
            "marks-5", Txt("Tashdeed: say it twice", "তাশদীদ"),
            Txt("Hold a doubled letter, then release it.", "দ্বিগুণ হরফ ধরে রেখে তারপর ছাড়ুন।"),
            listOf(
                Teach(
                    Txt("One letter, two jobs", "এক হরফ, দুই কাজ"),
                    Txt("This sign is called tashdeed, or shaddah. First close on the letter. Then open it with its own vowel.", "এই চিহ্নের নাম তাশদীদ। প্রথমে হরফটিতে মিলিয়ে থামুন। তারপর তার নিজের হরকতে পড়ুন।"),
                    arabic = "رَبِّ", spans = listOf(Span("ب", Hue.SHADDA)), word = "1:2:3",
                ),
                Teach(
                    Txt("Spell the two halves", "দুই ভাগে বানান"),
                    Txt("rā bā, zabar: rab. bā, zer: bi. Together: rabbi.", "রা বা যবর রাব্। বা যের বি। একসঙ্গে: রাব্বি।"),
                    examples = listOf(
                        spell("رَبْ", "rā bā, zabar: rab", "রা বা যবর রাব্", Hue.SUKUN, "بْ"),
                        spell("بِ", "bā, zer: bi", "বা যের বি", Hue.KASRA, "بِ"),
                        word("رَبِّ", "1:2:3", "together: rabbi", "একসঙ্গে: রাব্বি"),
                    ),
                ),
                Choose(
                    Txt("How do you split this word?", "শব্দটি কীভাবে ভাগ করবেন?"),
                    listOf(
                        arabicOption("رَ بِ", "This has only one b. The tashdeed asks for two.", "এখানে একটি ব। তাশদীদ থাকলে দুবার পড়তে হয়।"),
                        arabicOption("رَبْ بِ", "Yes. The first b closes, and the second opens with i.", "হ্যাঁ। প্রথম ব বন্ধ হয়, দ্বিতীয়টি ই দিয়ে খোলে।"),
                        arabicOption("رَبْ بَ", "The second b has zabar here. In the word it has zer.", "এখানে দ্বিতীয় ব-এ যবর। শব্দটিতে আছে যের।"),
                    ),
                    correct = 1, arabic = "رَبِّ", word = "1:2:3",
                ),
                Speak("رَبِّ", Txt("Keep the lips shut for a moment on the double b. Then open to bi.", "দ্বিগুণ ব-এ ঠোঁট একটু বন্ধ রাখুন। তারপর বি পড়ুন।"), "1:2:3"),
            ),
        ),
        Lesson(
            "marks-6", Txt("Double marks: an, in, un", "দুই যবর, দুই যের, দুই পেশ"),
            Txt("Hear the n that a double mark adds.", "জোড়া হরকতে যে ন্ যোগ হয় তা শুনুন।"),
            listOf(
                Teach(
                    Txt("Two marks add an n", "দুই হরকতে ন্ যোগ হয়"),
                    Txt("A double mark adds n after the vowel. The n is heard but not written.", "জোড়া হরকতে স্বরের পরে ন্ শোনা যায়। এই ন্ লেখা থাকে না।"),
                    examples = listOf(
                        spell("بًا", "bā, two zabar: ban", "বা দুই যবর বান্", Hue.FOCUS, "ب"),
                        spell("بٍ", "bā, two zer: bin", "বা দুই যের বিন্", Hue.FOCUS, "ب"),
                        spell("بٌ", "bā, two pesh: bun", "বা দুই পেশ বুন্", Hue.FOCUS, "ب"),
                    ),
                ),
                Match(
                    Txt("Match each one to its spelling.", "হরফের সঙ্গে বানান মেলান।"),
                    listOf(
                        Example("مًا", Txt("mīm, two zabar: man", "মীম দুই যবর মান্")),
                        Example("مٍ", Txt("mīm, two zer: min", "মীম দুই যের মিন্")),
                        Example("مٌ", Txt("mīm, two pesh: mun", "মীম দুই পেশ মুন্")),
                    ),
                ),
                Teach(
                    Txt("Read a word", "একটি শব্দ পড়ুন"),
                    Txt("ʿayn, zabar: ʿa. lām, zabar: la. qāf, two zer: qin. Together: ʿalaqin.", "আইন যবর আ। লাম যবর লা। ক্বাফ দুই যের ক্বিন্। একসঙ্গে: আলাক্বিন্।"),
                    arabic = "عَلَقٍ", spans = listOf(focus("ق")), word = "96:2:4",
                ),
                Choose(
                    Txt("Which one ends in “un”?", "কোনটির শেষে উন্ শোনা যায়?"),
                    listOf(
                        arabicOption("دُ", "This has one pesh, so it is du with no n.", "এখানে এক পেশ, তাই দু। ন্ নেই।"),
                        arabicOption("دٍ", "This has two zer, so it is din.", "এখানে দুই যের, তাই দিন্।"),
                        arabicOption("دٌ", "Yes. Two pesh make dun.", "হ্যাঁ। দুই পেশে দুন্।"),
                    ),
                    correct = 2,
                ),
            ),
        ),
        Lesson(
            "marks-7", Txt("Long sounds", "টেনে পড়া"),
            Txt("Stretch a vowel for 2 counts.", "স্বর ২ হরকত টেনে পড়ুন।"),
            listOf(
                Teach(
                    Txt("Short and long", "ছোট ও লম্বা"),
                    Txt("Two short vowels take 2 counts. A long vowel takes the same time in one stretch.", "দুটি ছোট স্বর পড়তে ২ হরকত লাগে। লম্বা স্বর একটানে ততটা সময় নেয়।"),
                    examples = listOf(
                        spell("بَا", "bā alif, zabar: bā", "বা আলিফ যবর বা-", Hue.MADD_2, "ا"),
                        spell("بِي", "bā yā, zer: bī", "বা ইয়া যের বী", Hue.MADD_2, "ي"),
                        spell("بُو", "bā wāw, pesh: bū", "বা ওয়াও পেশ বূ", Hue.MADD_2, "و"),
                    ),
                ),
                Teach(
                    Txt("Standing zabar", "খাড়া যবর"),
                    Txt("This small upright line is a tiny alif. Stretch it for 2 counts: mīm, standing zabar: mā.", "এই ছোট খাড়া দাগটি ছোট আলিফ। ২ হরকত টানুন: মীম খাড়া যবর মা-।"),
                    arabic = "مَٰلِكِ", spans = listOf(Span("م", Hue.MADD_2)), word = "1:4:1",
                ),
                Listen(
                    listOf(
                        word("مَلِكِ", "114:2:1", "maliki · king", "মালিকি · অধিপতি"),
                        word("مَٰلِكِ", "1:4:1", "māliki · master", "মা-লিকি · মালিক"),
                    ),
                    correct = 1,
                    why = Txt("The first part is stretched: mā. That is the standing zabar. The other word starts with a short ma.", "প্রথম অংশ টানা হয়েছে: মা-। এটি খাড়া যবর। অন্য শব্দের মা ছোট।"),
                ),
                Teach(
                    Txt("A long u in a word", "শব্দে লম্বা উ"),
                    Txt("hamzah, zabar: a. ʿayn wāw, pesh: ʿū. dhāl, pesh: dhu. Together: aʿūdhu.", "হামযা যবর আ। আইন ওয়াও পেশ ঊ। যাল পেশ যু। একসঙ্গে: আঊযু।"),
                    arabic = "أَعُوذُ", spans = listOf(Span("و", Hue.MADD_2)), word = "113:1:2",
                ),
                Choose(
                    Txt("Which part do you stretch?", "কোন অংশ টেনে পড়বেন?"),
                    listOf(
                        arabicOption("أَ", "This has only zabar. Keep it short.", "এখানে শুধু যবর। ছোট করে পড়ুন।"),
                        arabicOption("عُو", "Yes. Pesh followed by a bare و makes a long ū.", "হ্যাঁ। পেশের পরে খালি و এলে উ লম্বা হয়।"),
                        arabicOption("ذُ", "This has only pesh, with no و after it. Keep it short.", "এখানে শুধু পেশ, পরে و নেই। ছোট করে পড়ুন।"),
                    ),
                    correct = 1, arabic = "أَعُوذُ", word = "113:1:2",
                ),
                Speak("أَعُوذُ", Txt("Tap a finger twice while you hold ʿū. Keep the first and last parts short.", "ঊ টানার সময় আঙুলে দুবার টোকা দিন। প্রথম ও শেষ অংশ ছোট রাখুন।"), "113:1:2"),
            ),
        ),
    ),
)

private fun mouthStage() = Stage(
    id = "letter-mouth",
    title = Txt("Where each sound is made", "মাখরাজ: কোন হরফ কোথা থেকে"),
    summary = Txt("Move from the lips to the throat, then to the tongue. Feel each spot.", "ঠোঁট থেকে গলা, তারপর জিহ্বা। প্রতিটি জায়গা অনুভব করুন।"),
    lessons = listOf(
        Lesson(
            "mouth-1", Txt("The lips", "ঠোঁট"),
            Txt("Say ب م و ف with the right lip movement.", "ঠোঁট ঠিকভাবে নেড়ে ب م و ف পড়ুন।"),
            listOf(
                Teach(
                    Txt("What is a makhraj?", "মাখরাজ কী?"),
                    Txt("A makhraj is the spot where a sound comes out. Find the spot first, then say the letter.", "যে জায়গা থেকে হরফের ধ্বনি বের হয় তাকে মাখরাজ বলে। আগে জায়গা ঠিক করুন, তারপর হরফ পড়ুন।"),
                    arabic = "ب  م  و  ف", place = Place.LIPS,
                ),
                say("ب"), say("م"), say("و"), say("ف"),
                Match(
                    Txt("Match each letter to what the lips do.", "হরফের সঙ্গে ঠোঁটের কাজ মেলান।"),
                    listOf(
                        Example("ب", Txt("Press shut, then open", "চেপে মেলে, তারপর খোলে")),
                        Example("م", Txt("Close lightly, sound through the nose", "আলতো মেলে, আওয়াজ নাক দিয়ে")),
                        Example("و", Txt("Go round, never close", "গোল হয়, পুরো মেলে না")),
                        Example("ف", Txt("Lower lip touches the upper teeth", "নিচের ঠোঁট ওপরের দাঁতে লাগে")),
                    ),
                ),
                hear("م", "ب", "م", "و"),
                speak("ف", Txt("Rest the lower lip on the upper teeth. If both lips meet, start again.", "নিচের ঠোঁট ওপরের দাঁতে রাখুন। দুই ঠোঁট মিলে গেলে আবার শুরু করুন।")),
            ),
        ),
        Lesson(
            "mouth-2", Txt("Deep throat and open mouth", "গলার নিচ ও খোলা মুখ"),
            Txt("Feel the difference between ء, ه and ا.", "ء, ه ও ا-এর পার্থক্য অনুভব করুন।"),
            listOf(
                say("ء"), say("ه"), say("ا"),
                Choose(
                    Txt("Which one blocks the throat for a moment?", "কোনটিতে গলা এক মুহূর্ত বন্ধ হয়?"),
                    listOf(
                        arabicOption("ا", "Alif flows freely. Nothing closes.", "আলিফে স্বর খোলা থাকে। কিছুই বন্ধ হয় না।"),
                        arabicOption("ء", "Yes. The deep throat closes, then opens.", "হ্যাঁ। গলার নিচের অংশ বন্ধ হয়ে আবার খোলে।"),
                        arabicOption("ه", "Hā is a gentle breath. The throat stays open.", "ছোট হা আলতো শ্বাস। গলা খোলা থাকে।"),
                    ),
                    correct = 1,
                ),
                where("ه", Place.THROAT_TOP, Place.THROAT_DEEP, Place.LIPS),
                hear("ء", "ه", "ء", "ي"),
                speak("ه", Txt("Hold a hand before your mouth. You should feel soft, warm breath on ه.", "মুখের সামনে হাত রাখুন। ه পড়ার সময় হালকা গরম শ্বাস হাতে লাগবে।")),
            ),
        ),
        Lesson(
            "mouth-3", Txt("Middle of the throat", "গলার মাঝের অংশ"),
            Txt("Say ع with voice and ح with breath only.", "ع স্বরসহ, ح শুধু শ্বাসে পড়ুন।"),
            listOf(
                Teach(
                    Txt("One spot, two letters", "এক জায়গা, দুই হরফ"),
                    Txt("Put a hand on your throat. It hums for ع. It does not hum for ح.", "গলায় হাত রাখুন। ع পড়লে গলা কাঁপে। ح পড়লে কাঁপে না।"),
                    arabic = "ع  ح", place = Place.THROAT_MIDDLE,
                ),
                say("ع"), say("ح"),
                where("ح", Place.THROAT_MIDDLE, Place.THROAT_DEEP, Place.TONGUE_BACK),
                Listen(
                    listOf(
                        word("أَلِيمٍ", "67:28:15", "alīmin · painful", "আলীমিন · যন্ত্রণাদায়ক"),
                        word("عَلِيمٌ", "12:6:24", "ʿalīmun · all-knowing", "আলীমুন · সর্বজ্ঞ", "ع"),
                    ),
                    correct = 1,
                    why = Txt("The word starts with a squeeze in the throat, so it is ع. The other word starts with the short catch of hamzah.", "শব্দের শুরুতে গলা চেপে স্বর এসেছে, তাই এটি ع। অন্য শব্দটি হামযার ছোট বাধা দিয়ে শুরু।"),
                ),
                speak("ح", Txt("Breathe as if you are fogging a mirror. Keep the voice off until the vowel.", "আয়না ঝাপসা করার মতো শ্বাস ছাড়ুন। যবর আসার আগে স্বর দেবেন না।")),
                speak("ع", Txt("Squeeze the throat gently and keep the voice on. If the sound stops, you said hamzah.", "গলা আলতো চেপে স্বর চালু রাখুন। আওয়াজ থেমে গেলে হামযা হয়ে যায়।")),
            ),
        ),
        Lesson(
            "mouth-4", Txt("Top of the throat", "গলার ওপরের অংশ"),
            Txt("Say غ with voice and خ with air only.", "غ স্বরসহ, خ শুধু বাতাসে পড়ুন।"),
            listOf(
                say("خ"), say("غ"),
                Choose(
                    Txt("Your throat hums on one of these. Which one?", "কোনটি পড়লে গলা কাঁপে?"),
                    listOf(
                        arabicOption("خ", "Khā is only scraping air. The throat does not hum.", "খা-তে শুধু বাতাস ঘষে বের হয়। গলা কাঁপে না।"),
                        arabicOption("غ", "Yes. Ghayn uses the voice, so you feel a hum.", "হ্যাঁ। গাইনে স্বর লাগে, তাই গলা কাঁপে।"),
                        arabicOption("ح", "Ḥā is only breath, from the middle of the throat. There is no hum.", "বড় হা শুধু শ্বাস, গলার মাঝ থেকে। গলা কাঁপে না।"),
                    ),
                    correct = 1,
                ),
                where("خ", Place.THROAT_MIDDLE, Place.TONGUE_MIDDLE, Place.THROAT_TOP),
                Listen(
                    listOf(
                        word("غَيْرِ", "1:7:5", "ghayri · other than", "গাইরি · ছাড়া, ভিন্ন", "غ"),
                        word("خَيْرُ", "98:7:8", "khayru · best", "খাইরু · সেরা", "خ"),
                        word("حَيْثُ", "12:56:8", "ḥaythu · where", "হাইছু · যেখানে", "ح"),
                    ),
                    correct = 0,
                    why = Txt("The word starts with a voiced gargle, so it is غ. خ is a scrape of air, and ح is smooth breath.", "শব্দের শুরুতে স্বরসহ গড়গড়ার মতো ধ্বনি, তাই এটি غ। خ-তে বাতাস ঘষে, ح-তে শ্বাস মসৃণ।"),
                ),
                speak("خ", Txt("Let the air scrape and keep moving. If it stops, it becomes k.", "বাতাস ঘষে বের হতে দিন, থামাবেন না। থামলে ক বা বাংলা খ হয়ে যায়।")),
            ),
        ),
        Lesson(
            "mouth-5", Txt("Back and middle of the tongue", "জিহ্বার গোড়া ও মাঝখান"),
            Txt("Say ق ك at the back and ج ش ي in the middle.", "গোড়া থেকে ق ك, মাঝখান থেকে ج ش ي পড়ুন।"),
            listOf(
                say("ق"), say("ك"),
                Listen(
                    listOf(
                        word("كُلِّ", "2:20:23", "kulli · every", "কুল্লি · প্রত্যেক", "ك"),
                        word("قُلْ", "112:1:1", "qul · say", "ক্বুল · বলুন", "ق"),
                    ),
                    correct = 1,
                    why = Txt("The first sound is deep and heavy, so it is ق. In ك you hear a light k with a puff of air.", "প্রথম ধ্বনি গভীর ও মোটা, তাই এটি ق। ك-এ চিকন ক, সঙ্গে হালকা বাতাস।"),
                ),
                say("ج"), say("ش"), say("ي"),
                where("ج", Place.TONGUE_MIDDLE, Place.TONGUE_BACK, Place.TONGUE_TIP_GUM),
                speak("ق", Txt("Pull the tongue far back before you start. The sound should be deep, with no puff of air.", "শুরু করার আগে জিহ্বা পেছনে টানুন। আওয়াজ গভীর হবে, বাতাস বের হবে না।")),
            ),
        ),
        Lesson(
            "mouth-6", Txt("Tip of the tongue", "জিহ্বার ডগা"),
            Txt("Know which letters use the gum and which use the teeth.", "কোন হরফ মাড়িতে আর কোনটি দাঁতের কাছে হয় জানুন।"),
            listOf(
                Teach(
                    Txt("Tip on the gum", "ডগা মাড়িতে"),
                    Txt("For these six letters the tongue tip touches behind the upper front teeth.", "এই ছয় হরফে জিহ্বার ডগা ওপরের সামনের দাঁতের পেছনে লাগে।"),
                    arabic = "ل  ن  ر  ت  د  ط", place = Place.TONGUE_TIP_GUM,
                ),
                say("ل"), say("ن"), say("ر"),
                Teach(
                    Txt("Tip at the teeth", "ডগা দাঁতের কাছে"),
                    Txt("For ث ذ ظ the tip touches the edge of the teeth. For س ز ص it stays just behind them.", "ث ذ ظ পড়তে ডগা দাঁতের আগায় লাগে। س ز ص পড়তে দাঁতের ঠিক পেছনে থাকে।"),
                    arabic = "ث  ذ  ظ  س  ز  ص", place = Place.TONGUE_TIP_TEETH,
                ),
                say("ذ"),
                where("ن", Place.TONGUE_TIP_TEETH, Place.TONGUE_TIP_GUM, Place.LIPS),
                where("ث", Place.TONGUE_TIP_TEETH, Place.TONGUE_MIDDLE, Place.TONGUE_TIP_GUM),
                speak("ر", Txt("Tap once and move on. A long rolling r is too much.", "একবার ছুঁইয়ে এগিয়ে যান। লম্বা করে কাঁপালে বেশি হয়ে যায়।")),
            ),
        ),
    ),
)

private fun twinsStage() = Stage(
    id = "letter-twins",
    title = Txt("Sounds that are easy to mix up", "যেসব ধ্বনি গুলিয়ে যায়"),
    summary = Txt("Hear the pairs side by side and learn the one thing that changes.", "কাছাকাছি ধ্বনি পাশাপাশি শুনুন। কোন একটি জিনিস বদলায় তা শিখুন।"),
    lessons = listOf(
        Lesson(
            "twins-1", Txt("Seven heavy letters", "সাতটি মোটা হরফ"),
            Txt("Know the letters that are always heavy.", "যে হরফগুলো সব সময় মোটা, সেগুলো চিনুন।"),
            listOf(
                Teach(
                    Txt("What makes a sound heavy?", "উচ্চারণ মোটা হয় কীভাবে?"),
                    Txt("Lift the back of the tongue. The sound fills the mouth. Keep the lips relaxed.", "জিহ্বার গোড়া ওপরে তুলুন। আওয়াজে মুখ ভরে যাবে। ঠোঁট স্বাভাবিক রাখুন।"),
                    arabic = "خ  ص  ض  غ  ط  ق  ظ",
                    spans = listOf("خ", "ص", "ض", "غ", "ط", "ق", "ظ").map { Span(it, Hue.HEAVY) },
                ),
                Teach(
                    Txt("Two letters that change", "দুটি হরফ বদলায়"),
                    Txt("ر can be heavy or light. The ل in the name Allah can be too. You will learn when in the tajweed lessons.", "ر কখনো মোটা, কখনো চিকন। আল্লাহ শব্দের ل-ও তাই। কখন কোনটি, তা তাজবীদের পাঠে শিখবেন।"),
                    arabic = "ر  ل",
                ),
                Choose(
                    Txt("Which letter is always heavy?", "কোন হরফটি সব সময় মোটা?"),
                    listOf(
                        arabicOption("ك", "Kāf is always light. Its deep, heavy neighbor is ق.", "কাফ সব সময় চিকন। এর কাছের মোটা হরফ ق।"),
                        arabicOption("ر", "Rā changes with the vowels around it. It is not always heavy.", "আশপাশের হরকত অনুযায়ী রা বদলায়। সব সময় মোটা নয়।"),
                        arabicOption("ط", "Yes. Ṭā is one of the seven heavy letters.", "হ্যাঁ। ত্বোয়া সাতটি মোটা হরফের একটি।"),
                    ),
                    correct = 2,
                ),
                Tap(
                    Txt("Tap the 2 heavy letters.", "২টি মোটা হরফে ট্যাপ করুন।"), "خَلَقَ",
                    listOf(Span("خ", Hue.HEAVY), Span("ق", Hue.HEAVY)),
                    Txt("خ and ق are heavy. The ل between them is light.", "خ ও ق মোটা। মাঝের ل চিকন।"),
                ),
                Match(
                    Txt("Match each light letter to its heavy partner.", "চিকন হরফের সঙ্গে তার মোটা জোড়া মেলান।"),
                    listOf(
                        Example("س", Txt("Heavy partner: ص", "মোটা জোড়া: ص")),
                        Example("ت", Txt("Heavy partner: ط", "মোটা জোড়া: ط")),
                        Example("ذ", Txt("Heavy partner: ظ", "মোটা জোড়া: ظ")),
                    ),
                ),
                speak("خ", Txt("Lift the back of the tongue on خ and ق. Bring it down for the ل.", "خ ও ق পড়তে জিহ্বার গোড়া তুলুন। ل পড়তে নামান।")),
            ),
        ),
        Lesson(
            "twins-2", Txt("ث, س and ص", "ث, س ও ص"),
            Txt("Hear soft air, a whistle and a heavy whistle.", "নরম বাতাস, শিস ও মোটা শিস আলাদা করে শুনুন।"),
            listOf(
                Teach(
                    Txt("Look at the tongue tip", "জিহ্বার ডগা দেখুন"),
                    Txt("For ث the tip touches the edge of the teeth. For س it stays behind them and whistles.", "ث পড়তে ডগা দাঁতের আগায় লাগে। س পড়তে দাঁতের পেছনে থাকে, শিসের মতো শোনায়।"),
                    arabic = "ث  س", place = Place.TONGUE_TIP_TEETH,
                ),
                Listen(
                    listOf(
                        word("سَمُومٍ", "56:42:2", "samūmin · scorching wind", "সামূমিন · প্রচণ্ড গরম বাতাস", "س"),
                        word("ثَمُودُ", "91:11:2", "thamūdu · the people of Thamud", "ছামূদু · ছামূদ জাতি", "ث"),
                    ),
                    correct = 1,
                    why = Txt("The first sound is soft air with no whistle, so it is ث. A whistle would be س.", "প্রথম ধ্বনি নরম বাতাস, শিস নেই, তাই এটি ث। শিস থাকলে س হতো।"),
                ),
                say("ص"),
                Listen(
                    listOf(
                        word("صُدُورِ", "114:5:4", "ṣudūri · chests, hearts", "সুদূরি · বুক, অন্তর", "ص"),
                        word("سُرُرٍ", "56:15:2", "sururin · couches", "সুরুরিন · আসন", "س"),
                    ),
                    correct = 0,
                    why = Txt("The first s is full and heavy, so it is ص. The s in سُرُرٍ is thin and light.", "প্রথম স ভরাট ও মোটা, তাই এটি ص। سُرُرٍ শব্দের س পাতলা ও চিকন।"),
                ),
                Choose(
                    Txt("What changes when you go from س to ص?", "س থেকে ص-এ গেলে কী বদলায়?"),
                    listOf(
                        Option(
                            Txt("The back of the tongue lifts", "জিহ্বার গোড়া ওপরে ওঠে"),
                            Txt("Yes. The tip stays where it was. The lifted back makes the sound heavy.", "হ্যাঁ। ডগা একই জায়গায় থাকে। গোড়া উঠলে আওয়াজ মোটা হয়।"),
                        ),
                        Option(
                            Txt("The lips close", "ঠোঁট বন্ধ হয়"),
                            Txt("Closed lips make ب or م. Both س and ص need open lips.", "ঠোঁট বন্ধ করলে ب বা م হয়। س ও ص দুটিতেই ঠোঁট খোলা থাকে।"),
                        ),
                        Option(
                            Txt("The voice turns on", "স্বর যোগ হয়"),
                            Txt("Adding voice to س makes ز. Both س and ص have no voice.", "س-এ স্বর যোগ করলে ز হয়। س ও ص কোনোটিতেই স্বর নেই।"),
                        ),
                    ),
                    correct = 0,
                ),
                speak("ص", Txt("Start with a plain s. Now lift the back of the tongue until the s sounds full.", "আগে সাধারণ স বলুন। এবার জিহ্বার গোড়া তুলুন, স ভরাট শোনাবে।")),
            ),
        ),
        Lesson(
            "twins-3", Txt("ت and ط", "ت ও ط"),
            Txt("Hear a light t and a heavy t.", "চিকন ত ও মোটা ত আলাদা করে শুনুন।"),
            listOf(
                say("ت"), say("ط"),
                Listen(
                    listOf(
                        word("تَبَّتْ", "111:1:1", "tabbat · may they perish", "তাব্বাত · ধ্বংস হোক", "ت"),
                        word("طَبَقٍ", "84:19:4", "ṭabaqin · stage, layer", "ত্বাবাক্বিন · স্তর", "ط"),
                    ),
                    correct = 1,
                    why = Txt("The first t is heavy and has no puff of air, so it is ط. The t in تَبَّتْ is light.", "প্রথম ধ্বনি মোটা, বাতাস বের হয় না, তাই এটি ط। تَبَّتْ শব্দের ت চিকন।"),
                ),
                Choose(
                    Txt("You feel a small puff of air on your hand. Which letter did you say?", "হাতে হালকা বাতাস লাগল। কোন হরফ পড়েছেন?"),
                    listOf(
                        arabicOption("ط", "Ṭā holds the air back. Your hand feels no puff.", "ত্বোয়ায় বাতাস আটকে থাকে। হাতে বাতাস লাগে না।"),
                        arabicOption("ت", "Yes. Tā lets a small puff of air out.", "হ্যাঁ। তা পড়লে হালকা বাতাস বের হয়।"),
                        arabicOption("د", "Dāl uses the voice and gives no puff.", "দালে স্বর লাগে, বাতাস বের হয় না।"),
                    ),
                    correct = 1,
                ),
                speak("ت", Txt("Keep the back of the tongue low. The t should be thin.", "জিহ্বার গোড়া নিচে রাখুন। ত পাতলা হবে।")),
                speak("ط", Txt("Lift the back of the tongue before you say the t.", "ত বলার আগে জিহ্বার গোড়া তুলুন।")),
            ),
        ),
        Lesson(
            "twins-4", Txt("د and ض", "د ও ض"),
            Txt("Move from the tongue tip to the side of the tongue.", "জিহ্বার ডগা থেকে জিহ্বার পাশে যান।"),
            listOf(
                say("د"), say("ض"),
                Teach(
                    Txt("Take your time with ḍād", "দোয়াদে সময় নিন"),
                    Txt("Many learners need a teacher for this letter. Listen often, and let a teacher check you.", "এই হরফ শিখতে অনেকেরই শিক্ষকের সাহায্য লাগে। বারবার শুনুন। শিক্ষককে শুনিয়ে ঠিক করে নিন।"),
                    arabic = "ض", spans = listOf(Span("ض", Hue.HEAVY)), place = Place.TONGUE_SIDE,
                ),
                where("ض", Place.TONGUE_TIP_GUM, Place.TONGUE_SIDE, Place.TONGUE_MIDDLE),
                Listen(
                    listOf(
                        word("بَعْضُ", "12:10:12", "baʿḍu · some", "বাদ্বু · কেউ, কিছু", "ض"),
                        word("بَعْدِ", "2:27:6", "baʿdi · after", "বাদি · পরে", "د"),
                    ),
                    correct = 0,
                    why = Txt("The last letter is heavy, so it is ض. In بَعْدِ the last letter is a light d.", "শেষ হরফ মোটা, তাই এটি ض। بَعْدِ শব্দের শেষে চিকন د।"),
                ),
                speak("ض", Txt("Feel the side of the tongue on the upper back teeth. The tip should not do the work.", "জিহ্বার পাশ ওপরের মাড়ির দাঁতে লাগছে কি না অনুভব করুন। শুধু ডগা দিয়ে পড়বেন না।")),
            ),
        ),
        Lesson(
            "twins-5", Txt("ذ, ز and ظ", "ذ, ز ও ظ"),
            Txt("Hear a soft sound, a buzz and a heavy sound.", "নরম, গুঞ্জন ও মোটা ধ্বনি আলাদা করে শুনুন।"),
            listOf(
                Teach(
                    Txt("Teeth or behind the teeth", "দাঁতে, না দাঁতের পেছনে"),
                    Txt("For ذ and ظ the tongue touches the edge of the teeth. For ز it stays behind and buzzes.", "ذ ও ظ পড়তে জিহ্বা দাঁতের আগায় লাগে। ز পড়তে পেছনে থাকে, গুঞ্জন হয়।"),
                    arabic = "ذ  ظ  ز", place = Place.TONGUE_TIP_TEETH,
                ),
                say("ز"), say("ظ"),
                Listen(
                    listOf(
                        word("ذِكْرَكَ", "94:4:3", "dhikraka · your mention", "যিকরাকা · আপনার স্মরণ", "ذ"),
                        word("وِزْرَكَ", "94:2:3", "wizraka · your burden", "উইযরাকা · আপনার বোঝা", "ز"),
                        word("ظَهْرَكَ", "94:3:3", "ẓahraka · your back", "যাহরাকা · আপনার পিঠ", "ظ"),
                    ),
                    correct = 2,
                    why = Txt("The word starts with a heavy sound at the teeth, so it is ظ. ذ is light, and ز buzzes.", "শব্দের শুরুতে দাঁতের আগায় মোটা ধ্বনি, তাই এটি ظ। ذ চিকন, আর ز-তে গুঞ্জন হয়।"),
                ),
                Choose(
                    Txt("The tongue touches the teeth and the sound is light. Which letter is it?", "জিহ্বা দাঁতে লাগে, ধ্বনি চিকন। এটি কোন হরফ?"),
                    listOf(
                        arabicOption("ظ", "Ẓā also touches the teeth, but it is heavy.", "যোয়ায়ও জিহ্বা দাঁতে লাগে, কিন্তু এটি মোটা।"),
                        arabicOption("ز", "Zāy is light, but the tongue stays behind the teeth and buzzes.", "যায় চিকন, কিন্তু জিহ্বা দাঁতের পেছনে থাকে, গুঞ্জন হয়।"),
                        arabicOption("ذ", "Yes. The tip touches the teeth, and the back of the tongue stays low.", "হ্যাঁ। ডগা দাঁতে লাগে, জিহ্বার গোড়া নিচে থাকে।"),
                    ),
                    correct = 2,
                ),
                speak("ذ", Txt("Look in a mirror. You should just see the tongue tip at the teeth.", "আয়নায় দেখুন। দাঁতের আগায় জিহ্বার ডগা একটু দেখা যাবে।")),
                speak("ظ", Txt("Say ذ, then lift the back of the tongue. The sound becomes heavy.", "আগে ذ বলুন, তারপর জিহ্বার গোড়া তুলুন। আওয়াজ মোটা হবে।")),
            ),
        ),
        Lesson(
            "twins-6", Txt("Throat and back pairs", "গলা ও গোড়ার জোড়া হরফ"),
            Txt("Hear ه from ح, ء from ع and ك from ق.", "ه ও ح, ء ও ع, ك ও ق আলাদা করে শুনুন।"),
            listOf(
                Teach(
                    Txt("Soft breath, tight breath", "নরম শ্বাস, চাপা শ্বাস"),
                    Txt("For ه the throat is relaxed. For ح the middle of the throat is tight and you hear the air.", "ه পড়তে গলা ঢিলা থাকে। ح পড়তে গলার মাঝখান চাপা থাকে, বাতাসের আওয়াজ শোনা যায়।"),
                    arabic = "ه  ح",
                ),
                Listen(
                    listOf(
                        word("هِيَ", "67:16:10", "hiya · she, it", "হিয়া · সে, এটি", "ه"),
                        word("حِينٍ", "12:35:11", "ḥīnin · a time", "হীনিন · একটি সময়", "ح"),
                    ),
                    correct = 1,
                    why = Txt("You heard tight, rubbing breath, so it is ح. In هِيَ the breath is soft.", "চাপা শ্বাসের ঘষা শুনেছেন, তাই এটি ح। هِيَ শব্দে শ্বাস নরম।"),
                ),
                Teach(
                    Txt("Stop or squeeze", "থামা, না চাপা"),
                    Txt("ء stops the sound for a moment. ع squeezes, and the sound keeps going.", "ء-তে আওয়াজ একটু থামে। ع-তে গলা চাপা থাকে, আওয়াজ চলতে থাকে।"),
                    arabic = "ء  ع",
                ),
                Listen(
                    listOf(
                        word("أَلِيمٍ", "67:28:15", "alīmin · painful", "আলীমিন · যন্ত্রণাদায়ক"),
                        word("عَلِيمٌ", "12:6:24", "ʿalīmun · all-knowing", "আলীমুন · সর্বজ্ঞ", "ع"),
                    ),
                    correct = 0,
                    why = Txt("The word starts with a short, clean catch, so it is hamzah. عَلِيمٌ starts with a squeeze. The meanings are very different.", "শব্দটি ছোট পরিষ্কার বাধা দিয়ে শুরু, তাই এটি হামযা। عَلِيمٌ গলা চেপে শুরু হয়। দুই শব্দের অর্থ একেবারে আলাদা।"),
                ),
                Listen(
                    listOf(
                        word("كَانَ", "12:7:2", "kāna · he was", "কানা · ছিল", "ك"),
                        word("قَالَ", "2:30:2", "qāla · he said", "ক্বালা · তিনি বললেন", "ق"),
                    ),
                    correct = 1,
                    why = Txt("The first sound is deep and heavy, so it is ق. كَانَ starts with a light k.", "প্রথম ধ্বনি গভীর ও মোটা, তাই এটি ق। كَانَ চিকন ক দিয়ে শুরু।"),
                ),
                Match(
                    Txt("Match each letter to how it feels.", "হরফের সঙ্গে অনুভূতি মেলান।"),
                    listOf(
                        Example("ه", Txt("Soft breath, relaxed throat", "নরম শ্বাস, গলা ঢিলা")),
                        Example("ح", Txt("Strong breath, tight throat", "জোরালো শ্বাস, গলা চাপা")),
                        Example("ء", Txt("Short stop, deep throat", "ছোট বাধা, গলার নিচে")),
                        Example("ع", Txt("Voice through a tight throat", "চাপা গলায় স্বর")),
                    ),
                ),
                Speak("عَلِيمٌ", Txt("Squeeze the middle of the throat on ع. Do not start with a plain a.", "ع পড়তে গলার মাঝখান চাপুন। সাধারণ আ দিয়ে শুরু করবেন না।"), "12:6:24", listOf(focus("ع"))),
            ),
        ),
    ),
)
