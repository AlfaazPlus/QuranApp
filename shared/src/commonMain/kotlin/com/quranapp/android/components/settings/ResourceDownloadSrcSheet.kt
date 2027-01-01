package com.quranapp.android.components.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quranapp.android.api.ProxyProbeResult
import com.quranapp.android.api.SmartProxySwitcher
import com.quranapp.android.components.common.AlertCard
import com.quranapp.android.components.common.AlertType
import com.alfaazplus.peacedesign.ui.components.BottomSheet
import com.quranapp.android.generated.resources.Res
import com.quranapp.android.generated.resources.dr_icon_download
import com.quranapp.android.generated.resources.msgResourceDownloadSource
import com.quranapp.android.generated.resources.titleResourceDownloadSource
import com.quranapp.android.preferences.AppPreferences
import com.quranapp.android.utils.app.DownloadSourceUtils
import com.quranapp.android.utils.app.ResourceDownloadProxy
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ResourceDownloadSrcSheet(isOpen: Boolean, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()

    val primaryProxy = AppPreferences.observeResourceDownloadProxy()
    val activeProxy = AppPreferences.observeActiveResourceDownloadProxy()
    val fallbackReason = AppPreferences.observeProxyFallbackReason()

    val probeResults by SmartProxySwitcher.probeResults.collectAsState()
    val isProbing by SmartProxySwitcher.isProbing.collectAsState()

    LaunchedEffect(isOpen) {
        if (isOpen) {
            SmartProxySwitcher.probeAllMirrors()
        }
    }

    val options = listOf(
        ResourceDownloadProxy.AUTO,
        ResourceDownloadProxy.ALFAAZ_PLUS,
        ResourceDownloadProxy.GITHUB,
        ResourceDownloadProxy.JSDELIVR,
    )

    BottomSheet(
        isOpen = isOpen,
        onDismiss = onDismiss,
        icon = painterResource(Res.drawable.dr_icon_download),
        title = stringResource(Res.string.titleResourceDownloadSource),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AlertCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(Res.string.msgResourceDownloadSource),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "Your selected source is tried first. If it fails or is slow, the app switches to the fastest working mirror and remembers it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (activeProxy != null && primaryProxy.isConcrete && activeProxy != primaryProxy) {
                AlertCard(type = AlertType.Warning) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Using ${DownloadSourceUtils.getDownloadSourceDisplayName(activeProxy)} instead of ${DownloadSourceUtils.getDownloadSourceDisplayName(primaryProxy)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!fallbackReason.isNullOrBlank()) {
                            Text(
                                text = "Reason: $fallbackReason",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Mirror status",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                )

                TextButton(
                    enabled = !isProbing,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    onClick = {
                        scope.launch { SmartProxySwitcher.probeAllMirrors() }
                    },
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Testing…")
                    } else {
                        Text("Test speed")
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            options.forEach { option ->
                ProxyOptionRow(
                    option = option,
                    selected = primaryProxy == option,
                    isPrimary = primaryProxy == option && option.isConcrete,
                    isActive = activeProxy == option,
                    probeResult = if (option.isConcrete) probeResults[option] else null,
                    onClick = {
                        scope.launch {
                            withContext(NonCancellable) {
                                DownloadSourceUtils.setDownloadSource(option)
                            }
                        }
                        onDismiss()
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProxyOptionRow(
    option: ResourceDownloadProxy,
    selected: Boolean,
    isPrimary: Boolean,
    isActive: Boolean,
    probeResult: ProxyProbeResult?,
    onClick: () -> Unit,
) {
    val title = DownloadSourceUtils.getDownloadSourceDisplayName(option)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface,
                )

                if (isPrimary) {
                    ProxyBadge(
                        text = "Primary",
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                    )
                }

                if (isActive) {
                    ProxyBadge(
                        text = "Active",
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    )
                }
            }

            if (option.isConcrete) {
                Text(
                    text = DownloadSourceUtils.getDownloadSourceName(option),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }

        if (probeResult != null && probeResult !is ProxyProbeResult.Idle) {
            Spacer(modifier = Modifier.width(8.dp))
            ProbeStatusLabel(probeResult)
        }

        RadioButton(
            modifier = Modifier
                .padding(start = 12.dp)
                .size(24.dp),
            selected = selected,
            onClick = onClick,
        )
    }
}

@Composable
private fun ProxyBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun ProbeStatusLabel(result: ProxyProbeResult) {
    when (result) {
        ProxyProbeResult.Idle -> Unit
        ProxyProbeResult.Testing -> {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
            )
        }

        is ProxyProbeResult.Reachable -> {
            Text(
                text = "${result.latencyMs} ms",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = colorScheme.primary,
            )
        }

        is ProxyProbeResult.Failed -> {
            Text(
                text = "Failed",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.error,
            )
        }
    }
}
