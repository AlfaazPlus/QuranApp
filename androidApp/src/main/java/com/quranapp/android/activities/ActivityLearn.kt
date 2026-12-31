package com.quranapp.android.activities

import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import com.quranapp.android.activities.base.BaseActivity
import com.quranapp.android.learn.CourseProgress
import com.quranapp.android.learn.LearnScreen
import com.quranapp.android.theme.QuranAppTheme

/** The reading course. Lessons work offline. Word recordings need a connection. */
class ActivityLearn : BaseActivity() {
    override fun getLayoutResource() = 0

    override fun onActivityInflated(activityView: View, savedInstanceState: Bundle?) {
        val progress = CourseProgress(getSharedPreferences("quran_course", MODE_PRIVATE))
        setContent { QuranAppTheme { LearnScreen(progress) } }
    }
}
