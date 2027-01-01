package com.quranapp.android.components.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.alfaazplus.peacedesign.ui.components.BottomSheet
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.add
import com.quranapp.android.generated.resources.ic_layout_grid
import com.quranapp.android.generated.resources.widget_pin_unsupported
import com.quranapp.android.generated.resources.widgets
import com.quranapp.android.platform.Platform
import com.quranapp.android.platform.widget.WidgetInfo
import com.quranapp.android.theme.alpha
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun WidgetsSheet(
    isOpen: Boolean,
    widgets: List<WidgetInfo>,
    onClose: () -> Unit,
) {
    val widgetManager = Platform.system.widgetManager
    val pinUnsupportedMsg = stringResource(Res.string.widget_pin_unsupported)

    BottomSheet(
        isOpen = isOpen,
        onDismiss = onClose,
        icon = painterResource(Res.drawable.ic_layout_grid),
        title = stringResource(Res.string.widgets),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            widgets.forEach { widget ->
                WidgetOptionCard(
                    widget = widget,
                    onAdd = {
                        val pinned = widgetManager.pinWidget(widget.type)
                        if (pinned) {
                            onClose()
                        } else {
                            Platform.messages.show(pinUnsupportedMsg, long = true)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun WidgetOptionCard(
    widget: WidgetInfo,
    onAdd: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.medium)
            .border(1.dp, colorScheme.outline.alpha(0.2f), shapes.medium)
            .clickable(onClick = onAdd),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(widget.preview),
                contentDescription = widget.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 120.dp)
                    .padding(12.dp),
            )

            HorizontalDivider(
                color = colorScheme.outline.alpha(0.2f),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = widget.label,
                        style = typography.labelLarge,
                        color = colorScheme.onSurface,
                    )

                    if (!widget.description.isNullOrBlank()) {
                        Text(
                            text = widget.description,
                            style = typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                TextButton(onClick = onAdd) {
                    Text(text = stringResource(Res.string.add))
                }
            }
        }
    }
}
