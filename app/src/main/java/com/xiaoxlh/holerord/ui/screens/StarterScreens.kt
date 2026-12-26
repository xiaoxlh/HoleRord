package com.xiaoxlh.holerord.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextToggleButton
import androidx.wear.compose.material3.TextToggleButtonDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.AppLanguage
import com.xiaoxlh.holerord.ui.i18n.ChineseStrings
import com.xiaoxlh.holerord.ui.i18n.EnglishStrings
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
private fun StepDots(currentStep: Int, totalSteps: Int = 4, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        repeat(totalSteps) { index ->
            val active = index == currentStep
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .width(if (active) 12.dp else 4.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else HoleRordColors.OutlineVariant
                    )
            )
        }
    }
}

/**
 * Step 1: Pure brand showcase — Logo, HoleRord, official slogan, subtle 350ms entrance fade,
 * and a single Get Started action.
 */
@Composable
fun StarterBrandScreen(
    metrics: WatchMetrics,
    onStart: () -> Unit
) {
    val s = appStrings()
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 350))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HoleRordColors.Background)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = if (metrics.isRound) 28.dp else 12.dp,
                    bottom = if (metrics.isRound) 54.dp else 64.dp
                )
                .graphicsLayer {
                    alpha = progress.value
                    translationY = (1f - progress.value) * 18f
                }
        ) {
            StepDots(currentStep = 0)
            Spacer(Modifier.height(8.dp))
            Image(
                painter = painterResource(R.drawable.holerord_logo),
                contentDescription = s.appName,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(15.dp))
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.appName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HoleRordColors.OnSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = ChineseStrings.welcomeTagline,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = HoleRordColors.OnSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = EnglishStrings.welcomeTagline,
                style = MaterialTheme.typography.bodyExtraSmall,
                color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (metrics.isRound) 0.dp else 4.dp)
        ) {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = "${ChineseStrings.starterGetStarted} / ${EnglishStrings.starterGetStarted}",
                iconRes = null,
                onClick = onStart
            )
        }
    }
}

/**
 * Step 2: Language picker + concise 3-card quick guide for watch gestures and actions.
 */
@Composable
fun StarterGuideScreen(
    metrics: WatchMetrics,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onNext: () -> Unit,
    standalone: Boolean = false
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = if (standalone) s.ok else s.starterNext,
                iconRes = R.drawable.ic_check,
                onClick = onNext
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (!standalone) {
                            StepDots(currentStep = 1)
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(s.starterGuideTitle, textAlign = TextAlign.Center)
                    }
                }
            }

            if (!standalone) {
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
                                checked = lang == currentLanguage,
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
                                Text(
                                    text = if (lang == AppLanguage.EN) "EN" else "中文",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item {
                GuideCard(
                    spec = spec,
                    iconRes = R.drawable.ic_inbox,
                    title = s.starterGuideCrownTitle,
                    body = s.starterGuideCrownBody
                )
            }

            item {
                GuideCard(
                    spec = spec,
                    iconRes = R.drawable.ic_back,
                    title = s.starterGuideSwipeTitle,
                    body = s.starterGuideSwipeBody
                )
            }

            item {
                GuideCard(
                    spec = spec,
                    iconRes = R.drawable.ic_edit,
                    title = s.starterGuideActionsTitle,
                    body = s.starterGuideActionsBody
                )
            }
        }
    }
}

@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.GuideCard(
    spec: androidx.wear.compose.material3.lazy.TransformationSpec,
    iconRes: Int,
    title: String,
    body: String
) {
    OutlinedCard(
        onClick = {},
        enabled = false,
        transformation = SurfaceTransformation(spec),
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HoleRordColors.OnSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = HoleRordColors.OnSurfaceVariant
                )
            }
        }
    }
}

/**
 * Step 3: Warm, plain-language User Agreement & Privacy Policy.
 * During initial Starter flow, the Agree button unlocks only after scrolling to the bottom.
 */
@Composable
fun StarterTermsScreen(
    metrics: WatchMetrics,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
    standalone: Boolean = false
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    var hasReachedBottom by remember { mutableStateOf(standalone) }

    if (!standalone) {
        LaunchedEffect(listState) {
            snapshotFlow {
                val info = listState.layoutInfo
                val total = info.totalItemsCount
                val lastVisible = info.visibleItems.lastOrNull()?.index ?: -1
                total > 0 && (!listState.canScrollForward || lastVisible >= total - 1)
            }
                .distinctUntilChanged()
                .collect { atBottom ->
                    if (atBottom) hasReachedBottom = true
                }
        }
    }

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = when {
                    standalone -> s.ok
                    hasReachedBottom -> s.starterAgreeContinue
                    else -> s.starterScrollToBottom
                },
                iconRes = if (standalone || hasReachedBottom) R.drawable.ic_check else null,
                enabled = standalone || hasReachedBottom,
                onClick = onAgree
            )
        }
    ) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (!standalone) {
                            StepDots(currentStep = 2)
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(s.starterTermsTitle, textAlign = TextAlign.Center)
                    }
                }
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
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = s.starterTermsSectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.starterTermsBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = HoleRordColors.OnSurfaceVariant
                        )
                    }
                }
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
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = s.starterPrivacySectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.starterPrivacyBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = HoleRordColors.OnSurfaceVariant
                        )
                    }
                }
            }

            if (!standalone) {
                item {
                    OutlinedButton(
                        onClick = onDecline,
                        transformation = SurfaceTransformation(spec),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HoleRordColors.Error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        label = {
                            Text(
                                text = s.starterDeclineExit,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * Step 4: Final choice — Add a real mail account or explore sample emails.
 */
@Composable
fun StarterReadyScreen(
    metrics: WatchMetrics,
    onAddAccount: () -> Unit,
    onLoadDemo: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = s.addMailAccount,
                iconRes = R.drawable.ic_add,
                onClick = onAddAccount
            )
        }
    ) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        StepDots(currentStep = 3)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = s.starterReadyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = HoleRordColors.OnSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = s.starterReadySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = HoleRordColors.OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                FilledTonalButton(
                    onClick = onLoadDemo,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_inbox),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = s.tryDemoInbox,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}
