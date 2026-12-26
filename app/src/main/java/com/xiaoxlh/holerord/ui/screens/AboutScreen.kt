package com.xiaoxlh.holerord.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.BuildConfig
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

private const val REPO_URL = "https://github.com/xiaoxlh/HoleRord"

@Composable
fun AboutScreen(
    metrics: WatchMetrics,
    onOpenLicenses: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState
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
                ) { Text(s.about) }
            }

            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.holerord_logo),
                        contentDescription = s.appName,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = HoleRordColors.OnSurface,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${if (metrics.isRound) s.screenModeRound else s.screenModeSquare} · ${metrics.screenWidthDp}×${metrics.screenHeightDp}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = HoleRordColors.OnSurfaceVariant
                    )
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
                        InfoLine(s.aboutAuthor, "xiaoxlh")
                        InfoLine(s.aboutLicense, "Apache License 2.0")
                    }
                }
            }

            item {
                FilledTonalButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_link), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.aboutRepo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = {
                        Text(
                            text = "github.com/xiaoxlh/HoleRord",
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            item {
                FilledTonalButton(
                    onClick = onOpenLicenses,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_info), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.openSourceLicenses, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            item {
                FilledTonalButton(
                    onClick = onOpenTerms,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_check), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.aboutTermsAndPrivacy, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            item {
                FilledTonalButton(
                    onClick = onOpenGuide,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_inbox), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.aboutQuickGuide, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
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
                            text = s.aboutPrivacyTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = s.aboutPrivacyBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = HoleRordColors.OnSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    text = s.welcomeTagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HoleRordColors.OnSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = HoleRordColors.OnSurface
        )
    }
}
