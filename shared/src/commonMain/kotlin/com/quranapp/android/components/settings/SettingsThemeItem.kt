package com.quranapp.android.components.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quranapp.android.generated.resources.Res
import com.alfaazplus.peacedesign.resources.Res as PeaceRes
import com.alfaazplus.peacedesign.resources.ic_check
import com.quranapp.android.theme.alpha
import com.alfaazplus.peacedesign.theme.colors.BaseColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

data class ThemeItem(
    val id: String,
    val title: StringResource,
    val color: BaseColors,
)

@Composable
fun SettingsThemeItem(
    themeItem: ThemeItem,
    isDarkTheme: Boolean,
    currentThemeColor: String,
    onChange: (String) -> Unit
) {
    val colorScheme =
        if (isDarkTheme) themeItem.color.darkColors() else themeItem.color.lightColors()
    val isSelected = currentThemeColor == themeItem.id

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onChange(themeItem.id) }
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium,
            )
            .background(
                if (isSelected) colorScheme.primary.alpha(0.12f) else colorScheme.surface
            )
            .padding(vertical = 16.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(colorScheme.primary)
                .border(
                    width = 1.5.dp,
                    color = colorScheme.onPrimary.alpha(0.2f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(PeaceRes.drawable.ic_check),
                    contentDescription = null,
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Text(
            text = stringResource(themeItem.title),
            color = if (isSelected) colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
