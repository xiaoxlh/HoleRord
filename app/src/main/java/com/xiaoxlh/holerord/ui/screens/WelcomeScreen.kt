package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextToggleButton
import androidx.wear.compose.material3.TextToggleButtonDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.AppLanguage
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

@Composable
fun WelcomeScreen(
    metrics: WatchMetrics,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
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
                        Image(
                            painter = painterResource(R.drawable.holerord_logo),
                            contentDescription = s.appName,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = HoleRordColors.OnSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = s.welcomeTagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = HoleRordColors.OnSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // WearM3 Expressive shape-morphing ButtonGroup for language selection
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
                        Text(text = s.tryDemoInbox, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                )
            }
        }
    }
}
