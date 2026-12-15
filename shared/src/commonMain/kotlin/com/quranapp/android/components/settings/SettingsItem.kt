package com.quranapp.android.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranapp.android.components.common.ListItem
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_chevron_right
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsItem(
    modifier: Modifier = Modifier,
    title: StringResource,
    subtitle: StringResource? = null,
    subtitleStr: String? = null,
    icon: DrawableResource? = null,
    iconImage: (@Composable () -> Unit)? = null,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    ListItem(
        modifier = modifier,
        leading = {
            if (icon != null) SettingsItemIcon(
                icon = icon,
                contentDescription = stringResource(title)
            )
            else if (iconImage != null) iconImage()
        },
        trailing = {
            if (showBadge) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary)
                    SettingsItemArrow()
                }
            } else {
                SettingsItemArrow()
            }
        },
        title = title,
        subtitle = subtitle,
        subtitleStr = subtitleStr,
        onClick = onClick
    )
}

@Composable
fun SettingsItemIcon(
    icon: DrawableResource,
    contentDescription: String
) {
    Icon(
        modifier = Modifier.size(24.dp),
        painter = painterResource(icon),
        contentDescription = contentDescription,
    )
}

@Composable
fun SettingsItemArrow() {
    Icon(
        painter = painterResource(Res.drawable.dr_icon_chevron_right),
        contentDescription = null,
        modifier = Modifier.padding(start = 15.dp)
    )
}
