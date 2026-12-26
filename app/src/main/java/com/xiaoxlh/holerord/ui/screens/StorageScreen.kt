package com.xiaoxlh.holerord.ui.screens

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.model.StorageCleanAction
import com.xiaoxlh.holerord.data.model.StorageStats
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

@Composable
fun StorageScreen(
    metrics: WatchMetrics,
    stats: StorageStats?,
    isCleaning: Boolean,
    onRefresh: () -> Unit,
    onClean: (StorageCleanAction, () -> Unit) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    var pendingAction by remember { mutableStateOf<StorageCleanAction?>(null) }

    LaunchedEffect(Unit) { onRefresh() }

    fun runClean(action: StorageCleanAction) {
        onClean(action) {
            Toast.makeText(context, s.storageCleaned, Toast.LENGTH_SHORT).show()
        }
    }

    fun formatBytes(bytes: Long): String = Formatter.formatShortFileSize(context, bytes)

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
                ) { Text(s.storage) }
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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stats?.let { formatBytes(it.totalBytes) } ?: s.storageCalculating,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = s.storageTotal,
                            style = MaterialTheme.typography.labelSmall,
                            color = HoleRordColors.OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                ListSubHeader(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) { Text(s.storageBreakdown) }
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
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        StorageDetailLine(
                            label = s.storageDatabase,
                            value = stats?.let { formatBytes(it.databaseBytes) } ?: "—",
                            sub = stats?.let { s.storageMessagesCount(it.messageCount, it.bodyLoadedCount) }
                        )
                        StorageDetailLine(
                            label = s.storageAttachments,
                            value = stats?.let { formatBytes(it.attachmentCacheBytes) } ?: "—"
                        )
                        StorageDetailLine(
                            label = s.storageOtherCache,
                            value = stats?.let { formatBytes(it.otherCacheBytes) } ?: "—"
                        )
                        StorageDetailLine(
                            label = s.storageSettings,
                            value = stats?.let { formatBytes(it.settingsBytes) } ?: "—"
                        )
                        StorageDetailLine(
                            label = s.drafts,
                            value = stats?.let { s.storageDraftsCount(it.draftCount) } ?: "—"
                        )
                    }
                }
            }

            item {
                ListSubHeader(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) { Text(s.storageCleanup) }
            }

            item {
                FilledTonalButton(
                    onClick = { runClean(StorageCleanAction.ATTACHMENT_CACHE) },
                    enabled = !isCleaning,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_attach), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.cleanAttachments, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = stats?.let {
                        { Text(formatBytes(it.attachmentCacheBytes), color = HoleRordColors.OnSurfaceVariant) }
                    }
                )
            }

            item {
                FilledTonalButton(
                    onClick = { runClean(StorageCleanAction.OTHER_CACHE) },
                    enabled = !isCleaning,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_storage), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.cleanOtherCache, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = stats?.let {
                        { Text(formatBytes(it.otherCacheBytes), color = HoleRordColors.OnSurfaceVariant) }
                    }
                )
            }

            item {
                FilledTonalButton(
                    onClick = { pendingAction = StorageCleanAction.MESSAGE_BODIES },
                    enabled = !isCleaning,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_inbox), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.cleanBodies, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            item {
                OutlinedButton(
                    onClick = { pendingAction = StorageCleanAction.ALL_MAIL },
                    enabled = !isCleaning,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    label = { Text(s.clearCache, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            item {
                OutlinedButton(
                    onClick = { pendingAction = StorageCleanAction.DRAFTS },
                    enabled = !isCleaning,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HoleRordColors.Error),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_trash),
                            contentDescription = null,
                            tint = HoleRordColors.Error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = { Text(s.cleanDrafts, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            item {
                Text(
                    text = s.storageLocalOnlyHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }

    AlertDialog(
        visible = pendingAction != null,
        onDismissRequest = { pendingAction = null },
        title = {
            Text(
                text = when (pendingAction) {
                    StorageCleanAction.MESSAGE_BODIES -> s.cleanBodies
                    StorageCleanAction.ALL_MAIL -> s.clearCache
                    StorageCleanAction.DRAFTS -> s.cleanDrafts
                    else -> s.storageCleanup
                }
            )
        },
        text = {
            Text(
                text = when (pendingAction) {
                    StorageCleanAction.MESSAGE_BODIES -> s.cleanBodiesConfirm
                    StorageCleanAction.ALL_MAIL -> s.cleanAllMailConfirm
                    StorageCleanAction.DRAFTS -> s.cleanDraftsConfirm
                    else -> ""
                }
            )
        },
        confirmButton = {
            CompactButton(
                onClick = {
                    val action = pendingAction
                    pendingAction = null
                    if (action != null) runClean(action)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text(s.confirm) }
        },
        dismissButton = {
            CompactButton(
                onClick = { pendingAction = null },
                colors = ButtonDefaults.filledTonalButtonColors()
            ) { Text(s.cancel) }
        }
    )
}

@Composable
private fun StorageDetailLine(label: String, value: String, sub: String? = null) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HoleRordColors.OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = HoleRordColors.OnSurface,
                maxLines = 1
            )
        }
        if (!sub.isNullOrBlank()) {
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
