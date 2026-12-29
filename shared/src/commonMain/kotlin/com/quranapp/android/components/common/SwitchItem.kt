package com.quranapp.android.components.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SwitchItem(
    modifier: Modifier = Modifier,
    title: StringResource,
    subtitle: StringResource? = null,
    checked: Boolean,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    onCheckedChange: (Boolean) -> Unit
) {
    SwitchItem(
        modifier,
        title = stringResource(title),
        subtitle = subtitle?.let { stringResource(it) },
        checked = checked,
        enabled = enabled,
        shape = shape,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
fun SwitchItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = modifier
            .clip(shape)
            .clickable(enabled = enabled) {
                if (enabled) onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        ListItemContent(
            titleStr = title,
            subtitleStr = subtitle,
            modifier = Modifier.weight(1f)
                .alpha(if (enabled) 1f else 0.5f),
        )

        Switch(
            modifier = Modifier
                .padding(start = 16.dp)
                .height(24.dp),
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}
