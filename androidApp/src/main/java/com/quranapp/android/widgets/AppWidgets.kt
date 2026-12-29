package com.quranapp.android.widgets

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.quranapp.android.preferences.DataStoreManager
import com.quranapp.android.preferences.ReaderPreferences
import com.quranapp.android.preferences.VersePreferences
import com.quranapp.android.theme.ThemeUtils
import com.quranapp.android.utils.mediaplayer.AndroidRecitationController
import com.quranapp.android.utils.mediaplayer.RecitationService
import com.quranapp.android.utils.mediaplayer.RecitationServiceState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.milliseconds

object AppWidgets {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val observersStarted = AtomicBoolean(false)

    private val VOTD_LAST_UPDATE_KEY = longPreferencesKey("last_update")
    private val RECITATION_LAST_UPDATE_KEY = longPreferencesKey("recitation_player_last_update")

    @OptIn(FlowPreview::class)
    fun startObservers(context: Context) {
        if (!observersStarted.compareAndSet(false, true)) return

        val app = context.applicationContext ?: context

        scope.launch {
            combine(
                DataStoreManager.flowMultiple(
                    ReaderPreferences.KEY_SCRIPT,
                    ReaderPreferences.KEY_SCRIPT_VARIANT,
                    ReaderPreferences.KEY_TEXT_SIZE_MULT_ARABIC,
                    ReaderPreferences.KEY_TRANSLATIONS,
                    ReaderPreferences.KEY_ARABIC_TEXT_ENABLED,
                ),
                ThemeUtils.widgetAppearancePreferencesFlow(),
                VersePreferences.votdStorageFlow(),
            ) { prefs, theme, votd ->
                "${prefs.toKey()}|${theme.first}|${theme.second}|${theme.third}|${votd.first}|${votd.second}|${votd.third}"
            }
                .distinctUntilChanged()
                .debounce(1000.milliseconds)
                .collect {
                    updateAll(app, VotdGlanceWidget(), VOTD_LAST_UPDATE_KEY)
                }
        }

        scope.launch {
            val controller = AndroidRecitationController.getInstance(app)
            combine(
                RecitationService.sharedState,
                controller.isPlayingState,
                controller.isBufferingState,
                controller.isConnectedState,
                ThemeUtils.widgetAppearancePreferencesFlow(),
            ) { service, playing, buffering, connected, appearance ->
                RecitationRefreshTrigger(service, playing, buffering, connected, appearance)
            }
                .distinctUntilChanged()
                .collect {
                    updateAll(app, RecitationPlayerGlanceWidget(), RECITATION_LAST_UPDATE_KEY)
                }
        }
    }

    fun updateVotd(context: Context) {
        val app = context.applicationContext ?: context
        scope.launch {
            updateAll(app, VotdGlanceWidget(), VOTD_LAST_UPDATE_KEY)
        }
    }

    fun updateRecitationPlayer(context: Context) {
        val app = context.applicationContext ?: context
        scope.launch {
            updateAll(app, RecitationPlayerGlanceWidget(), RECITATION_LAST_UPDATE_KEY)
        }
    }

    private suspend fun updateAll(
        context: Context,
        widget: GlanceAppWidget,
        timestampKey: Preferences.Key<Long>,
    ) {
        val manager = GlanceAppWidgetManager(context)
        val glanceIds = manager.getGlanceIds(widget.javaClass)
        val now = System.currentTimeMillis()

        glanceIds.forEach { glanceId ->
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[timestampKey] = now
                }
            }

            widget.update(context, glanceId)
        }
    }

    private data class RecitationRefreshTrigger(
        val service: RecitationServiceState,
        val playing: Boolean,
        val buffering: Boolean,
        val connected: Boolean,
        val appearance: Triple<String, String, Boolean>,
    )
}
