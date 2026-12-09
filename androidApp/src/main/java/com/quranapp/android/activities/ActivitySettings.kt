package com.quranapp.android.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.quranapp.android.activities.base.BaseActivity
import com.quranapp.android.screens.settings.SettingsScreen
import com.quranapp.android.theme.QuranAppTheme
import com.quranapp.android.utils.miscellenous.Keys
import kotlinx.coroutines.flow.MutableStateFlow

class ActivitySettings : BaseActivity() {
    private val destinationFlow = MutableStateFlow<Pair<String?, Int>>(null to 0)

    override fun getLayoutResource() = 0

    override fun onActivityInflated(activityView: View, savedInstanceState: Bundle?) {
        destinationFlow.value = intent?.getStringExtra(Keys.NAV_DESTINATION) to 0

        setContent {
            val (initialDestination, navigationRequestKey) = destinationFlow.collectAsState().value

            QuranAppTheme {
                SettingsScreen(
                    initialDestination = initialDestination,
                    navigationRequestKey = navigationRequestKey,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)
        val nextKey = destinationFlow.value.second + 1
        destinationFlow.value = intent.getStringExtra(Keys.NAV_DESTINATION) to nextKey
    }
}
