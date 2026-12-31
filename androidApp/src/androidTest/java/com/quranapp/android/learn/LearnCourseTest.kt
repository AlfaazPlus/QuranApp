package com.quranapp.android.learn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.quranapp.android.activities.ActivityLearn
import com.quranapp.android.learn.content.letterTable
import com.quranapp.android.theme.QuranAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class LearnCourseTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val automation = instrumentation.uiAutomation
    private val scale = (context.resources.configuration.fontScale * 100).toInt()

    /** Any step that cannot be drawn crashes here. */
    @Test fun everyStepDraws() {
        val steps = Course.lessons.flatMap { l -> l.steps.map { l.id to it } }
        var shown by mutableStateOf(0 to false)
        ActivityScenario.launch(ActivityLearn::class.java).use { scenario ->
            scenario.onActivity {
                it.setContent {
                    QuranAppTheme {
                        CompositionLocalProvider(LocalBangla provides shown.second) {
                            key(shown) { Column(Modifier.verticalScroll(rememberScrollState())) { StepView(steps[shown.first].second) {} } }
                        }
                    }
                }
            }
            for (bn in listOf(false, true)) for (i in steps.indices) {
                instrumentation.runOnMainSync { shown = i to bn }
                instrumentation.waitForIdleSync()
            }
        }
        println("COURSE drew ${steps.size} steps twice at $scale")
    }

    @Test fun learnerJourney() {
        val prefs = context.getSharedPreferences("learn_test", Context.MODE_PRIVATE).also { it.edit().clear().commit() }
        val progress = CourseProgress(prefs)
        fun open(page: String, bn: Boolean = false, then: () -> Unit) {
            ActivityScenario.launch(ActivityLearn::class.java).use { s ->
                s.onActivity { it.setContent { QuranAppTheme { LearnScreen(progress, page, bn) } } }
                then()
            }
        }
        val lesson = Course.lessons.first { it.id == "shapes-1" }
        open("home") {
            see("Start here"); shot("home")
            tap("Open lesson")
            see("Up next: section 1"); shot("qaida-lesson-one")
            tap("All 29 letters"); see("Alif"); shot("qaida-alphabet")
            automation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            tap("Start")
            see("Read right to left"); shot("teach")
            tap("Continue")
            val q = lesson.steps[1] as Choose
            see(q.question.en)
            val wrong = q.options.indices.first { it != q.correct }
            tap(q.options[wrong].text.en)
            see("You chose ${q.options[wrong].text.en}"); shot("wrong-answer")
            assertTrue("Continue waits for the right answer", !find("Continue")!!.actor().isEnabled)
            tap(q.options[q.correct].text.en)
            see("That’s right"); see(q.options[q.correct].why.en)
            tap("Continue"); see("Alif"); shot("letter")
        }
        assertTrue("missed answer is saved", CourseProgress(prefs).missed().size == 1)
        assertTrue("place is saved", CourseProgress(prefs).openStep == 2)
        open("home") {
            see("Continue where you stopped"); tap("Practice"); see("Practise what I missed (1)"); shot("practice")
            tap("Look up"); see("Letters"); shot("letters")
        }
        open("letter:ع") { see("How it looks"); shot("letter-page") }
        open("surah:1") { see("Watch for this here"); shot("surah"); assertTrue("tips from later verses stay hidden", find("Stretch 6 counts") == null) }
        open("home", bn = true) { see("এখান থেকে শুরু", "যেখানে থেমেছিলেন"); shot("home-bn") }
        for ((id, kind) in listOf("spell-1" to Drill::class, "spell-11" to Drill::class, "shapes-2" to Match::class, "spell-4" to Build::class, "ghunnah-2" to Tap::class, "kalima-1" to Build::class, "mouth-3" to Teach::class, "stretch-7" to Teach::class, "group-1" to Build::class)) {
            val l = Course.lesson(id)!!
            instrumentation.runOnMainSync { progress.at(id, l.steps.indexOfFirst { kind.isInstance(it) }) }
            open("lesson:$id") { see(l.title.en, "Lesson"); SystemClock.sleep(700); shot(id) }
            if (id == "spell-1" || id == "shapes-2") open("lesson:$id", bn = true) { see(l.title.bn, "পাঠ"); SystemClock.sleep(700); shot("$id-bn") }
        }
    }

    @Test fun matchingBoardFitsAndStaysStable() {
        val prefs = context.getSharedPreferences("learn_test", Context.MODE_PRIVATE).also { it.edit().clear().commit() }
        val progress = CourseProgress(prefs)
        val lesson = Course.lesson("shapes-2")!!
        val at = lesson.steps.indexOfFirst { it is Match }
        val step = lesson.steps[at] as Match
        progress.at(lesson.id, at)
        ActivityScenario.launch(ActivityLearn::class.java).use { scenario ->
            scenario.onActivity { it.setContent { QuranAppTheme { LearnScreen(progress, "lesson:${lesson.id}", false) } } }
            see("Choose its match"); shot("match-board-start")
            val start = if (scale == 100) {
                val bar = Rect().also { find("Skip for now")!!.actor().getBoundsInScreen(it) }
                step.pairs.map { pair -> Rect().also { find(pair.label.en)!!.actor().getBoundsInScreen(it) } }.also { rows ->
                    assertTrue("matching options visible above bottom bar", rows.all { it.bottom <= bar.top })
                }
            } else emptyList()
            val wrong = step.pairs[1]
            tap(wrong.label.en)
            see("${wrong.label.en} belongs to ${wrong.arabic}. Try again.")
            if (scale == 100) {
                val after = step.pairs.map { pair -> Rect().also { find(pair.label.en)!!.actor().getBoundsInScreen(it) } }
                assertEquals("wrong answers do not move options", start, after)
            }
            shot("match-board-wrong")
            step.pairs.forEach { pair -> tap(pair.label.en); SystemClock.sleep(400) }
            see("All matched. You can continue.")
            assertTrue(find("Continue")!!.actor().isEnabled)
            shot("match-board-done")
        }
    }

    /** Choosing a letter changes the details and nothing else, from the top of the grid to the end. */
    @Test fun choosingALetterMovesNothing() {
        val progress = CourseProgress(context.getSharedPreferences("learn_test", Context.MODE_PRIVATE))
        for (arabic in listOf(1f, 1.6f)) ActivityScenario.launch(ActivityLearn::class.java).use { s ->
            s.onActivity { it.setContent { QuranAppTheme { CompositionLocalProvider(LocalArabicScale provides arabic) { AlphabetPage {} } } } }
            see("Alif")
            fun tiles() = nodes().filter { n -> letterTable.any { it.glyph == n.text?.toString() } }.dropLast(1)
                .associate { it.text.toString() to Rect().also(it.actor()::getBoundsInScreen) }
            repeat(4) { round ->
                val before = tiles()
                println("COURSE $scale arabic $arabic tiles $before")
                // A tile cut off by the edge of the grid may have its middle under the title bar.
                val whole = before.values.maxOf { it.height() }
                for (glyph in before.filterValues { it.height() == whole }.keys) {
                    // A real touch, on a tile that is on screen.
                    before.getValue(glyph).let { touch(it) }
                    val name = letterTable.first { it.glyph == glyph }.name.en
                    val end = SystemClock.elapsedRealtime() + 5_000
                    fun shown() = nodes().any { it.text?.toString() == name }
                    while (!shown() && SystemClock.elapsedRealtime() < end) SystemClock.sleep(50)
                    assertTrue("details show $name, not ${nodes().mapNotNull { it.text }}", shown())
                    assertEquals("choosing $glyph", before, tiles())
                }
                shot("letters-$arabic-$round")
                nodes().firstOrNull { it.isScrollable }?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                SystemClock.sleep(700)
            }
        }
    }

    /** Checks the drawn pixels, because text bounds do not show where a letter really sits. */
    @Test fun formsAreCentred() {
        for (arabic in listOf(1f, 1.6f, 2.4f)) for ((forms, count) in listOf("ب  ت  ث" to 3, "ج  ح  خ" to 3, "ع" to 1)) ActivityScenario.launch(ActivityLearn::class.java).use { s ->
            var panel = Rect()
            s.onActivity {
                it.setContent {
                    QuranAppTheme {
                        CompositionLocalProvider(LocalArabicScale provides arabic) {
                            Column {
                                Spacer(Modifier.height(120.dp))
                                Box(Modifier.onGloballyPositioned { c -> c.boundsInWindow().let { b -> panel = Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt()) } }) { ArabicPanel(forms) }
                            }
                        }
                    }
                }
            }
            SystemClock.sleep(1200)
            val screen = automation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
            val edge = 24
            val back = screen.getPixel(panel.centerX(), panel.top + edge)
            fun ink(x: Int, y: Int) = screen.getPixel(x, y).let { p -> listOf(16, 8, 0).sumOf { abs((p shr it and 255) - (back shr it and 255)) } > 150 }
            val xs = (panel.left + edge until panel.right - edge).filter { x -> (panel.top + edge until panel.bottom - edge).any { ink(x, it) } }
            val ys = (panel.top + edge until panel.bottom - edge).filter { y -> xs.any { ink(it, y) } }
            val starts = xs.filterIndexed { i, x -> i == 0 || x - xs[i - 1] > 1 }
            val ends = xs.filterIndexed { i, x -> i == xs.lastIndex || xs[i + 1] - x > 1 }
            val above = ys.first() - panel.top
            val below = panel.bottom - 1 - ys.last()
            println("COURSE $scale forms $forms arabic $arabic panel $panel above $above below $below letters ${starts.zip(ends)}")
            shot("forms-$count-${forms.first().code}-$arabic")
            assertTrue("same space above and below: $above, $below", abs(above - below) <= 3)
            assertEquals("all in one row", count, starts.size)
            val middle = (starts[count / 2] + ends[count / 2]) / 2f
            assertTrue("middle letter is centred: $middle", abs(middle - panel.exactCenterX()) <= 3)
        }
    }

    @Test fun largestArabic() {
        val progress = CourseProgress(context.getSharedPreferences("learn_test", Context.MODE_PRIVATE))
        val steps = Course.lessons.flatMap { it.steps }.distinctBy { it::class } + Course.lesson("kalima-1")!!.steps
        var shown by mutableStateOf(0)
        ActivityScenario.launch(ActivityLearn::class.java).use { s ->
            s.onActivity {
                it.setContent {
                    QuranAppTheme {
                        CompositionLocalProvider(LocalArabicScale provides 2.4f) {
                            key(shown) { Column(Modifier.verticalScroll(rememberScrollState())) { StepView(steps[shown]) {} } }
                        }
                    }
                }
            }
            steps.indices.forEach { i -> instrumentation.runOnMainSync { shown = i }; instrumentation.waitForIdleSync(); shot("huge-$i") }
        }
    }

    /** A topic opens inside its own card, shows what is finished, and closes again. */
    @Test fun extraTopicsOpenInPlace() {
        val prefs = context.getSharedPreferences("learn_extras_test", Context.MODE_PRIVATE).also { it.edit().clear().commit() }
        val progress = CourseProgress(prefs)
        val stage = QaidaPath.extras.first()
        progress.finished(stage.lessons.first().id, 100)
        ActivityScenario.launch(ActivityLearn::class.java).use { s ->
            s.onActivity { it.setContent { QuranAppTheme { LearnScreen(progress, "extras:0", false) } } }
            see(stage.title.en)
            shot("extras-closed")
            assertTrue("lessons start hidden", find(stage.lessons[1].title.en) == null)
            tap(stage.title.en)
            see(stage.lessons[1].title.en)
            see("1 of ${stage.lessons.size} finished")
            shot("extras-open")
            tap(stage.title.en)
            SystemClock.sleep(800)
            assertTrue("topic closes again", find(stage.lessons[1].title.en) == null)
        }
    }

    private fun nodes(): List<AccessibilityNodeInfo> {        // Quick changes can leave old text in the saved copy of the screen.
        if (android.os.Build.VERSION.SDK_INT >= 34) automation.clearCache()
        return automation.rootInActiveWindow?.flat().orEmpty()
    }
    private fun AccessibilityNodeInfo.flat(): List<AccessibilityNodeInfo> = listOf(this) + (0 until childCount).flatMap { getChild(it)?.flat().orEmpty() }
    private fun AccessibilityNodeInfo.says(name: String) = text?.toString() == name || contentDescription?.toString() == name
    private fun find(text: String) = nodes().firstOrNull { it.says(text) }
    private fun AccessibilityNodeInfo.actor(): AccessibilityNodeInfo { var n = this; while (!n.isClickable && n.parent != null) n = n.parent; return n }

    /** Waits for any of [texts], scrolling down when it is below the fold. */
    private fun see(vararg texts: String): AccessibilityNodeInfo {
        val end = SystemClock.elapsedRealtime() + 15_000
        var tries = 0
        while (SystemClock.elapsedRealtime() < end) {
            SystemClock.sleep(250)
            texts.firstNotNullOfOrNull(::find)?.let { return it }
            if (++tries > 6) nodes().lastOrNull { it.isScrollable }?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
        shot("not-found")
        throw AssertionError("${texts.toList()} not on screen: " + nodes().mapNotNull { it.text })
    }

    private fun tap(text: String) {
        val end = SystemClock.elapsedRealtime() + 15_000
        var tries = 0
        while (SystemClock.elapsedRealtime() < end) {
            val current = nodes()
            val hit = current.filter { it.says(text) }.map { it.actor() }.lastOrNull { it.isClickable }
            if (hit?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) return
            if (++tries > 3) {
                val direction = if (tries in 12..20) AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD else AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                current.lastOrNull { it.isScrollable }?.performAction(direction)
            }
            SystemClock.sleep(250)
        }
        shot("tap-not-found")
        throw AssertionError("No clickable target for $text")
    }

    /** Waits for the tap to be delivered. Overlapping taps would be read as one gesture and dropped. */
    private fun touch(at: Rect) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("input tap ${at.centerX()} ${at.centerY()}")).use { it.readBytes() }
    }

    private fun shot(name: String) {
        SystemClock.sleep(500)
        val r = Rect()
        val wide = context.resources.displayMetrics.widthPixels
        nodes().filter { it.text != null }.forEach { it.getBoundsInScreen(r); if (r.left < 0 || r.right > wide) println("COURSE $scale $name runs off screen: ${it.text} $r") }
        val dir = File(context.cacheDir, "course").apply { mkdirs() }
        File(dir, "$name-$scale.png").outputStream().use { automation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
