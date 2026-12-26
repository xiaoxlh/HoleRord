package com.xiaoxlh.holerord.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CircularProgressIndicator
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
import com.xiaoxlh.holerord.data.AttachmentPickerHelper
import com.xiaoxlh.holerord.data.model.OutgoingAttachment
import com.xiaoxlh.holerord.data.remote.OutboundRichFormatter
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.StatusBanner
import com.xiaoxlh.holerord.ui.components.WearFieldRow
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.navigation.Route
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec
import kotlinx.coroutines.launch
import java.io.File

private enum class ComposeField { TO, CC, SUBJECT }
private enum class ComposeSubScreen { NONE, BODY_EDITOR, BUILTIN_MEDIA, BUILTIN_FILE }

@Composable
fun ComposeScreen(
    metrics: WatchMetrics,
    args: Route.Compose,
    onSend: (
        to: String,
        cc: String,
        subject: String,
        body: String,
        htmlBody: String?,
        attachments: List<OutgoingAttachment>,
        inReplyTo: String,
        draftId: Long,
        onDone: () -> Unit,
        onErr: (String) -> Unit
    ) -> Unit,
    onSaveDraft: (to: String, cc: String, subject: String, body: String, inReplyTo: String, draftId: Long, onSaved: (Long) -> Unit) -> Unit,
    onSentFinished: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    val hasSystemMedia = remember { AttachmentPickerHelper.hasSystemMediaPicker(context) }
    val hasSystemFile = remember { AttachmentPickerHelper.hasSystemFilePicker(context) }

    var to by remember { mutableStateOf(args.initialTo) }
    var cc by remember { mutableStateOf(args.initialCc) }
    var subject by remember { mutableStateOf(args.initialSubject) }
    var body by remember { mutableStateOf(args.initialBody) }
    var isRichText by remember { mutableStateOf(OutboundRichFormatter.hasRichSyntax(args.initialBody)) }
    var attachments by remember { mutableStateOf<List<OutgoingAttachment>>(emptyList()) }
    var currentDraftId by remember { mutableLongStateOf(args.draftId) }

    var editingField by remember { mutableStateOf<ComposeField?>(null) }
    var subScreen by remember { mutableStateOf(ComposeSubScreen.NONE) }
    var isSending by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    fun appendAttachment(att: OutgoingAttachment) {
        val currentTotal = attachments.sumOf { it.sizeBytes }
        if (currentTotal + att.sizeBytes > AttachmentPickerHelper.MAX_TOTAL_ATTACHMENT_BYTES) {
            if (att.isTempCopy) runCatching { File(att.localPath).delete() }
            statusText = s.attachmentTooLarge
            isError = true
            return
        }
        attachments = attachments + att
        statusText = null
        isError = false
    }

    val systemMediaLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data
            if (uri != null) {
                scope.launch {
                    val staged = AttachmentPickerHelper.stageFromUri(context, uri)
                    if (staged != null) {
                        appendAttachment(staged)
                    } else {
                        statusText = s.errorGeneric
                        isError = true
                    }
                }
            }
        }
    }

    val systemFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data
            if (uri != null) {
                scope.launch {
                    val staged = AttachmentPickerHelper.stageFromUri(context, uri)
                    if (staged != null) {
                        appendAttachment(staged)
                    } else {
                        statusText = s.errorGeneric
                        isError = true
                    }
                }
            }
        }
    }

    when (subScreen) {
        ComposeSubScreen.BODY_EDITOR -> {
            ComposeBodyEditorScreen(
                metrics = metrics,
                initialText = body,
                initialRich = isRichText,
                onConfirm = { newText, rich ->
                    body = newText
                    isRichText = rich
                    subScreen = ComposeSubScreen.NONE
                }
            )
            return
        }
        ComposeSubScreen.BUILTIN_MEDIA -> {
            BuiltInMediaPickerScreen(
                metrics = metrics,
                onPicked = { att ->
                    appendAttachment(att)
                    subScreen = ComposeSubScreen.NONE
                },
                onBack = { subScreen = ComposeSubScreen.NONE }
            )
            return
        }
        ComposeSubScreen.BUILTIN_FILE -> {
            BuiltInFilePickerScreen(
                metrics = metrics,
                onPicked = { att ->
                    appendAttachment(att)
                    subScreen = ComposeSubScreen.NONE
                },
                onBack = { subScreen = ComposeSubScreen.NONE }
            )
            return
        }
        ComposeSubScreen.NONE -> Unit
    }

    editingField?.let { field ->
        TextInputScreen(
            metrics = metrics,
            title = when (field) {
                ComposeField.TO -> s.to
                ComposeField.CC -> s.cc
                ComposeField.SUBJECT -> s.subjectHint
            },
            initialValue = when (field) {
                ComposeField.TO -> to
                ComposeField.CC -> cc
                ComposeField.SUBJECT -> subject
            },
            placeholder = when (field) {
                ComposeField.TO -> s.toHint
                ComposeField.CC -> s.ccHint
                ComposeField.SUBJECT -> s.subjectHint
            },
            singleLine = true,
            keyboardType = if (field == ComposeField.TO || field == ComposeField.CC) {
                KeyboardType.Email
            } else {
                KeyboardType.Text
            },
            onConfirm = { newVal ->
                when (field) {
                    ComposeField.TO -> to = newVal
                    ComposeField.CC -> cc = newVal
                    ComposeField.SUBJECT -> subject = newVal
                }
                editingField = null
            }
        )
        return
    }

    fun triggerSend() {
        val trimmedTo = to.trim()
        if (trimmedTo.isEmpty()) {
            statusText = s.recipientRequired
            isError = true
            return
        }
        isSending = true
        statusText = null
        isError = false
        val plainToSend = if (isRichText) OutboundRichFormatter.toPlainText(body) else body
        val htmlToSend = if (isRichText) OutboundRichFormatter.toHtml(body) else null
        onSend(
            trimmedTo,
            cc.trim(),
            subject.trim(),
            plainToSend,
            htmlToSend,
            attachments,
            args.inReplyTo,
            currentDraftId,
            {
                isSending = false
                onSentFinished()
            },
            { err ->
                isSending = false
                statusText = err
                isError = true
            }
        )
    }

    val bodyRowLabel = if (isRichText) "${s.compose} · ${s.richView}" else s.compose

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = if (isSending) s.sending else s.send,
                iconRes = R.drawable.ic_send,
                enabled = !isSending,
                onClick = ::triggerSend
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
                    Text(
                        text = if (args.isReply) s.reply else s.newMessage,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            statusText?.let { msg ->
                item {
                    StatusBanner(spec = spec, text = msg, isError = isError, onDismiss = { statusText = null })
                }
            }

            if (isSending) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(s.sending, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (args.isReply) {
                item {
                    ListSubHeader(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) { Text(s.quickReplies) }
                }
                s.quickReplyChoices.forEachIndexed { idx, phrase ->
                    item(key = "qr_$idx") {
                        FilledTonalButton(
                            onClick = {
                                body = if (body.isBlank()) phrase else "$phrase\n\n$body"
                            },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            label = { Text(phrase, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            item { WearFieldRow(spec, s.to, to, s.toHint) { editingField = ComposeField.TO } }
            item { WearFieldRow(spec, s.cc, cc, s.ccHint) { editingField = ComposeField.CC } }
            item { WearFieldRow(spec, s.subjectHint, subject, s.subjectHint) { editingField = ComposeField.SUBJECT } }
            item {
                WearFieldRow(
                    spec = spec,
                    label = bodyRowLabel,
                    value = body,
                    placeholder = if (isRichText) s.richBodyHint else s.bodyHint
                ) { subScreen = ComposeSubScreen.BODY_EDITOR }
            }

            item {
                ListSubHeader(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    Text(
                        if (attachments.isEmpty()) s.attachments
                        else "${s.attachments} (${attachments.size})"
                    )
                }
            }

            items(attachments, key = { it.id }) { att ->
                FilledTonalButton(
                    onClick = {
                        attachments = attachments.filterNot { it.id == att.id }
                        if (att.isTempCopy) runCatching { File(att.localPath).delete() }
                    },
                    enabled = !isSending,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = s.removeAttachmentHint,
                            tint = HoleRordColors.Error,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = att.fileName,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    secondaryLabel = {
                        Text(
                            text = "${att.formattedSize} · ${s.removeAttachmentHint}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            item {
                FilledTonalButton(
                    onClick = {
                        if (hasSystemMedia) {
                            try {
                                systemMediaLauncher.launch(AttachmentPickerHelper.createSystemMediaIntent(context))
                            } catch (_: ActivityNotFoundException) {
                                subScreen = ComposeSubScreen.BUILTIN_MEDIA
                            }
                        } else {
                            subScreen = ComposeSubScreen.BUILTIN_MEDIA
                        }
                    },
                    enabled = !isSending,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_attach),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = { Text(s.addPhotoVideo, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = {
                        Text(
                            text = if (hasSystemMedia) s.pickerModeSystem else s.pickerModeBuiltIn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            item {
                FilledTonalButton(
                    onClick = {
                        if (hasSystemFile) {
                            try {
                                systemFileLauncher.launch(AttachmentPickerHelper.createSystemFileIntent())
                            } catch (_: ActivityNotFoundException) {
                                subScreen = ComposeSubScreen.BUILTIN_FILE
                            }
                        } else {
                            subScreen = ComposeSubScreen.BUILTIN_FILE
                        }
                    },
                    enabled = !isSending,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_folder),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = { Text(s.addFile, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = {
                        Text(
                            text = if (hasSystemFile) s.pickerModeSystem else s.pickerModeBuiltIn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            if (hasSystemMedia) {
                item {
                    OutlinedButton(
                        onClick = { subScreen = ComposeSubScreen.BUILTIN_MEDIA },
                        enabled = !isSending,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        label = { Text(s.useBuiltInMediaPicker, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            if (hasSystemFile) {
                item {
                    OutlinedButton(
                        onClick = { subScreen = ComposeSubScreen.BUILTIN_FILE },
                        enabled = !isSending,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        label = { Text(s.useBuiltInFilePicker, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        onSaveDraft(to.trim(), cc.trim(), subject.trim(), body, args.inReplyTo, currentDraftId) { id ->
                            currentDraftId = id
                            statusText = s.draftSaved
                            isError = false
                        }
                    },
                    enabled = !isSending,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    icon = { Icon(painterResource(R.drawable.ic_draft), null, modifier = Modifier.size(18.dp)) },
                    label = { Text(s.saveDraft) }
                )
            }
        }
    }
}
