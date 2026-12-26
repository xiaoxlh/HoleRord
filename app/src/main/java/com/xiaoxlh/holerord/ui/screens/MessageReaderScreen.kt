package com.xiaoxlh.holerord.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.AttachmentStorage
import com.xiaoxlh.holerord.data.model.MailAttachment
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.remote.RichHtmlParser
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.RichMailBody
import com.xiaoxlh.holerord.ui.components.formatFullTimestamp
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec
import java.io.File

@Composable
fun MessageReaderScreen(
    metrics: WatchMetrics,
    message: MailMessage?,
    attachments: List<MailAttachment>,
    isLoading: Boolean,
    onReply: (MailMessage) -> Unit,
    onReplyAll: (MailMessage) -> Unit,
    onForward: (MailMessage) -> Unit,
    onToggleStar: (MailMessage) -> Unit,
    onToggleRead: (MailMessage) -> Unit,
    onArchive: (MailMessage) -> Unit,
    onDelete: (MailMessage) -> Unit,
    onDownloadAttachment: (MailMessage, MailAttachment, onReady: (File) -> Unit, onError: (String) -> Unit) -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    var showPlainOnly by remember(message?.id) { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var downloadingPartIndex by remember { mutableStateOf<Int?>(null) }
    var previewImage by remember { mutableStateOf<Pair<MailAttachment, File>?>(null) }

    if (message == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(HoleRordColors.Background)
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val hasHtml = message.htmlBody.isNotBlank()
    val parsedRich = remember(message.htmlBody) { RichHtmlParser.parse(message.htmlBody) }

    previewImage?.let { (att, file) ->
        ImagePreviewOverlay(
            attachment = att,
            file = file,
            onSave = {
                val saved = AttachmentStorage.saveToPublicDownloads(context, file, att.fileName, att.mimeType)
                val msg = if (saved != null) "${s.attachmentSavedToDownloads}: ${att.fileName}" else s.errorGeneric
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onClose = { previewImage = null }
        )
        return
    }

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = s.reply,
                iconRes = R.drawable.ic_reply,
                onClick = { onReply(message) }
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
                    Text(
                        text = message.subject.ifBlank { s.noSubject },
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Metadata OutlinedCard (tap toggles Rich/Plain when HTML exists)
            item {
                OutlinedCard(
                    onClick = { if (hasHtml) showPlainOnly = !showPlainOnly },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    Text(
                        text = message.fromName.ifBlank { message.fromEmail },
                        style = MaterialTheme.typography.titleSmall,
                        color = HoleRordColors.OnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (message.fromName.isNotBlank() && message.fromEmail.isNotBlank()) {
                        Text(
                            text = message.fromEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = HoleRordColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        Text(
                            text = formatFullTimestamp(message.sentAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = HoleRordColors.OnSurfaceVariant
                        )
                        if (hasHtml) {
                            Text(
                                text = if (showPlainOnly) s.richView else s.plainView,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Pure-Compose WebView-free body
            item {
                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(s.loadingMessage, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    RichMailBody(
                        parsed = parsedRich,
                        plainFallback = message.textBody.ifBlank { message.snippet },
                        showPlainOnly = showPlainOnly,
                        linksHeader = s.linksFound,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }

            if (attachments.isNotEmpty()) {
                item {
                    ListSubHeader(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) {
                        Text("${s.attachments} (${attachments.size})")
                    }
                }
                attachments.forEach { att ->
                    item(key = "att_${att.partIndex}") {
                        val isDownloading = downloadingPartIndex == att.partIndex
                        FilledTonalButton(
                            enabled = downloadingPartIndex == null,
                            onClick = {
                                downloadingPartIndex = att.partIndex
                                onDownloadAttachment(
                                    message,
                                    att,
                                    { file ->
                                        downloadingPartIndex = null
                                        if (AttachmentStorage.isPreviewableImage(att.mimeType, att.fileName)) {
                                            previewImage = att to file
                                        } else {
                                            AttachmentStorage.saveToPublicDownloads(context, file, att.fileName, att.mimeType)
                                            val opened = AttachmentStorage.openWithSystem(context, file, att.mimeType)
                                            val toastText = if (opened) {
                                                s.attachmentSavedToDownloads
                                            } else {
                                                s.attachmentNoViewer
                                            }
                                            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    { err ->
                                        downloadingPartIndex = null
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            icon = {
                                if (isDownloading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_attach),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            label = {
                                Text(att.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            secondaryLabel = { Text(att.formattedSize) }
                        )
                    }
                }
            }

            // WearM3 Expressive ButtonGroup for quick message actions
            item {
                val i1 = remember { MutableInteractionSource() }
                val i2 = remember { MutableInteractionSource() }
                val i3 = remember { MutableInteractionSource() }
                val i4 = remember { MutableInteractionSource() }
                ButtonGroup(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    FilledTonalIconButton(
                        onClick = { onReplyAll(message) },
                        interactionSource = i1,
                        modifier = Modifier.weight(1f).animateWidth(i1),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = HoleRordColors.Surface)
                    ) { Icon(painterResource(R.drawable.ic_reply_all), s.replyAll, modifier = Modifier.size(18.dp)) }

                    FilledTonalIconButton(
                        onClick = { onForward(message) },
                        interactionSource = i2,
                        modifier = Modifier.weight(1f).animateWidth(i2),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = HoleRordColors.Surface)
                    ) { Icon(painterResource(R.drawable.ic_forward), s.forward, modifier = Modifier.size(18.dp)) }

                    FilledTonalIconButton(
                        onClick = { onToggleStar(message) },
                        interactionSource = i3,
                        modifier = Modifier.weight(1f).animateWidth(i3),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = HoleRordColors.Surface)
                    ) {
                        Icon(
                            painter = painterResource(if (message.isStarred) R.drawable.ic_star else R.drawable.ic_star_outline),
                            contentDescription = if (message.isStarred) s.unstar else s.star,
                            tint = if (message.isStarred) HoleRordColors.StarGold else HoleRordColors.OnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { onToggleRead(message) },
                        interactionSource = i4,
                        modifier = Modifier.weight(1f).animateWidth(i4),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = HoleRordColors.Surface)
                    ) {
                        Icon(
                            painter = painterResource(if (message.isRead) R.drawable.ic_mark_unread else R.drawable.ic_mark_read),
                            contentDescription = if (message.isRead) s.markUnread else s.markRead,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            item {
                FilledTonalButton(
                    onClick = { onArchive(message) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_archive), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.archive) }
                )
            }

            item {
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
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
                    label = { Text(s.delete) }
                )
            }
        }
    }

    AlertDialog(
        visible = showDeleteDialog,
        onDismissRequest = { showDeleteDialog = false },
        title = { Text(s.confirmDeleteTitle) },
        text = { Text(s.confirmDeleteMessage) },
        confirmButton = {
            CompactButton(
                onClick = {
                    showDeleteDialog = false
                    onDelete(message)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text(s.confirm) }
        },
        dismissButton = {
            CompactButton(
                onClick = { showDeleteDialog = false },
                colors = ButtonDefaults.filledTonalButtonColors()
            ) { Text(s.cancel) }
        }
    )
}

@Composable
private fun ImagePreviewOverlay(
    attachment: MailAttachment,
    file: File,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    val s = appStrings()
    val bitmap = remember(file.absolutePath) { AttachmentStorage.decodeSampledBitmap(file) }
    var zoomed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HoleRordColors.Background)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = attachment.fileName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = if (zoomed) 2f else 1f,
                        scaleY = if (zoomed) 2f else 1f
                    )
                    .clickable { zoomed = !zoomed }
            )
        } else {
            Text(
                text = s.errorGeneric,
                color = HoleRordColors.OnSurfaceVariant,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(HoleRordColors.Background.copy(alpha = 0.72f))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactButton(
                    onClick = onSave,
                    colors = ButtonDefaults.filledTonalButtonColors()
                ) { Text(s.saveToDownloads) }
                CompactButton(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text(s.close) }
            }
        }
    }
}
