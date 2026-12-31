package com.quranapp.android.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.quranapp.android.activities.base.BaseActivity
import com.quranapp.android.study.StudyScreen
import com.quranapp.android.study.StudyViewModel
import com.quranapp.android.theme.QuranAppTheme

/**
 * AI Study screen for a verse (optionally a selected phrase).
 *
 * Launch with [ActivityStudy.open] or build the Intent with [ActivityStudy.intent]:
 *
 * ```
 * ActivityStudy.open(context, chapter = 2, verse = 255, phrase = "Ayat al-Kursi")
 * ```
 *
 * Intent extras (explicit intent only, the activity is not exported):
 * - [EXTRA_CHAPTER] Int, 1..114 (required)
 * - [EXTRA_VERSE] Int, >= 1 (required)
 * - [EXTRA_PHRASE] String, optional selected phrase (trimmed to 300 chars)
 *
 * Manifest entry required (owned by parent): `<activity android:name=".activities.ActivityStudy" />`
 * and `android.permission.INTERNET` (already declared). Invalid extras finish the activity.
 */
class ActivityStudy : BaseActivity() {
    private val viewModel: StudyViewModel by viewModels()

    override fun getLayoutResource() = 0

    override fun onActivityInflated(activityView: View, savedInstanceState: Bundle?) {
        com.quranapp.android.study.LocalLlm.attach(this)
        com.quranapp.android.study.ZikrifyRuntime.attach(this)
        if (!applyIntent(intent)) {
            finish()
            return
        }
        setContent {
            QuranAppTheme {
                StudyScreen(viewModel, if (intent.getBooleanExtra(EXTRA_SETTINGS, false)) ({ finish() }) else null)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!applyIntent(intent)) finish()
    }

    private fun applyIntent(intent: Intent?): Boolean {
        if (intent?.getBooleanExtra(EXTRA_SETTINGS, false) == true) return true
        val chapter = intent?.getIntExtra(EXTRA_CHAPTER, 0) ?: 0
        val verse = intent?.getIntExtra(EXTRA_VERSE, 0) ?: 0
        if (chapter !in 1..114 || verse < 1) return false
        viewModel.setTarget(chapter, verse, intent?.getStringExtra(EXTRA_PHRASE).orEmpty())
        return true
    }

    companion object {
        const val EXTRA_CHAPTER = "com.quranapp.android.study.CHAPTER"
        const val EXTRA_VERSE = "com.quranapp.android.study.VERSE"
        const val EXTRA_PHRASE = "com.quranapp.android.study.PHRASE"

        private const val EXTRA_SETTINGS = "com.quranapp.android.study.SETTINGS"

        /** Opens only the AI settings, which lessons and verse study share. */
        fun settingsIntent(context: Context): Intent = Intent(context, ActivityStudy::class.java).putExtra(EXTRA_SETTINGS, true)

        /** Builds an explicit Intent for the study screen. */
        @JvmStatic
        @JvmOverloads
        fun intent(context: Context, chapter: Int, verse: Int, phrase: String? = null): Intent =
            Intent(context, ActivityStudy::class.java)
                .putExtra(EXTRA_CHAPTER, chapter)
                .putExtra(EXTRA_VERSE, verse)
                .apply { if (!phrase.isNullOrBlank()) putExtra(EXTRA_PHRASE, phrase) }

        /** Opens the study screen. Adds NEW_TASK only when [context] is not an Activity. */
        @JvmStatic
        @JvmOverloads
        fun open(context: Context, chapter: Int, verse: Int, phrase: String? = null) {
            val intent = intent(context, chapter, verse, phrase)
            if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
