package com.quranapp.android.components.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.dialogs.BottomSheet
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

data class BottomSheetMenuItem(
    val text: String? = null,
    val icon: DrawableResource? = null,
    val enabled: Boolean = true,
    val onDisabledClick: (() -> Unit)? = null,
    val content: (@Composable RowScope.() -> Unit)? = null,
    val onClick: () -> Unit,
)

@Composable
fun BottomSheetMenu(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    icon: DrawableResource? = null,
    title: String?,
    titleStyle: TextStyle? = null,
    headerArrangement: Arrangement.Horizontal = Arrangement.Center,
    isLoading: Boolean = false,
    items: @Composable () -> List<BottomSheetMenuItem>,
) {
    BottomSheet(
        title = title,
        icon = icon,
        titleStyle = titleStyle,
        isOpen = isOpen,
        headerArrangement = headerArrangement,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 12.dp,
                    end = 12.dp,
                    bottom = 20.dp,
                )
                .clip(shapes.large)
                .background(colorScheme.surfaceContainerLowest)
                .verticalScroll(rememberScrollState()),
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Loader()
                }
            } else {
                val menuItems = items()
                menuItems.forEachIndexed { index, item ->
                    val contentColor = if (item.enabled) {
                        LocalContentColor.current
                    } else {
                        LocalContentColor.current.copy(alpha = 0.5f)
                    }

                    val isClickable = item.enabled || item.onDisabledClick != null

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isClickable) {
                                if (item.enabled) item.onClick() else item.onDisabledClick?.invoke()
                            }
                            .padding(
                                horizontal = 20.dp,
                                vertical = 16.dp,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides contentColor) {
                            val customContent = item.content
                            if (customContent != null) {
                                customContent()
                            } else {
                                if (item.icon != null) {
                                    Icon(
                                        painter = painterResource(item.icon),
                                        contentDescription = item.text,
                                    )
                                }
                                item.text?.let { text ->
                                    Text(
                                        text = text,
                                        color = LocalContentColor.current,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                            }
                        }
                    }

                    if (index < menuItems.lastIndex) {
                        HorizontalDivider(
                            color = colorScheme.surfaceContainerHigh,
                        )
                    }
                }
            }
        }
    }
}
