package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.model.AccentMode
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.StatusBanner
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.formatHexColor
import com.xiaoxlh.holerord.ui.theme.isMaterialYouSupported
import com.xiaoxlh.holerord.ui.theme.parseHexColorOrNull
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec
import com.xiaoxlh.holerord.ui.theme.resolveMaterialYouColorScheme

@Composable
fun AccentColorScreen(
    metrics: WatchMetrics,
    currentMode: AccentMode,
    customHex: String,
    onSelectMode: (AccentMode) -> Unit,
    onSelectCustomHex: (String) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    val materialYouScheme = remember(context) { resolveMaterialYouColorScheme(context) }
    val materialYouAvailable = remember(context) { isMaterialYouSupported(context) }

    var editingCustomHex by remember { mutableStateOf(false) }
    var hexError by remember { mutableStateOf<String?>(null) }

    if (editingCustomHex) {
        TextInputScreen(
            metrics = metrics,
            title = s.accentCustomHex,
            initialValue = customHex,
            placeholder = "#FF5757",
            keyboardType = KeyboardType.Ascii,
            onConfirm = { raw ->
                val parsed = parseHexColorOrNull(raw)
                if (parsed == null) {
                    hexError = s.accentInvalidHex
                } else {
                    hexError = null
                    onSelectCustomHex(formatHexColor(parsed))
                }
                editingCustomHex = false
            }
        )
        return
    }

    val presets = remember(s) {
        listOf(
            AccentMode.CORAL to s.accentCoral,
            AccentMode.BLUE to s.accentBlue,
            AccentMode.TEAL to s.accentTeal,
            AccentMode.GREEN to s.accentGreen,
            AccentMode.AMBER to s.accentAmber,
            AccentMode.PURPLE to s.accentPurple
        )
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
                ) { Text(s.accentColor) }
            }

            hexError?.let { err ->
                item {
                    StatusBanner(spec = spec, text = err, isError = true, onDismiss = { hexError = null })
                }
            }

            item {
                val isSelected = currentMode == AccentMode.MATERIAL_YOU
                val swatch = materialYouScheme?.primary ?: HoleRordColors.OnSurfaceVariant
                FilledTonalButton(
                    onClick = { if (materialYouAvailable) onSelectMode(AccentMode.MATERIAL_YOU) },
                    enabled = materialYouAvailable,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    colors = if (isSelected) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            secondaryContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = HoleRordColors.Surface,
                            contentColor = HoleRordColors.OnSurface
                        )
                    },
                    icon = { ColorDot(color = swatch, selected = isSelected) },
                    label = { Text(s.accentMaterialYou, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = {
                        Text(
                            text = if (materialYouAvailable) s.accentMaterialYouDesc else s.accentMaterialYouUnavailable,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            item {
                ListSubHeader(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) { Text(s.accentPresets) }
            }

            items(presets, key = { it.first.id }) { (mode, label) ->
                val isSelected = currentMode == mode
                val color = Color(mode.previewArgb)
                FilledTonalButton(
                    onClick = { onSelectMode(mode) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    colors = if (isSelected) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            secondaryContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = HoleRordColors.Surface,
                            contentColor = HoleRordColors.OnSurface
                        )
                    },
                    icon = { ColorDot(color = color, selected = isSelected) },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = {
                        Text(
                            text = formatHexColor(color),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else HoleRordColors.OnSurfaceVariant
                        )
                    }
                )
            }

            item {
                val isCustom = currentMode == AccentMode.CUSTOM
                val customColor = parseHexColorOrNull(customHex) ?: HoleRordColors.Accent
                OutlinedButton(
                    onClick = { editingCustomHex = true },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = {
                        if (isCustom) {
                            ColorDot(color = customColor, selected = true)
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    label = { Text(s.accentCustomHex, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = if (isCustom) {
                        { Text(formatHexColor(customColor), color = MaterialTheme.colorScheme.primary) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) HoleRordColors.OnSurface else HoleRordColors.OutlineVariant,
                shape = CircleShape
            )
    )
}
