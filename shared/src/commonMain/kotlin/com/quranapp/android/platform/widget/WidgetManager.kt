package com.quranapp.android.platform.widget

import org.jetbrains.compose.resources.DrawableResource

enum class AppWidgetType {
    VOTD,
    RECITATION_PLAYER,
}

data class WidgetInfo(
    val type: AppWidgetType,
    val label: String,
    val description: String?,
    val preview: DrawableResource,
)

interface WidgetManager {
    fun getAvailableWidgets(): List<WidgetInfo>

    fun isPinSupported(): Boolean

    fun pinWidget(type: AppWidgetType): Boolean
}
