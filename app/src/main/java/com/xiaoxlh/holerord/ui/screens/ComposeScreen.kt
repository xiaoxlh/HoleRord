package com.xiaoxlh.holerord.ui.screens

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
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
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.StatusBanner
import com.xiaoxlh.holerord.ui.components.WearFieldRow
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.navigation.Route
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

private enum class ComposeField { TO, CC, SUBJECT, BODY }

@Composable
fun ComposeScreen(
    metrics: WatchMetrics,
    args: Route.Compose,
    onSend: (to: String, cc: String, subject: String, body: String, inReplyTo: String, draftId: Long, onDone: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onSaveDraft: (to: String, cc: String, subject: String, body: String, inReplyTo: String, draftId: Long, onSaved: (Long) -> Unit) -> Unit,
    onSentFinished: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    var to by remember { mutableStateOf(args.initialTo) }
    var cc by remember { mutableStateOf(args.initialCc) }
    var subject by remember { mutableStateOf(args.initialSubject) }
    var body by remember { mutableStateOf(args.initialBody) }
    var currentDraftId by remember { mutableLongStateOf(args.draftId) }
    var editingField by remember { mutableStateOf<ComposeField?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    editingField?.let { field ->
        TextInputScreen(
            metrics = metrics,
            title = when (field) {
                ComposeField.TO -> s.to
                ComposeField.CC -> s.cc
                ComposeField.SUBJECT -> s.subjectHint
                ComposeField.BODY -> s.compose
            },
            initialValue = when (field) {
                ComposeField.TO -> to
                ComposeField.CC -> cc
                ComposeField.SUBJECT -> subject
                ComposeField.BODY -> body
            },
            placeholder = when (field) {
                ComposeField.TO -> s.toHint
                ComposeField.CC -> s.ccHint
                ComposeField.SUBJECT -> s.subjectHint
                ComposeField.BODY -> s.bodyHint
            },
            singleLine = field != ComposeField.BODY,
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
                    ComposeField.BODY -> body = newVal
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
        onSend(
            trimmedTo,
            cc.trim(),
            subject.trim(),
            body,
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
                    Text(if (args.isReply) s.reply else s.newMessage)
                }
            }

            statusText?.let { msg ->
                item {
                    StatusBanner(text = msg, isError = isError, onDismiss = { statusText = null })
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
            item { WearFieldRow(spec, s.compose, body, s.bodyHint) { editingField = ComposeField.BODY } }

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
