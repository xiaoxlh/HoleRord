package com.xiaoxlh.holerord.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextToggleButton
import androidx.wear.compose.material3.TextToggleButtonDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.remote.OutboundRichFormatter
import com.xiaoxlh.holerord.data.remote.RichHtmlParser
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.RichMailBody
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

@Composable
fun ComposeBodyEditorScreen(
    metrics: WatchMetrics,
    initialText: String,
    initialRich: Boolean,
    onConfirm: (text: String, isRich: Boolean) -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    var isRich by remember(initialRich) { mutableStateOf(initialRich) }
    var tfv by remember(initialText) {
        mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length)))
    }

    BackHandler { onConfirm(tfv.text, isRich) }

    fun wrapSelection(prefix: String, suffix: String, sample: String = "") {
        val text = tfv.text
        val start = tfv.selection.min.coerceIn(0, text.length)
        val end = tfv.selection.max.coerceIn(0, text.length)
        val selected = text.substring(start, end)
        val middle = selected.ifEmpty { sample }
        val updated = text.substring(0, start) + prefix + middle + suffix + text.substring(end)
        val newCursor = if (selected.isNotEmpty()) {
            start + prefix.length + middle.length + suffix.length
        } else {
            start + prefix.length
        }
        tfv = TextFieldValue(
            text = updated,
            selection = if (selected.isEmpty() && sample.isNotEmpty()) {
                TextRange(start + prefix.length, start + prefix.length + sample.length)
            } else {
                TextRange(newCursor)
            }
        )
    }

    fun insertLinePrefix(prefix: String) {
        val text = tfv.text
        val cursor = tfv.selection.min.coerceIn(0, text.length)
        val needNewline = cursor > 0 && text[cursor - 1] != '\n'
        val insertion = (if (needNewline) "\n" else "") + prefix
        val updated = text.substring(0, cursor) + insertion + text.substring(cursor)
        tfv = TextFieldValue(updated, TextRange(cursor + insertion.length))
    }

    val previewParsed = remember(isRich, tfv.text) {
        if (isRich && tfv.text.isNotBlank()) {
            RichHtmlParser.parse(OutboundRichFormatter.toHtml(tfv.text))
        } else {
            null
        }
    }

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = s.ok,
                iconRes = R.drawable.ic_check,
                onClick = { onConfirm(tfv.text, isRich) }
            )
        }
    ) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(5.dp),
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
                ) {
                    Text(text = s.compose, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            item {
                val iPlain = remember { MutableInteractionSource() }
                val iRich = remember { MutableInteractionSource() }
                ButtonGroup(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    TextToggleButton(
                        checked = !isRich,
                        onCheckedChange = { if (it) isRich = false },
                        interactionSource = iPlain,
                        modifier = Modifier.weight(1f).animateWidth(iPlain),
                        shapes = TextToggleButtonDefaults.animatedShapes(),
                        colors = TextToggleButtonDefaults.colors(
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text(s.plainView, maxLines = 1) }

                    TextToggleButton(
                        checked = isRich,
                        onCheckedChange = { if (it) isRich = true },
                        interactionSource = iRich,
                        modifier = Modifier.weight(1f).animateWidth(iRich),
                        shapes = TextToggleButtonDefaults.animatedShapes(),
                        colors = TextToggleButtonDefaults.colors(
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text(s.richView, maxLines = 1) }
                }
            }

            if (isRich) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompactButton(
                                onClick = { wrapSelection("**", "**") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("B", fontWeight = FontWeight.Bold) }
                            CompactButton(
                                onClick = { wrapSelection("*", "*") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("I", fontStyle = FontStyle.Italic) }
                            CompactButton(
                                onClick = { wrapSelection("__", "__") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("U", textDecoration = TextDecoration.Underline) }
                            CompactButton(
                                onClick = { insertLinePrefix("# ") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("H", fontWeight = FontWeight.Bold) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompactButton(
                                onClick = { insertLinePrefix("- ") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("•") }
                            CompactButton(
                                onClick = { insertLinePrefix("> ") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text(">") }
                            CompactButton(
                                onClick = { wrapSelection("[", "](https://)", s.richLinkSample) },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text(s.richLinkChip, maxLines = 1) }
                            CompactButton(
                                onClick = { insertLinePrefix("---\n") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("—") }
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(HoleRordColors.Surface)
                        .border(1.dp, HoleRordColors.OutlineVariant, RoundedCornerShape(18.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (tfv.text.isEmpty()) {
                        Text(
                            text = if (isRich) s.richBodyHint else s.bodyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.65f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = tfv,
                        onValueChange = { tfv = it },
                        singleLine = false,
                        minLines = 3,
                        textStyle = MaterialTheme.typography.bodyMedium.merge(
                            TextStyle(color = HoleRordColors.OnSurface)
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Default
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (previewParsed != null) {
                item {
                    ListSubHeader(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) { Text(s.richPreview) }
                }
                item {
                    OutlinedCard(
                        onClick = {},
                        enabled = false,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) {
                        RichMailBody(
                            parsed = previewParsed,
                            plainFallback = tfv.text,
                            showPlainOnly = false,
                            linksHeader = s.linksFound,
                            onLinkClick = { _, _ -> }
                        )
                    }
                }
            }
        }
    }
}
