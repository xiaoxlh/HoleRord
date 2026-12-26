package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.model.DraftMessage
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.StatusBanner
import com.xiaoxlh.holerord.ui.components.UnreadDot
import com.xiaoxlh.holerord.ui.components.rememberFormattedShortTime
import com.xiaoxlh.holerord.ui.i18n.AppStrings
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec
import com.xiaoxlh.holerord.vm.HoleRordUiState

@Composable
fun InboxScreen(
    metrics: WatchMetrics,
    state: HoleRordUiState,
    onOpenMessage: (MailMessage) -> Unit,
    onOpenDraft: (DraftMessage) -> Unit,
    onCompose: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onMarkAllRead: () -> Unit,
    onLoadMore: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    val folderTitle = localizedFolderName(state.activeFolder, s)
    val isDraftsFolder = state.activeFolder?.role == FolderRole.DRAFTS
    val unread = state.messages.count { !it.isRead }

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = s.compose,
                iconRes = R.drawable.ic_edit,
                onClick = onCompose
            )
        }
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
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = folderTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = when {
                            state.isSyncing -> s.syncing
                            unread > 0 -> s.unreadCount(unread)
                            state.activeAccount?.isDemo == true -> s.demoModeBadge
                            else -> state.activeAccount?.email.orEmpty()
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unread > 0 && !state.isSyncing) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    HoleRordColors.OnSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // WearM3 Expressive ButtonGroup for quick mailbox actions
            item {
                val fInteraction = remember { MutableInteractionSource() }
                val sInteraction = remember { MutableInteractionSource() }
                val rInteraction = remember { MutableInteractionSource() }
                ButtonGroup(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    FilledTonalIconButton(
                        onClick = onOpenFolders,
                        interactionSource = fInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(fInteraction),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = HoleRordColors.Surface,
                            contentColor = HoleRordColors.OnSurface
                        )
                    ) {
                        Icon(painterResource(R.drawable.ic_folder), contentDescription = s.folders, modifier = Modifier.size(18.dp))
                    }
                    FilledTonalIconButton(
                        onClick = onOpenSearch,
                        interactionSource = sInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(sInteraction),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = HoleRordColors.Surface,
                            contentColor = HoleRordColors.OnSurface
                        )
                    ) {
                        Icon(painterResource(R.drawable.ic_search), contentDescription = s.search, modifier = Modifier.size(18.dp))
                    }
                    FilledTonalIconButton(
                        onClick = onRefresh,
                        enabled = !state.isSyncing,
                        interactionSource = rInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(rInteraction),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = HoleRordColors.Surface,
                            contentColor = HoleRordColors.OnSurface
                        )
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(painterResource(R.drawable.ic_refresh), contentDescription = s.refresh, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            state.errorBanner?.let { err ->
                item {
                    StatusBanner(text = err, isError = true, onDismiss = onDismissBanner)
                }
            }
            state.statusNotice?.let { notice ->
                item {
                    StatusBanner(text = notice, isError = false, onDismiss = onDismissBanner)
                }
            }

            if (isDraftsFolder) {
                if (state.drafts.isEmpty()) {
                    item { EmptyInboxState(s.noMessages, s.noMessagesHint) }
                } else {
                    items(state.drafts, key = { "draft_${it.id}" }) { draft ->
                        val timeLabel = rememberFormattedShortTime(draft.updatedAt)
                        TitleCard(
                            onClick = { onOpenDraft(draft) },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            time = { Text(timeLabel) },
                            title = {
                                Text(
                                    text = draft.toAddresses.ifBlank { s.drafts },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        ) {
                            Text(
                                text = draft.subject.ifBlank { s.noSubject },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (state.messages.isEmpty()) {
                item { EmptyInboxState(s.noMessages, s.noMessagesHint) }
            } else {
                items(state.messages, key = { it.id }) { msg ->
                    val timeLabel = rememberFormattedShortTime(msg.sentAt)
                    val cardColors = if (msg.isRead) {
                        CardDefaults.cardColors(
                            containerColor = HoleRordColors.SurfaceLow,
                            titleColor = HoleRordColors.OnSurfaceVariant,
                            subtitleColor = HoleRordColors.OnSurface,
                            contentColor = HoleRordColors.OnSurfaceVariant,
                            timeColor = HoleRordColors.OnSurfaceVariant
                        )
                    } else {
                        CardDefaults.cardColors(
                            containerColor = HoleRordColors.SurfaceHigh,
                            titleColor = HoleRordColors.OnSurface,
                            subtitleColor = HoleRordColors.OnSurface,
                            contentColor = HoleRordColors.OnSurfaceVariant,
                            timeColor = MaterialTheme.colorScheme.primary
                        )
                    }

                    TitleCard(
                        onClick = { onOpenMessage(msg) },
                        colors = cardColors,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        time = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (msg.hasAttachments) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_attach),
                                        contentDescription = null,
                                        tint = HoleRordColors.OnSurfaceVariant,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                }
                                if (msg.isStarred) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_star),
                                        contentDescription = null,
                                        tint = HoleRordColors.StarGold,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                }
                                Text(timeLabel)
                            }
                        },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!msg.isRead) {
                                    UnreadDot()
                                    Spacer(Modifier.width(5.dp))
                                }
                                Text(
                                    text = msg.senderLabel,
                                    fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        subtitle = if (msg.snippet.isNotBlank()) {
                            {
                                Text(
                                    text = msg.snippet,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else null
                    ) {
                        Text(
                            text = msg.subject.ifBlank { s.noSubject },
                            color = HoleRordColors.OnSurface,
                            fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (unread > 0 && !isDraftsFolder && state.activeFolder?.role != FolderRole.STARRED) {
                item(key = "mark_all_read") {
                    OutlinedButton(
                        onClick = onMarkAllRead,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_mark_read),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = s.markAllRead,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            if (!isDraftsFolder &&
                state.activeAccount?.isDemo == false &&
                state.activeFolder?.role != FolderRole.STARRED &&
                state.canLoadMore &&
                state.messages.isNotEmpty()
            ) {
                item(key = "load_more") {
                    OutlinedButton(
                        onClick = onLoadMore,
                        enabled = !state.isLoadingMore && !state.isSyncing,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        icon = {
                            if (state.isLoadingMore) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_refresh),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = if (state.isLoadingMore) s.loadingMore else s.loadMore,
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

@Composable
private fun EmptyInboxState(title: String, hint: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp, horizontal = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = HoleRordColors.OnSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = HoleRordColors.OnSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

fun localizedFolderName(folder: MailFolder?, s: AppStrings): String = when (folder?.role) {
    FolderRole.INBOX, null -> s.inbox
    FolderRole.STARRED -> s.starred
    FolderRole.SENT -> s.sent
    FolderRole.DRAFTS -> s.drafts
    FolderRole.ARCHIVE -> s.archive
    FolderRole.TRASH -> s.trash
    FolderRole.SPAM -> s.spam
    FolderRole.CUSTOM -> folder.displayName
}
