package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

@Composable
fun AccountsScreen(
    metrics: WatchMetrics,
    accounts: List<MailAccount>,
    onSetDefault: (Long) -> Unit,
    onRemoveAccount: (Long) -> Unit,
    onAddAccount: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    var pendingDelete by remember { mutableStateOf<MailAccount?>(null) }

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
                ) { Text(s.manageAccounts) }
            }

            items(accounts, key = { it.id }) { acct ->
                TitleCard(
                    onClick = { if (!acct.isDefault) onSetDefault(acct.id) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    time = if (acct.isDefault) {
                        { Text(s.defaultBadge, color = MaterialTheme.colorScheme.primary) }
                    } else null,
                    title = {
                        Text(acct.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                ) {
                    Text(
                        text = acct.email,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (!acct.isDefault) {
                            CompactButton(
                                onClick = { onSetDefault(acct.id) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = HoleRordColors.SurfaceHigh
                                )
                            ) { Text(s.setDefault) }
                            Spacer(Modifier.width(6.dp))
                        }
                        CompactButton(
                            onClick = { pendingDelete = acct },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = HoleRordColors.ErrorContainer,
                                contentColor = HoleRordColors.OnErrorContainer
                            )
                        ) { Text(s.delete) }
                    }
                }
            }
        }
    }

    AlertDialog(
        visible = pendingDelete != null,
        onDismissRequest = { pendingDelete = null },
        title = { Text(s.removeAccount) },
        text = { Text(s.confirmRemoveAccount) },
        confirmButton = {
            CompactButton(
                onClick = {
                    val target = pendingDelete
                    pendingDelete = null
                    if (target != null) onRemoveAccount(target.id)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text(s.confirm) }
        },
        dismissButton = {
            CompactButton(
                onClick = { pendingDelete = null },
                colors = ButtonDefaults.filledTonalButtonColors()
            ) { Text(s.cancel) }
        }
    )
}
