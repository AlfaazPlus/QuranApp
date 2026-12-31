package com.quranapp.android.components.common

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheetDefaults
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheetMenu
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheetMenuDefaults
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheetMenuItem
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

data class BottomSheetMenuItem(
    val text: String? = null,
    val icon: DrawableResource? = null,
    val enabled: Boolean = true,
    val onDisabledClick: (() -> Unit)? = null,
    val trailing: (@Composable () -> Unit)? = null,
    val content: (@Composable RowScope.() -> Unit)? = null,
    val onClick: () -> Unit,
)

@Composable
fun BottomSheetMenu(
    modifier: Modifier = Modifier,
    isOpen: Boolean,
    onDismiss: () -> Unit,
    icon: DrawableResource? = null,
    title: String?,
    actions: (@Composable RowScope.() -> Unit)? = null,
    isLoading: Boolean = false,
    containerColor: Color = PeaceBottomSheetMenuDefaults.containerColor,
    dividerColor: Color = PeaceBottomSheetMenuDefaults.dividerColor,
    shape: Shape = PeaceBottomSheetMenuDefaults.shape,
    dragHandle: @Composable (() -> Unit)? = { PeaceBottomSheetDefaults.DragHandle() },
    sheetContainerColor: Color = PeaceBottomSheetDefaults.containerColor,
    contentWindowInsets: @Composable () -> WindowInsets = {
        PeaceBottomSheetDefaults.contentWindowInsets
    },
    sheetGesturesEnabled: Boolean = true,
    dismissible: Boolean = true,
    items: @Composable () -> List<BottomSheetMenuItem>,
) {
    PeaceBottomSheetMenu(
        isOpen = isOpen,
        onDismiss = onDismiss,
        icon = icon?.let { painterResource(it) },
        title = title,
        actions = actions,
        isLoading = isLoading,
        modifier = modifier,
        containerColor = containerColor,
        dividerColor = dividerColor,
        shape = shape,
        dragHandle = dragHandle,
        sheetContainerColor = sheetContainerColor,
        contentWindowInsets = contentWindowInsets,
        sheetGesturesEnabled = sheetGesturesEnabled,
        dismissible = dismissible,
        items = {
            items().map { item ->
                PeaceBottomSheetMenuItem(
                    text = item.text,
                    icon = item.icon?.let { painterResource(it) },
                    enabled = item.enabled,
                    onDisabledClick = item.onDisabledClick,
                    trailing = item.trailing,
                    content = item.content,
                    onClick = item.onClick,
                )
            }
        },
    )
}
