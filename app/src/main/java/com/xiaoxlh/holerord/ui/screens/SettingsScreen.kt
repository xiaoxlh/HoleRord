package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextToggleButton
import androidx.wear.compose.material3.TextToggleButtonDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.BuildConfig
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.model.AccentMode
import com.xiaoxlh.holerord.data.model.AppSettings
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.AppLanguage
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

@Composable
fun SettingsScreen(
    metrics: WatchMetrics,
    settings: AppSettings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectSyncInterval: (Int) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectFontScale: (Float) -> Unit,
    onOpenAccentColor: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    val syncOptions = listOf(0, 15, 30, 60)
    val nextSync = syncOptions[(syncOptions.indexOf(settings.syncIntervalMinutes) + 1) % syncOptions.size]
    val syncLabel = if (settings.syncIntervalMinutes <= 0) s.manualOnly else s.everyMinutes(settings.syncIntervalMinutes)

    val fontOptions = listOf(0.9f to s.sizeCompact, 1.0f to s.sizeStandard, 1.15f to s.sizeLarge)
    val currentFontIdx = fontOptions.indexOfFirst { kotlin.math.abs(it.first - settings.fontScale) < 0.05f }
        .coerceAtLeast(1)
    val nextFont = fontOptions[(currentFontIdx + 1) % fontOptions.size]
    val accentLabel = when (settings.accentMode) {
        AccentMode.CORAL -> s.accentCoral
        AccentMode.MATERIAL_YOU -> s.accentMaterialYou
        AccentMode.BLUE -> s.accentBlue
        AccentMode.TEAL -> s.accentTeal
        AccentMode.GREEN -> s.accentGreen
        AccentMode.AMBER -> s.accentAmber
        AccentMode.PURPLE -> s.accentPurple
        AccentMode.CUSTOM -> settings.customAccentHex
    }

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState
    ) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(HoleRordColors.Background)
        ) {
            item {
                ListHeader(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) { Text(s.settings) }
            }

            item {
                ListSubHeader(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) { Text(s.language) }
            }

            item {
                ButtonGroup(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val interaction = remember { MutableInteractionSource() }
                        TextToggleButton(
                            checked = lang == settings.language,
                            onCheckedChange = { if (it) onSelectLanguage(lang) },
                            interactionSource = interaction,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interaction),
                            shapes = TextToggleButtonDefaults.animatedShapes(),
                            colors = TextToggleButtonDefaults.colors(
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                                uncheckedContainerColor = HoleRordColors.Surface,
                                uncheckedContentColor = HoleRordColors.OnSurface
                            )
                        ) {
                            Text(if (lang == AppLanguage.EN) "EN" else "中文", maxLines = 1)
                        }
                    }
                }
            }

            item {
                FilledTonalButton(
                    onClick = onManageAccounts,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_person), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.manageAccounts) }
                )
            }

            item {
                FilledTonalButton(
                    onClick = { onSelectSyncInterval(nextSync) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_refresh), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.syncInterval) },
                    secondaryLabel = { Text(syncLabel, color = MaterialTheme.colorScheme.primary) }
                )
            }

            item {
                SwitchButton(
                    checked = settings.notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    label = { Text(s.notifications) }
                )
            }

            item {
                Text(
                    text = s.syncWlanHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            item {
                FilledTonalButton(
                    onClick = onOpenAccentColor,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_palette),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = { Text(s.accentColor) },
                    secondaryLabel = { Text(accentLabel, color = MaterialTheme.colorScheme.primary) }
                )
            }

            item {
                FilledTonalButton(
                    onClick = { onSelectFontScale(nextFont.first) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_language), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.textSize) },
                    secondaryLabel = { Text(fontOptions[currentFontIdx].second, color = MaterialTheme.colorScheme.primary) }
                )
            }

            item {
                FilledTonalButton(
                    onClick = onOpenStorage,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_storage), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.storage) },
                    secondaryLabel = { Text(s.storageManageHint, color = HoleRordColors.OnSurfaceVariant) }
                )
            }

            item {
                FilledTonalButton(
                    onClick = onOpenAbout,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_info), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.about) },
                    secondaryLabel = { Text("v${BuildConfig.VERSION_NAME}", color = HoleRordColors.OnSurfaceVariant) }
                )
            }
        }
    }
}
