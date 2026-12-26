package com.xiaoxlh.holerord.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledTonalButton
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
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.SpamWarningBanner
import com.xiaoxlh.holerord.ui.components.StatusBanner
import com.xiaoxlh.holerord.ui.components.UnreadDot
import com.xiaoxlh.holerord.ui.components.rememberFormattedShortTime
import com.xiaoxlh.holerord.ui.i18n.AppStrings
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec
import com.xiaoxlh.holerord.vm.HoleRordUiState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun InboxScreen(
    metrics: WatchMetrics,
    state: HoleRordUiState,
    onOpenMessage: (MailMessage) -> Unit,
    onOpenDraft: (DraftMessage) -> Unit,
    onCompose: () -> Unit,
    onSelectFolder: (MailFolder) -> Unit,
    onOpenMore: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onMarkAllRead: () -> Unit,
    onLoadMore: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val scope = rememberCoroutineScope()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    val folderTitle = localizedFolderName(state.activeFolder, s)
    val isDraftsFolder = state.activeFolder?.role == FolderRole.DRAFTS
    val unread = state.messages.count { !it.isRead }
    var folderPickerExpanded by remember { mutableStateOf(false) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var rootWidthPx by remember { mutableIntStateOf(0) }
    var rootHeightPx by remember { mutableIntStateOf(0) }
    var anchorCenterX by remember { mutableIntStateOf(0) }
    var anchorBottomY by remember { mutableIntStateOf(0) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (folderPickerExpanded) 180f else 0f,
        label = "folderChevron"
    )

    BackHandler(enabled = folderPickerExpanded) {
        folderPickerExpanded = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOrigin = coords.positionInWindow()
                rootWidthPx = coords.size.width
                rootHeightPx = coords.size.height
            }
    ) {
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
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInWindow()
                                        anchorCenterX = (pos.x - rootOrigin.x + coords.size.width / 2f).roundToInt()
                                        anchorBottomY = (pos.y - rootOrigin.y + coords.size.height).roundToInt()
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (folderPickerExpanded) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .clickable(role = Role.Button) {
                                        folderPickerExpanded = !folderPickerExpanded
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        iconForFolderRole(state.activeFolder?.role ?: FolderRole.INBOX)
                                    ),
                                    contentDescription = s.folders,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = folderTitle,
                                    fontWeight = FontWeight.Bold,
                                    color = if (folderPickerExpanded) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        HoleRordColors.OnSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    painter = painterResource(R.drawable.ic_chevron_down),
                                    contentDescription = null,
                                    tint = if (folderPickerExpanded) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        HoleRordColors.OnSurfaceVariant
                                    },
                                    modifier = Modifier
                                        .size(13.dp)
                                        .graphicsLayer { rotationZ = chevronRotation }
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            FilledTonalIconButton(
                                onClick = {
                                    folderPickerExpanded = false
                                    onOpenMore()
                                },
                                modifier = Modifier.size(30.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = HoleRordColors.Surface,
                                    contentColor = HoleRordColors.OnSurface
                                )
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_more_vert),
                                    contentDescription = s.more,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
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
                                fontWeight = if (unread > 0 && !state.isSyncing) FontWeight.SemiBold else FontWeight.Normal,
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

            // WearM3 Expressive 3-icon ButtonGroup: Compose (solid accent), Search, Refresh
            item {
                val cInteraction = remember { MutableInteractionSource() }
                val sInteraction = remember { MutableInteractionSource() }
                val rInteraction = remember { MutableInteractionSource() }
                val primaryColor = MaterialTheme.colorScheme.primary
                val composeIconTint = if (primaryColor.luminance() > 0.42f) {
                    Color(0xFF141416)
                } else {
                    Color(0xFFFFFFFF)
                }
                ButtonGroup(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    FilledTonalIconButton(
                        onClick = onCompose,
                        interactionSource = cInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(cInteraction),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = primaryColor,
                            contentColor = composeIconTint
                        )
                    ) {
                        Icon(painterResource(R.drawable.ic_edit), contentDescription = s.compose, modifier = Modifier.size(18.dp))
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

            if (state.activeFolder?.role == FolderRole.SPAM) {
                item(key = "spam_risk_banner") {
                    SpamWarningBanner(
                        spec = spec,
                        title = s.spamRiskTitle,
                        body = s.spamRiskBody
                    )
                }
            }

            state.errorBanner?.let { err ->
                item {
                    StatusBanner(spec = spec, text = err, isError = true, onDismiss = onDismissBanner)
                }
            }
            state.statusNotice?.let { notice ->
                item {
                    StatusBanner(spec = spec, text = notice, isError = false, onDismiss = onDismissBanner)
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
                                Text(
                                    text = timeLabel,
                                    fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.SemiBold
                                )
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
                                    fontWeight = if (msg.isRead) FontWeight.Medium else FontWeight.Bold,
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
                            color = if (msg.isRead) HoleRordColors.OnSurface.copy(alpha = 0.88f) else HoleRordColors.OnSurface,
                            fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.SemiBold,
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
            if ((isDraftsFolder && state.drafts.size >= 3) || (!isDraftsFolder && state.messages.size >= 3)) {
                item(key = "scroll_to_top") {
                    FilledTonalButton(
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_chevron_down),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = 180f }
                            )
                        },
                        label = {
                            Text(
                                text = s.backToTop,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    }

        // Transparent click-outside catcher (no dim scrim)
        val dismissInteraction = remember { MutableInteractionSource() }
        if (folderPickerExpanded && state.folders.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = dismissInteraction,
                        indication = null
                    ) { folderPickerExpanded = false }
            )
        }

        // Compact anchored folder dropdown glued directly beneath the folder button with crown scroll
        val density = LocalDensity.current
        val dropdownWidth = (metrics.screenWidthDp * 0.64f).coerceIn(136f, 176f).dp
        val dropdownMaxHeight = (metrics.screenHeightDp * 0.46f).coerceIn(104f, 148f).dp
        val menuWidthPx = with(density) { dropdownWidth.roundToPx() }
        val maxHeightPx = with(density) { dropdownMaxHeight.roundToPx() }
        val gapPx = with(density) { 4.dp.roundToPx() }
        val sideMarginPx = with(density) { (metrics.horizontalPadding + 6.dp).roundToPx() }
        val bottomMarginPx = with(density) { (if (metrics.isRound) 16.dp else 8.dp).roundToPx() }
        val menuX = (anchorCenterX - menuWidthPx / 2).coerceIn(
            sideMarginPx,
            (rootWidthPx - menuWidthPx - sideMarginPx).coerceAtLeast(sideMarginPx)
        )
        val menuY = (anchorBottomY + gapPx).coerceIn(
            0,
            (rootHeightPx - maxHeightPx - bottomMarginPx).coerceAtLeast(0)
        )
        AnimatedVisibility(
            visible = folderPickerExpanded && state.folders.isNotEmpty(),
            enter = fadeIn() + scaleIn(
                initialScale = 0.92f,
                transformOrigin = TransformOrigin(0.5f, 0f)
            ),
            exit = fadeOut() + scaleOut(
                targetScale = 0.92f,
                transformOrigin = TransformOrigin(0.5f, 0f)
            ),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(x = menuX, y = menuY) }
        ) {
            val menuListState = rememberLazyListState()
            val menuFocusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                runCatching { menuFocusRequester.requestFocus() }
            }

            Box(
                modifier = Modifier
                    .width(dropdownWidth)
                    .heightIn(max = dropdownMaxHeight)
                    .clip(RoundedCornerShape(16.dp))
                    .background(HoleRordColors.SurfaceHigh)
                    .border(1.dp, HoleRordColors.Outline, RoundedCornerShape(16.dp))
            ) {
                LazyColumn(
                    state = menuListState,
                    contentPadding = PaddingValues(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onRotaryScrollEvent { event ->
                            scope.launch { menuListState.scrollBy(event.verticalScrollPixels) }
                            true
                        }
                        .focusRequester(menuFocusRequester)
                        .focusable()
                ) {
                    lazyItems(state.folders, key = { "float_folder_${it.remoteName}" }) { folder ->
                        val isSelected = folder.remoteName == state.activeFolder?.remoteName
                        val badge = if (folder.role == FolderRole.DRAFTS) state.drafts.size else folder.unreadCount
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                )
                                .clickable(role = Role.Button) {
                                    folderPickerExpanded = false
                                    onSelectFolder(folder)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                painter = painterResource(iconForFolderRole(folder.role)),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else HoleRordColors.OnSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = localizedFolderName(folder, s),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else HoleRordColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (badge > 0) {
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = badge.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            if (isSelected) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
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
