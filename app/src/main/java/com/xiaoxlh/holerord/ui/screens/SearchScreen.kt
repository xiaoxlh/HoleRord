package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.WearFieldRow
import com.xiaoxlh.holerord.ui.components.rememberFormattedShortTime
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

@Composable
fun SearchScreen(
    metrics: WatchMetrics,
    results: List<MailMessage>,
    isSearching: Boolean,
    onSearchLocal: (String) -> Unit,
    onSearchServer: (String) -> Unit,
    onOpenMessage: (MailMessage) -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    var query by remember { mutableStateOf("") }
    var editingQuery by remember { mutableStateOf(false) }

    if (editingQuery) {
        TextInputScreen(
            metrics = metrics,
            title = s.search,
            initialValue = query,
            placeholder = s.searchHint,
            onConfirm = { newQuery ->
                query = newQuery
                editingQuery = false
                onSearchLocal(newQuery)
            }
        )
        return
    }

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
                ) { Text(s.search) }
            }

            item {
                WearFieldRow(
                    spec = spec,
                    label = s.search,
                    value = query,
                    placeholder = s.searchHint
                ) { editingQuery = true }
            }

            item {
                val i1 = remember { MutableInteractionSource() }
                val i2 = remember { MutableInteractionSource() }
                ButtonGroup(
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    FilledTonalButton(
                        onClick = { onSearchLocal(query) },
                        interactionSource = i1,
                        modifier = Modifier.weight(1f).animateWidth(i1),
                        label = { Text(s.searchLocal, maxLines = 1) }
                    )
                    Button(
                        onClick = { onSearchServer(query) },
                        interactionSource = i2,
                        modifier = Modifier.weight(1f).animateWidth(i2),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        label = { Text(s.searchServer, maxLines = 1) }
                    )
                }
            }

            if (isSearching) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
            } else if (query.isNotBlank() && results.isEmpty()) {
                item {
                    Text(
                        text = s.noResults,
                        style = MaterialTheme.typography.bodySmall,
                        color = HoleRordColors.OnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                }
            } else {
                items(results, key = { "sr_${it.id}" }) { msg ->
                    val shortTime = rememberFormattedShortTime(msg.sentAt)
                    TitleCard(
                        onClick = { onOpenMessage(msg) },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        time = { Text(shortTime) },
                        title = { Text(msg.senderLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    ) {
                        Text(
                            text = msg.subject.ifBlank { s.noSubject },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
