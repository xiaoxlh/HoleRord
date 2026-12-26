package com.xiaoxlh.holerord.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Bitmap
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CircularProgressIndicator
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
import androidx.wear.compose.material3.TextToggleButton
import androidx.wear.compose.material3.TextToggleButtonDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.AttachmentPickerHelper
import com.xiaoxlh.holerord.data.LocalMediaItem
import com.xiaoxlh.holerord.data.model.OutgoingAttachment
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec
import kotlinx.coroutines.launch
import java.io.File

private enum class MediaFilter { ALL, PHOTOS, VIDEOS }

@Composable
fun BuiltInMediaPickerScreen(
    metrics: WatchMetrics,
    onPicked: (OutgoingAttachment) -> Unit,
    onBack: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    var refreshTick by remember { mutableIntStateOf(0) }
    var hasPermission by remember { mutableStateOf(AttachmentPickerHelper.hasMediaPermission(context)) }
    var filter by remember { mutableStateOf(MediaFilter.ALL) }
    var mediaItems by remember { mutableStateOf<List<LocalMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var isStaging by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = AttachmentPickerHelper.hasMediaPermission(context)
        refreshTick++
    }

    LaunchedEffect(hasPermission, refreshTick) {
        hasPermission = AttachmentPickerHelper.hasMediaPermission(context)
        if (hasPermission) {
            isLoading = true
            mediaItems = AttachmentPickerHelper.queryLocalMedia(context)
            isLoading = false
        } else {
            mediaItems = emptyList()
        }
    }

    val filtered = remember(mediaItems, filter) {
        when (filter) {
            MediaFilter.ALL -> mediaItems
            MediaFilter.PHOTOS -> mediaItems.filter { !it.isVideo }
            MediaFilter.VIDEOS -> mediaItems.filter { it.isVideo }
        }
    }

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
                ) { Text(s.mediaPickerTitle, fontWeight = FontWeight.Bold) }
            }

            if (!hasPermission) {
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
                            Text(
                                text = s.mediaPermTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = s.mediaPermBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = HoleRordColors.OnSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    FilledTonalButton(
                        onClick = { permLauncher.launch(AttachmentPickerHelper.requiredMediaPermissions()) },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        label = { Text(s.grantPermission, fontWeight = FontWeight.Bold, maxLines = 1) }
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { AttachmentPickerHelper.openAppDetailsSettings(context) },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        label = { Text(s.openSystemSettings, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }

                item {
                    CommandGrantCard(
                        spec = spec,
                        title = s.adbCommandTitle,
                        body = s.adbCommandMediaHint,
                        command = AttachmentPickerHelper.mediaAdbCommand(),
                        copyLabel = s.copyCommand,
                        copiedMessage = s.commandCopied
                    )
                }

                item {
                    CommandGrantCard(
                        spec = spec,
                        title = s.shellCommandTitle,
                        body = s.shellCommandHint,
                        command = AttachmentPickerHelper.mediaShellCommand(),
                        copyLabel = s.copyCommand,
                        copiedMessage = s.commandCopied
                    )
                }

                item {
                    OutlinedButton(
                        onClick = {
                            hasPermission = AttachmentPickerHelper.hasMediaPermission(context)
                            refreshTick++
                        },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        icon = { Icon(painterResource(R.drawable.ic_refresh), null, modifier = Modifier.size(16.dp)) },
                        label = { Text(s.refreshAfterGrant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            } else {
                item {
                    val iAll = remember { MutableInteractionSource() }
                    val iImg = remember { MutableInteractionSource() }
                    val iVid = remember { MutableInteractionSource() }
                    ButtonGroup(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) {
                        TextToggleButton(
                            checked = filter == MediaFilter.ALL,
                            onCheckedChange = { if (it) filter = MediaFilter.ALL },
                            interactionSource = iAll,
                            modifier = Modifier.weight(1f).animateWidth(iAll),
                            shapes = TextToggleButtonDefaults.animatedShapes(),
                            colors = TextToggleButtonDefaults.colors(
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text(s.mediaFilterAll, maxLines = 1) }

                        TextToggleButton(
                            checked = filter == MediaFilter.PHOTOS,
                            onCheckedChange = { if (it) filter = MediaFilter.PHOTOS },
                            interactionSource = iImg,
                            modifier = Modifier.weight(1f).animateWidth(iImg),
                            shapes = TextToggleButtonDefaults.animatedShapes(),
                            colors = TextToggleButtonDefaults.colors(
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text(s.mediaFilterPhotos, maxLines = 1) }

                        TextToggleButton(
                            checked = filter == MediaFilter.VIDEOS,
                            onCheckedChange = { if (it) filter = MediaFilter.VIDEOS },
                            interactionSource = iVid,
                            modifier = Modifier.weight(1f).animateWidth(iVid),
                            shapes = TextToggleButtonDefaults.animatedShapes(),
                            colors = TextToggleButtonDefaults.colors(
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text(s.mediaFilterVideos, maxLines = 1) }
                    }
                }

                if (isLoading || isStaging) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(s.loadingPicker, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = s.noMediaFound,
                            style = MaterialTheme.typography.bodySmall,
                            color = HoleRordColors.OnSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(filtered, key = { "${it.isVideo}_${it.id}" }) { item ->
                        MediaPickerRow(
                            spec = spec,
                            item = item,
                            typeTag = if (item.isVideo) s.mediaTagVideo else s.mediaTagPhoto,
                            onClick = {
                                if (isStaging) return@MediaPickerRow
                                isStaging = true
                                scope.launch {
                                    val staged = AttachmentPickerHelper.stageFromUri(context, item.contentUri)
                                    isStaging = false
                                    if (staged != null) {
                                        onPicked(staged)
                                    } else {
                                        Toast.makeText(context, s.errorGeneric, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onBack,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    label = { Text(s.back) }
                )
            }
        }
    }
}

@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.MediaPickerRow(
    spec: androidx.wear.compose.material3.lazy.TransformationSpec,
    item: LocalMediaItem,
    typeTag: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, item.contentUri) {
        value = AttachmentPickerHelper.loadMediaThumbnail(context, item)
    }
    val subText = buildString {
        append(typeTag)
        if (item.formattedDuration.isNotEmpty()) {
            append(" · ")
            append(item.formattedDuration)
        }
        append(" · ")
        append(item.formattedSize)
    }

    FilledTonalButton(
        onClick = onClick,
        transformation = SurfaceTransformation(spec),
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec),
        icon = {
            if (thumb != null) {
                Image(
                    bitmap = thumb!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HoleRordColors.SurfaceHigh)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_attach),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        label = {
            Text(
                text = item.displayName,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        secondaryLabel = {
            Text(
                text = subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = HoleRordColors.OnSurfaceVariant
            )
        }
    )
}

@Composable
fun BuiltInFilePickerScreen(
    metrics: WatchMetrics,
    onPicked: (OutgoingAttachment) -> Unit,
    onBack: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)

    val externalRoot = remember { Environment.getExternalStorageDirectory() }
    val appDownloadsDir = remember {
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "HoleRord").apply { mkdirs() }
    }

    var refreshTick by remember { mutableIntStateOf(0) }
    var hasFullAccess by remember { mutableStateOf(AttachmentPickerHelper.hasFullFileAccess(context)) }
    var currentDir by remember {
        mutableStateOf(
            if (AttachmentPickerHelper.hasFullFileAccess(context)) {
                File(externalRoot, "Download").takeIf { it.exists() && it.isDirectory } ?: externalRoot
            } else {
                appDownloadsDir
            }
        )
    }
    var entries by remember { mutableStateOf<List<File>>(emptyList()) }
    var accessibleDownloads by remember { mutableStateOf<List<LocalMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasFullAccess = AttachmentPickerHelper.hasFullFileAccess(context)
        if (hasFullAccess) {
            currentDir = File(externalRoot, "Download").takeIf { it.exists() } ?: externalRoot
        }
        refreshTick++
    }

    BackHandler {
        if (hasFullAccess && currentDir.absolutePath != externalRoot.absolutePath) {
            currentDir.parentFile?.let { parent ->
                if (parent.absolutePath.startsWith(externalRoot.absolutePath)) {
                    currentDir = parent
                    return@BackHandler
                }
            }
        }
        onBack()
    }

    LaunchedEffect(currentDir, hasFullAccess, refreshTick) {
        isLoading = true
        hasFullAccess = AttachmentPickerHelper.hasFullFileAccess(context)
        entries = AttachmentPickerHelper.listDirectory(currentDir)
        if (!hasFullAccess) {
            accessibleDownloads = AttachmentPickerHelper.queryAccessibleDownloads(context)
        } else {
            accessibleDownloads = emptyList()
        }
        isLoading = false
    }

    fun jumpToSubdir(sub: String) {
        val target = if (sub.isEmpty()) externalRoot else File(externalRoot, sub)
        if (target.exists() && target.isDirectory) {
            currentDir = target
        } else {
            currentDir = externalRoot
        }
    }

    val displayPath = remember(currentDir, externalRoot, appDownloadsDir) {
        when {
            currentDir.absolutePath == appDownloadsDir.absolutePath -> "App/HoleRord"
            currentDir.absolutePath == externalRoot.absolutePath -> "/sdcard"
            currentDir.absolutePath.startsWith(externalRoot.absolutePath) ->
                "/sdcard" + currentDir.absolutePath.removePrefix(externalRoot.absolutePath)
            else -> currentDir.absolutePath
        }
    }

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
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.filePickerTitle, fontWeight = FontWeight.Bold)
                        Text(
                            text = displayPath,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!hasFullAccess) {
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
                                text = s.filePickerScopedTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = s.filePickerScopedBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = HoleRordColors.OnSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    FilledTonalButton(
                        onClick = {
                            if (AttachmentPickerHelper.isScopedStorageAndroid()) {
                                val opened = AttachmentPickerHelper.openAllFilesAccessSettings(context)
                                if (!opened) {
                                    Toast.makeText(context, s.settingsPageUnavailable, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                legacyPermLauncher.launch(AttachmentPickerHelper.requiredMediaPermissions())
                            }
                        },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        label = {
                            Text(
                                text = if (AttachmentPickerHelper.isScopedStorageAndroid()) {
                                    s.openSystemSettings
                                } else {
                                    s.grantPermission
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                item {
                    CommandGrantCard(
                        spec = spec,
                        title = s.adbCommandTitle,
                        body = s.adbCommandFileHint,
                        command = AttachmentPickerHelper.allFilesAdbCommand(),
                        copyLabel = s.copyCommand,
                        copiedMessage = s.commandCopied
                    )
                }

                item {
                    CommandGrantCard(
                        spec = spec,
                        title = s.shellCommandTitle,
                        body = s.shellCommandHint,
                        command = AttachmentPickerHelper.allFilesShellCommand(),
                        copyLabel = s.copyCommand,
                        copiedMessage = s.commandCopied
                    )
                }

                item {
                    OutlinedButton(
                        onClick = {
                            hasFullAccess = AttachmentPickerHelper.hasFullFileAccess(context)
                            if (hasFullAccess) {
                                currentDir = File(externalRoot, "Download").takeIf { it.exists() } ?: externalRoot
                            }
                            refreshTick++
                        },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        icon = { Icon(painterResource(R.drawable.ic_refresh), null, modifier = Modifier.size(16.dp)) },
                        label = { Text(s.refreshAfterGrant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }

                if (accessibleDownloads.isNotEmpty()) {
                    item {
                        ListSubHeader(
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec)
                        ) { Text(s.accessibleFilesTitle) }
                    }
                    items(accessibleDownloads, key = { "dl_${it.id}" }) { item ->
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    val staged = AttachmentPickerHelper.stageFromUri(context, item.contentUri)
                                    if (staged != null) {
                                        onPicked(staged)
                                    } else {
                                        Toast.makeText(context, s.errorGeneric, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            icon = { Icon(painterResource(R.drawable.ic_attach), null, modifier = Modifier.size(16.dp)) },
                            label = {
                                Text(
                                    text = item.displayName,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            secondaryLabel = { Text(item.formattedSize) }
                        )
                    }
                }
            } else {
                // Quick folder shortcuts (2 compact rows, no horizontal drag conflict)
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompactButton(
                                onClick = { jumpToSubdir("Download") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("Download", maxLines = 1) }
                            CompactButton(
                                onClick = { jumpToSubdir("Documents") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("Docs", maxLines = 1) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CompactButton(
                                onClick = { jumpToSubdir("DCIM") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("DCIM", maxLines = 1) }
                            CompactButton(
                                onClick = { jumpToSubdir("") },
                                colors = ButtonDefaults.filledTonalButtonColors()
                            ) { Text("/sdcard", maxLines = 1) }
                        }
                    }
                }

                if (currentDir.absolutePath != externalRoot.absolutePath) {
                    item(key = "parent_dir") {
                        OutlinedButton(
                            onClick = {
                                currentDir.parentFile?.let { parent ->
                                    if (parent.absolutePath.startsWith(externalRoot.absolutePath)) {
                                        currentDir = parent
                                    }
                                }
                            },
                            transformation = SurfaceTransformation(spec),
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, spec),
                            icon = { Icon(painterResource(R.drawable.ic_back), null, modifier = Modifier.size(16.dp)) },
                            label = { Text(s.parentFolder, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
            } else if (entries.isEmpty() && accessibleDownloads.isEmpty()) {
                item {
                    Text(
                        text = s.emptyFolder,
                        style = MaterialTheme.typography.bodySmall,
                        color = HoleRordColors.OnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )
                }
            } else {
                items(entries, key = { it.absolutePath }) { file ->
                    FilledTonalButton(
                        onClick = {
                            if (file.isDirectory) {
                                currentDir = file
                            } else {
                                val att = AttachmentPickerHelper.fromLocalFile(file)
                                if (att != null) {
                                    onPicked(att)
                                } else {
                                    Toast.makeText(context, s.errorGeneric, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        icon = {
                            Icon(
                                painter = painterResource(if (file.isDirectory) R.drawable.ic_folder else R.drawable.ic_attach),
                                contentDescription = null,
                                tint = if (file.isDirectory) MaterialTheme.colorScheme.primary else HoleRordColors.OnSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = file.name,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        secondaryLabel = if (!file.isDirectory) {
                            { Text(AttachmentPickerHelper.formatFileSize(file.length())) }
                        } else null
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onBack,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    label = { Text(s.back) }
                )
            }
        }
    }
}

@Composable
private fun androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope.CommandGrantCard(
    spec: androidx.wear.compose.material3.lazy.TransformationSpec,
    title: String,
    body: String,
    command: String,
    copyLabel: String,
    copiedMessage: String
) {
    val context = LocalContext.current
    fun copyToClipboard() {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(title, command))
        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
    }

    OutlinedCard(
        onClick = ::copyToClipboard,
        transformation = SurfaceTransformation(spec),
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HoleRordColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                CompactButton(
                    onClick = ::copyToClipboard,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_copy),
                            contentDescription = copyLabel,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                ) {
                    Text(text = copyLabel, maxLines = 1)
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = HoleRordColors.OnSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(HoleRordColors.SurfaceLow)
                    .border(1.dp, HoleRordColors.OutlineVariant, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = command,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
