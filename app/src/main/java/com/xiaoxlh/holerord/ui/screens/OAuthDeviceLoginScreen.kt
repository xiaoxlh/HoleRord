package com.xiaoxlh.holerord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.OutlinedCard
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.data.remote.DeviceCodeSession
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.QrCodeCard
import com.xiaoxlh.holerord.ui.components.StatusBanner
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

/**
 * Watch-native RFC 8628 Device Code OAuth 2.0 screen:
 * displays a short verification URL + large #FF5757 user code to authorize on phone/PC.
 */
@Composable
fun OAuthDeviceLoginScreen(
    metrics: WatchMetrics,
    session: DeviceCodeSession,
    remainingSec: Int,
    errorMessage: String?,
    onCancel: () -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    val shortUrl = session.verificationUri.removePrefix("https://").removePrefix("http://")

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState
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
                ) { Text(s.authOAuth2) }
            }

            errorMessage?.let { err ->
                item { StatusBanner(spec = spec, text = err, isError = true, onDismiss = onCancel) }
            }

            if (errorMessage == null) {
                item {
                    OutlinedCard(
                        onClick = {},
                        enabled = false,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.oauthScanQr,
                                style = MaterialTheme.typography.labelSmall,
                                color = HoleRordColors.OnSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            QrCodeCard(
                                content = session.verificationUri,
                                modifier = Modifier
                                    .padding(vertical = 6.dp)
                                    .size(112.dp)
                            )
                            Text(
                                text = shortUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = HoleRordColors.OnSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    OutlinedCard(
                        onClick = {},
                        enabled = false,
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.oauthEnterCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = HoleRordColors.OnSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = session.userCode,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 2.sp,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = s.oauthWaitingApproval(remainingSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = HoleRordColors.OnSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onCancel,
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    label = { Text(if (errorMessage != null) s.back else s.cancel) }
                )
            }
        }
    }
}
