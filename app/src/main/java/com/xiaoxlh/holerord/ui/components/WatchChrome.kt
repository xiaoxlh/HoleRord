package com.xiaoxlh.holerord.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.data.remote.ParsedRichMail
import com.xiaoxlh.holerord.data.remote.RichBlock
import com.xiaoxlh.holerord.data.remote.RichSpan
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Adaptive ScreenScaffold: uses official WearM3 curved ScrollIndicator on round screens
 * and a slim straight vertical scrollbar on square/rectangular screens.
 */
@Composable
fun AdaptiveScreenScaffold(
    metrics: WatchMetrics,
    scrollState: TransformingLazyColumnState,
    edgeButton: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.(PaddingValues) -> Unit
) {
    if (metrics.isRound) {
        if (edgeButton != null) {
            ScreenScaffold(
                scrollState = scrollState,
                contentPadding = metrics.scaffoldContentPadding,
                edgeButton = edgeButton,
                content = content
            )
        } else {
            ScreenScaffold(
                scrollState = scrollState,
                contentPadding = metrics.scaffoldContentPadding,
                content = content
            )
        }
    } else {
        if (edgeButton != null) {
            ScreenScaffold(
                scrollState = scrollState,
                contentPadding = metrics.scaffoldContentPadding,
                scrollIndicator = { FlatScrollIndicator(scrollState) },
                edgeButton = edgeButton,
                content = content
            )
        } else {
            ScreenScaffold(
                scrollState = scrollState,
                contentPadding = metrics.scaffoldContentPadding,
                scrollIndicator = { FlatScrollIndicator(scrollState) },
                content = content
            )
        }
    }
}

@Composable
private fun BoxScope.FlatScrollIndicator(state: TransformingLazyColumnState) {
    val metrics by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            val total = info.totalItemsCount
            val visible = info.visibleItems
            if (total <= 0 || visible.isEmpty()) {
                null
            } else {
                val allFit = visible.size >= total &&
                    visible.first().index == 0 &&
                    visible.last().index == total - 1 &&
                    visible.first().offset >= 0 &&
                    (visible.last().offset + visible.last().transformedHeight) <= info.viewportSize.height
                if (allFit) {
                    null
                } else {
                    val thumbFraction = (visible.size.toFloat() / total.toFloat()).coerceIn(0.18f, 1f)
                    val maxScrollIndex = (total - visible.size).coerceAtLeast(1)
                    val progress = (visible.first().index.toFloat() / maxScrollIndex.toFloat()).coerceIn(0f, 1f)
                    thumbFraction to progress
                }
            }
        }
    }
    val indicator = metrics ?: return
    val (thumbFraction, progress) = indicator
    val trackHeight = 72.dp
    val thumbHeight = (trackHeight * thumbFraction).coerceAtLeast(16.dp)
    val thumbOffset = (trackHeight - thumbHeight) * progress

    Box(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = 3.dp)
            .width(3.dp)
            .height(trackHeight)
            .clip(CircleShape)
            .background(HoleRordColors.OutlineVariant.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .padding(top = thumbOffset)
                .fillMaxWidth()
                .height(thumbHeight)
                .clip(CircleShape)
                .background(HoleRordColors.OnSurfaceVariant.copy(alpha = 0.85f))
        )
    }
}

/**
 * WearM3 Expressive field-selector button: displays label + current value and opens
 * a dedicated single-field input screen (following Wear OS input guidelines).
 */
