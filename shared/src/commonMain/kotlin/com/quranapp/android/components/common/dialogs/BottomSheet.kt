package com.quranapp.android.components.common.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.alfaazplus.peacedesign.ui.components.LocalPeaceBottomSheetHasDragHandle
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheet
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheetBare
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheetDefaults
import com.alfaazplus.peacedesign.ui.components.PeaceBottomSheetHeader
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun BottomSheetBare(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    dragHandle: @Composable (() -> Unit)? = { PeaceBottomSheetDefaults.DragHandle() },
    shape: Shape = PeaceBottomSheetDefaults.shape,
    containerColor: Color = PeaceBottomSheetDefaults.containerColor,
    contentColor: Color = PeaceBottomSheetDefaults.contentColor,
    scrimColor: Color = PeaceBottomSheetDefaults.scrimColor,
    sheetMaxWidth: Dp = PeaceBottomSheetDefaults.sheetMaxWidth,
    contentWindowInsets: @Composable () -> WindowInsets = {
        PeaceBottomSheetDefaults.contentWindowInsets
    },
    sheetGesturesEnabled: Boolean = true,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    PeaceBottomSheetBare(
        isOpen = isOpen,
        onDismiss = onDismiss,
        modifier = modifier,
        header = header,
        dragHandle = dragHandle,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        scrimColor = scrimColor,
        sheetMaxWidth = sheetMaxWidth,
        contentWindowInsets = contentWindowInsets,
        sheetGesturesEnabled = sheetGesturesEnabled,
        dismissible = dismissible,
        content = content,
    )
}

@Composable
fun BottomSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: DrawableResource? = null,
    title: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    dragHandle: @Composable (() -> Unit)? = { PeaceBottomSheetDefaults.DragHandle() },
    containerColor: Color = PeaceBottomSheetDefaults.containerColor,
    contentColor: Color = PeaceBottomSheetDefaults.contentColor,
    contentWindowInsets: @Composable () -> WindowInsets = {
        PeaceBottomSheetDefaults.contentWindowInsets
    },
    sheetGesturesEnabled: Boolean = true,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    PeaceBottomSheet(
        isOpen = isOpen,
        onDismiss = onDismiss,
        modifier = modifier,
        icon = icon?.let { painterResource(it) },
        title = title,
        actions = actions,
        dragHandle = dragHandle,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
        sheetGesturesEnabled = sheetGesturesEnabled,
        dismissible = dismissible,
        content = content,
    )
}

@Composable
fun BottomSheetHeader(
    icon: DrawableResource? = null,
    title: String? = null,
    titleStyle: TextStyle? = null,
    headerArrangement: Arrangement.Horizontal = Arrangement.Center,
    hasDragHandle: Boolean = LocalPeaceBottomSheetHasDragHandle.current,
    actions: (@Composable RowScope.() -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
) {
    PeaceBottomSheetHeader(
        title = title,
        icon = icon?.let { painterResource(it) },
        titleStyle = titleStyle,
        headerArrangement = headerArrangement,
        hasDragHandle = hasDragHandle,
        actions = actions,
        titleContent = titleContent,
    )
}
