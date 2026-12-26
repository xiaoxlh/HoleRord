package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

@Composable
fun FoldersScreen(
    metrics: WatchMetrics,
    accounts: List<MailAccount>,
    activeAccount: MailAccount?,
    folders: List<MailFolder>,
    activeFolder: MailFolder?,
    draftCount: Int,
    onSelectAccount: (MailAccount) -> Unit,
    onSelectFolder: (MailFolder) -> Unit,
    onAddAccount: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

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
                ) { Text(s.folders) }
            }

            if (accounts.isNotEmpty()) {
                item {
                    ListSubHeader(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) { Text(s.accounts) }
                }
                items(accounts, key = { "acct_${it.id}" }) { acct ->
                    val selected = acct.id == activeAccount?.id
                    if (selected) {
                        FilledTonalButton(
                            onClick = { onSelectAccount(acct) },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                secondaryContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                iconColor = MaterialTheme.colorScheme.primary
                            ),
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_person),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = { Text(acct.label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            secondaryLabel = { Text(acct.email, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    } else {
                        FilledTonalButton(
                            onClick = { onSelectAccount(acct) },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            icon = { Icon(painterResource(R.drawable.ic_person), null, modifier = Modifier.size(18.dp)) },
                            label = { Text(acct.label, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            secondaryLabel = { Text(acct.email, maxLines = 1, overflow = TextOverflow.Ellipsis) }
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
                ) { Text(s.folders) }
            }

            items(folders, key = { "folder_${it.remoteName}" }) { folder ->
                val isSelected = folder.remoteName == activeFolder?.remoteName
                val badge = if (folder.role == FolderRole.DRAFTS) draftCount else folder.unreadCount
                FilledTonalButton(
                    onClick = { onSelectFolder(folder) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    colors = if (isSelected) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = HoleRordColors.SurfaceHigh,
                            contentColor = HoleRordColors.OnSurface
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = HoleRordColors.Surface,
                            contentColor = HoleRordColors.OnSurface
                        )
                    },
                    icon = {
                        Icon(
                            painter = painterResource(iconForFolderRole(folder.role)),
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else HoleRordColors.OnSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            text = localizedFolderName(folder, s),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    secondaryLabel = if (badge > 0) {
                        { Text(s.unreadCount(badge), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) }
                    } else null
                )
            }

            item {
                OutlinedButton(
                    onClick = onAddAccount,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_add), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.addMailAccount, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            item {
                OutlinedButton(
                    onClick = onOpenSettings,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_settings), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.settings, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
    }
}

private fun iconForFolderRole(role: FolderRole): Int = when (role) {
    FolderRole.INBOX -> R.drawable.ic_inbox
    FolderRole.STARRED -> R.drawable.ic_star
    FolderRole.SENT -> R.drawable.ic_send
    FolderRole.DRAFTS -> R.drawable.ic_draft
    FolderRole.ARCHIVE -> R.drawable.ic_archive
    FolderRole.TRASH -> R.drawable.ic_trash
    FolderRole.SPAM, FolderRole.CUSTOM -> R.drawable.ic_folder
}