@Composable
fun TransformingLazyColumnItemScope.WearFieldRow(
    spec: TransformationSpec,
    label: String,
    value: String,
    placeholder: String,
    isPassword: Boolean = false,
    onClick: () -> Unit
) {
    val display = when {
        value.isBlank() -> placeholder
        isPassword -> "•".repeat(value.length.coerceAtMost(12))
        else -> value
    }
    FilledTonalButton(
        onClick = onClick,
        transformation = SurfaceTransformation(spec),
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec),
        label = {
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        secondaryLabel = {
            Text(
                text = display,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (value.isBlank()) {
                    HoleRordColors.OnSurfaceVariant.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    )
}

/**
 * Pure dark-OLED watch text box used inside the focused single-field editor screen.
 */
@Composable
fun WatchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(HoleRordColors.Surface)
            .border(1.dp, HoleRordColors.OutlineVariant, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.65f),
                maxLines = if (singleLine) 1 else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = MaterialTheme.typography.bodyMedium.merge(
                TextStyle(color = HoleRordColors.OnSurface)
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onSearch = { onImeAction?.invoke() },
                onSend = { onImeAction?.invoke() }
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Official WearM3 EdgeButton on round screens; clean compact pill Button on square screens & WSA.
 */
@Composable
fun AdaptiveEdgeAction(
    metrics: WatchMetrics,
    label: String,
    iconRes: Int? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    if (metrics.isRound) {
        EdgeButton(
            onClick = onClick,
            enabled = enabled,
            buttonSize = EdgeButtonSize.Small,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.horizontalPadding, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            icon = iconRes?.let { res ->
                {
                    Icon(
                        painter = painterResource(res),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            label = {
                Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        )
    }
}

@Composable
fun TransformingLazyColumnItemScope.StatusBanner(
    spec: TransformationSpec,
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isError) HoleRordColors.ErrorContainer else MaterialTheme.colorScheme.primaryContainer
    val fg = if (isError) HoleRordColors.OnErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
    Card(
        onClick = onDismiss,
        transformation = SurfaceTransformation(spec),
        colors = CardDefaults.cardColors(
            containerColor = bg,
            contentColor = fg
        ),
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransformingLazyColumnItemScope.SpamWarningBanner(
    spec: TransformationSpec,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = {},
        enabled = false,
        transformation = SurfaceTransformation(spec),
        modifier = modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = HoleRordColors.StarGold
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = HoleRordColors.OnSurfaceVariant
            )
        }
    }
}

@Composable
fun UnreadDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
    )
}

/**
 * Pure-Compose WebView-free rich HTML renderer for watch screens.
 */
@Composable
fun RichMailBody(
    parsed: ParsedRichMail,
    plainFallback: String,
    showPlainOnly: Boolean,
    linksHeader: String,
    onLinkClick: (url: String, label: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showPlainOnly || parsed.blocks.isEmpty()) {
            val rawPlain = plainFallback.ifBlank { parsed.plainText }
            Text(
                text = linkifyPlainText(rawPlain, accent, onLinkClick),
                style = MaterialTheme.typography.bodyMedium,
                color = HoleRordColors.OnSurface
            )
            return
        }

        for (block in parsed.blocks) {
            when (block) {
                is RichBlock.Heading -> {
                    Text(
                        text = block.text,
                        style = if (block.level <= 2) {
                            MaterialTheme.typography.titleMedium
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        fontWeight = FontWeight.Bold,
                        color = HoleRordColors.OnSurface
                    )
                }
                is RichBlock.Paragraph -> {
                    Text(
                        text = spansToAnnotatedString(block.spans, accent, onLinkClick),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HoleRordColors.OnSurface
                    )
                }
                is RichBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(HoleRordColors.SurfaceLow)
                            .padding(vertical = 8.dp, horizontal = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = HoleRordColors.OnSurfaceVariant
                        )
                    }
                }
                is RichBlock.BulletItem -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "• ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = spansToAnnotatedString(block.spans, accent, onLinkClick),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HoleRordColors.OnSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                RichBlock.Divider -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(HoleRordColors.OutlineVariant)
                    )
                }
            }
        }

        if (parsed.links.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = linksHeader,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = HoleRordColors.OnSurfaceVariant
            )
            parsed.links.take(6).forEach { (label, url) ->
                Text(
                    text = "${label.take(36)} ↗",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(HoleRordColors.Surface)
                        .clickable { onLinkClick(url, label) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

private val PLAIN_URL_REGEX = Regex("""(https?://[^\s<>"']+|www\.[^\s<>"']+)""")
private const val URL_TRAILING_PUNCT = ".,;:!?)]}」』。，"

private fun linkifyPlainText(
    text: String,
    accent: Color,
    onLinkClick: (url: String, label: String?) -> Unit
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in PLAIN_URL_REGEX.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val raw = match.value
        val trimmed = raw.trimEnd { it in URL_TRAILING_PUNCT }
        val tail = raw.substring(trimmed.length)
        if (trimmed.isNotEmpty()) {
            val link = LinkAnnotation.Clickable(
                tag = trimmed,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = accent,
                        textDecoration = TextDecoration.Underline
                    )
                ),
                linkInteractionListener = { onLinkClick(trimmed, null) }
            )
            withLink(link) {
                append(trimmed)
            }
        }
        if (tail.isNotEmpty()) {
            append(tail)
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

private fun spansToAnnotatedString(
    spans: List<RichSpan>,
    accent: Color,
    onLinkClick: (url: String, label: String?) -> Unit
) = buildAnnotatedString {
    for (span in spans) {
        val style = SpanStyle(
            fontWeight = if (span.bold) FontWeight.Bold else null,
            fontStyle = if (span.italic) FontStyle.Italic else null,
            textDecoration = when {
                span.underline || span.linkUrl != null -> TextDecoration.Underline
                else -> null
            },
            fontFamily = if (span.code) FontFamily.Monospace else null,
            background = if (span.code) HoleRordColors.SurfaceHigh else Color.Unspecified,
            color = if (span.linkUrl != null) accent else Color.Unspecified
        )
        val url = span.linkUrl
        if (url != null) {
            val link = LinkAnnotation.Clickable(
                tag = url,
                styles = TextLinkStyles(
                    style = SpanStyle(
                        color = accent,
                        textDecoration = TextDecoration.Underline
                    )
                ),
                linkInteractionListener = { onLinkClick(url, span.text) }
            )
            withLink(link) {
                withStyle(style) {
                    append(span.text)
                }
            }
        } else {
            withStyle(style) {
                append(span.text)
            }
        }
    }
}

val LocalClockMillis = staticCompositionLocalOf<() -> Long> { { System.currentTimeMillis() } }

@Composable
fun rememberFormattedShortTime(timestamp: Long): String {
    val nowMillis = LocalClockMillis.current()
    return remember(timestamp, nowMillis) {
        formatShortTime(timestamp, nowMillis)
    }
}

fun formatShortTime(timestamp: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }
    val sameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val pattern = when {
        sameDay -> "HH:mm"
        sameYear -> "MM/dd"
        else -> "yy/MM"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))
}

fun formatFullTimestamp(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))
