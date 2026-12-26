package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

private data class OpenSourceDependency(
    val name: String,
    val version: String,
    val license: String,
    val notice: String
)

private val bundledNotices = listOf(
    OpenSourceDependency(
        name = "AndroidX Wear Compose Material 3 & Foundation",
        version = "1.7.2",
        license = "Apache License 2.0",
        notice = "Copyright (C) The Android Open Source Project. Licensed under the Apache License, Version 2.0."
    ),
    OpenSourceDependency(
        name = "Jetpack Compose UI",
        version = "1.11.2",
        license = "Apache License 2.0",
        notice = "Copyright (C) The Android Open Source Project. Licensed under the Apache License, Version 2.0."
    ),
    OpenSourceDependency(
        name = "AndroidX Core KTX / Activity Compose / Lifecycle",
        version = "1.16.0 / 1.10.0 / 2.9.4",
        license = "Apache License 2.0",
        notice = "Copyright (C) The Android Open Source Project. Licensed under the Apache License, Version 2.0."
    ),
    OpenSourceDependency(
        name = "Kotlin & Kotlinx Coroutines",
        version = "2.3.21 / 1.10.2",
        license = "Apache License 2.0",
        notice = "Copyright (C) JetBrains s.r.o. and Kotlin contributors. Licensed under the Apache License, Version 2.0."
    ),
    OpenSourceDependency(
        name = "JavaMail for Android (android-mail & activation)",
        version = "1.6.8",
        license = "EPL-2.0 OR GPL-2.0-only WITH Classpath-exception-2.0",
        notice = "Copyright (C) Oracle and/or its affiliates. Eclipse Angus / Jakarta Mail project (com.sun.mail)."
    ),
    OpenSourceDependency(
        name = "CNWearOverlay",
        version = "1.3.1",
        license = "Apache License 2.0",
        notice = "Compatibility bridge for non-Wear OS smartwatches by Star-ZER0 (github.com/Star-ZER0/cnwearoverlay). Licensed under the Apache License, Version 2.0."
    ),
    OpenSourceDependency(
        name = "ZXing Core",
        version = "3.5.3",
        license = "Apache License 2.0",
        notice = "Copyright (C) ZXing authors. QR Code encoder licensed under the Apache License, Version 2.0."
    ),
    OpenSourceDependency(
        name = "Material Symbols Rounded",
        version = "Icon set",
        license = "Apache License 2.0",
        notice = "Copyright (C) Google LLC. Licensed under the Apache License, Version 2.0."
    )
)

@Composable
fun OpenSourceLicensesScreen(metrics: WatchMetrics) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    var selected by remember { mutableStateOf<OpenSourceDependency?>(null) }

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
                ) { Text(s.openSourceLicenses) }
            }

            item {
                Text(
                    text = s.openSourceNoticeIntro,
                    style = MaterialTheme.typography.labelSmall,
                    color = HoleRordColors.OnSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                )
            }

            items(bundledNotices, key = { it.name }) { dep ->
                OutlinedCard(
                    onClick = { selected = dep },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = dep.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = HoleRordColors.OnSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "v${dep.version} · ${dep.license}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    AlertDialog(
        visible = selected != null,
        onDismissRequest = { selected = null },
        title = {
            Text(
                text = selected?.name.orEmpty(),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Text(
                text = selected?.let { "v${it.version}\n${it.license}\n\n${it.notice}" }.orEmpty()
            )
        },
        confirmButton = {
            CompactButton(onClick = { selected = null }) { Text(s.ok) }
        }
    )
}
