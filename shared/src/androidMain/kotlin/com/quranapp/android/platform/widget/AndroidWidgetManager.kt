package com.quranapp.android.platform.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.player_widget_preview
import com.quranapp.android.generated.resources.votd_widget_preview
import com.quranapp.android.utils.app.Logger

class AndroidWidgetManager(
    private val appContext: Context,
) : WidgetManager {
    private val appWidgetManager = AppWidgetManager.getInstance(appContext)

    override fun getAvailableWidgets(): List<WidgetInfo> {
        val packageManager = appContext.packageManager
        val providers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appWidgetManager.getInstalledProvidersForPackage(appContext.packageName, null)
        } else {
            appWidgetManager.installedProviders.filter { it.provider.packageName == appContext.packageName }
        }

        val byClass = providers.associateBy { it.provider.className }

        return AppWidgetType.entries.mapNotNull { type ->
            val info = byClass[type.receiverClassName()] ?: return@mapNotNull null
            val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                info.loadDescription(appContext)?.toString()
            } else {
                null
            }

            val preview = when (type) {
                AppWidgetType.VOTD -> Res.drawable.votd_widget_preview
                AppWidgetType.RECITATION_PLAYER -> Res.drawable.player_widget_preview
            }

            WidgetInfo(
                type = type,
                label = info.loadLabel(packageManager),
                description = description,
                preview = preview,
            )
        }
    }

    override fun isPinSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            appWidgetManager.isRequestPinAppWidgetSupported
    }

    override fun pinWidget(type: AppWidgetType): Boolean {
        if (!isPinSupported()) return false

        val provider = ComponentName(appContext.packageName, type.receiverClassName())

        return try {
            appWidgetManager.requestPinAppWidget(provider, null, null)
        } catch (e: Exception) {
            Logger.saveError(e, "AndroidWidgetManager.pinWidget")
            false
        }
    }

    private fun AppWidgetType.receiverClassName(): String = when (this) {
        AppWidgetType.VOTD -> "com.quranapp.android.widgets.VotdWidgetReceiver"
        AppWidgetType.RECITATION_PLAYER -> "com.quranapp.android.widgets.RecitationPlayerWidgetReceiver"
    }
}
