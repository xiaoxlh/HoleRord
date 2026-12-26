package com.xiaoxlh.holerord.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextToggleButton
import androidx.wear.compose.material3.TextToggleButtonDefaults
import androidx.wear.compose.material3.lazy.transformedHeight
import com.xiaoxlh.holerord.R
import com.xiaoxlh.holerord.data.model.AuthType
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailProviderPreset
import com.xiaoxlh.holerord.data.model.MailProviders
import com.xiaoxlh.holerord.data.model.MailSecurity
import com.xiaoxlh.holerord.data.model.ProviderAuthHint
import com.xiaoxlh.holerord.data.remote.DeviceCodeSession
import com.xiaoxlh.holerord.data.remote.OAuthFlowType
import com.xiaoxlh.holerord.data.remote.OAuthProviderConfig
import com.xiaoxlh.holerord.data.remote.OAuthProviders
import com.xiaoxlh.holerord.ui.components.AdaptiveEdgeAction
import com.xiaoxlh.holerord.ui.components.AdaptiveScreenScaffold
import com.xiaoxlh.holerord.ui.components.StatusBanner
import com.xiaoxlh.holerord.ui.components.WearFieldRow
import com.xiaoxlh.holerord.ui.i18n.appStrings
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberAdaptiveTransformationSpec

private enum class AccountField {
    EMAIL, PASSWORD, OAUTH_CLIENT_ID, DISPLAY_NAME, USERNAME, IMAP_HOST, IMAP_PORT, SMTP_HOST, SMTP_PORT
}

@Composable
fun AddAccountScreen(
    metrics: WatchMetrics,
    initialProviderId: String?,
    oauthDeviceSession: DeviceCodeSession?,
    oauthRemainingSec: Int,
    oauthError: String?,
    onPickProvider: (String) -> Unit,
    onTestAndSave: (MailAccount, String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onStartDeviceCodeOAuth: (MailAccount, OAuthProviderConfig, String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onStartPkceOAuth: (MailAccount, OAuthProviderConfig, String, onOpenUrl: (String) -> Unit, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onCancelOAuth: () -> Unit,
    onSaved: () -> Unit
) {
    if (initialProviderId == null) {
        ProviderChooserStep(
            metrics = metrics,
            onPick = { onPickProvider(it.id) }
        )
        return
    }

    DisposableEffect(Unit) {
        onDispose { onCancelOAuth() }
    }

    if (oauthDeviceSession != null) {
        OAuthDeviceLoginScreen(
            metrics = metrics,
            session = oauthDeviceSession,
            remainingSec = oauthRemainingSec,
            errorMessage = oauthError,
            onCancel = onCancelOAuth
        )
        return
    }

    val preset = remember(initialProviderId) { MailProviders.byId(initialProviderId) }
    AccountCredentialsStep(
        metrics = metrics,
        preset = preset,
        onTestAndSave = onTestAndSave,
        onStartDeviceCodeOAuth = onStartDeviceCodeOAuth,
        onStartPkceOAuth = onStartPkceOAuth,
        onSaved = onSaved
    )
}

@Composable
private fun ProviderChooserStep(
    metrics: WatchMetrics,
    onPick: (MailProviderPreset) -> Unit
) {
    val s = appStrings()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    val builtIn = remember { MailProviders.all.filterNot { it.isCustom } }
    val customPreset = remember { MailProviders.byId(MailProviders.CUSTOM_ID) }

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = s.customImap,
                iconRes = R.drawable.ic_settings,
                onClick = { onPick(customPreset) }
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
                ) { Text(s.chooseProvider) }
            }

            items(builtIn, key = { it.id }) { preset ->
                FilledTonalButton(
                    onClick = { onPick(preset) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    label = { Text(preset.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    secondaryLabel = { Text(preset.imapHost, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            item {
                OutlinedButton(
                    onClick = { onPick(customPreset) },
                    transformation = SurfaceTransformation(spec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    label = { Text(s.customImap, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }
    }
}

@Composable
private fun AccountCredentialsStep(
    metrics: WatchMetrics,
    preset: MailProviderPreset,
    onTestAndSave: (MailAccount, String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onStartDeviceCodeOAuth: (MailAccount, OAuthProviderConfig, String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onStartPkceOAuth: (MailAccount, OAuthProviderConfig, String, onOpenUrl: (String) -> Unit, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onSaved: () -> Unit
) {
    val s = appStrings()
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberAdaptiveTransformationSpec(metrics)
    val oauthConfig = remember(preset.id) { OAuthProviders.forProvider(preset.id) }
    val showOAuthToggle = remember(preset.id, oauthConfig) {
        oauthConfig != null && (
            oauthConfig.flowType == OAuthFlowType.DEVICE_CODE ||
                oauthConfig.defaultClientId.isNotBlank()
            )
    }

    var useOAuth by remember(preset.id, showOAuthToggle) {
        mutableStateOf(showOAuthToggle && preset.id == "outlook")
    }
    var oauthClientId by remember(preset.id) { mutableStateOf(oauthConfig?.defaultClientId.orEmpty()) }
    var email by remember(preset.id) { mutableStateOf("") }
    var password by remember(preset.id) { mutableStateOf("") }
    var displayName by remember(preset.id) { mutableStateOf("") }
    var username by remember(preset.id) { mutableStateOf("") }
    var imapHost by remember(preset.id) { mutableStateOf(preset.imapHost) }
    var imapPort by remember(preset.id) { mutableStateOf(preset.imapPort.toString()) }
    var imapSec by remember(preset.id) { mutableStateOf(preset.imapSecurity) }
    var smtpHost by remember(preset.id) { mutableStateOf(preset.smtpHost) }
    var smtpPort by remember(preset.id) { mutableStateOf(preset.smtpPort.toString()) }
    var smtpSec by remember(preset.id) { mutableStateOf(preset.smtpSecurity) }

    var editingField by remember { mutableStateOf<AccountField?>(null) }
    var showServerFields by remember(preset.id) { mutableStateOf(preset.isCustom) }
    var isTesting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    editingField?.let { field ->
        TextInputScreen(
            metrics = metrics,
            title = when (field) {
                AccountField.EMAIL -> s.emailAddress
                AccountField.PASSWORD -> s.passwordOrAuthCode
                AccountField.OAUTH_CLIENT_ID -> s.oauthClientId
                AccountField.DISPLAY_NAME -> s.displayNameOptional
                AccountField.USERNAME -> s.usernameOptional
                AccountField.IMAP_HOST -> s.imapServer
                AccountField.IMAP_PORT -> s.imapPort
                AccountField.SMTP_HOST -> s.smtpServer
                AccountField.SMTP_PORT -> s.smtpPort
            },
            initialValue = when (field) {
                AccountField.EMAIL -> email
                AccountField.PASSWORD -> password
                AccountField.OAUTH_CLIENT_ID -> oauthClientId
                AccountField.DISPLAY_NAME -> displayName
                AccountField.USERNAME -> username
                AccountField.IMAP_HOST -> imapHost
                AccountField.IMAP_PORT -> imapPort
                AccountField.SMTP_HOST -> smtpHost
                AccountField.SMTP_PORT -> smtpPort
            },
            placeholder = when (field) {
                AccountField.EMAIL -> "name@domain.com"
                AccountField.OAUTH_CLIENT_ID -> "xxxx-xxxx-xxxx"
                AccountField.DISPLAY_NAME -> email.trim().substringBefore('@').ifBlank { s.displayNamePlaceholder }
                AccountField.IMAP_HOST -> "imap.example.com"
                AccountField.IMAP_PORT -> "993"
                AccountField.SMTP_HOST -> "smtp.example.com"
                AccountField.SMTP_PORT -> "465"
                else -> ""
            },
            isPassword = field == AccountField.PASSWORD,
            keyboardType = when (field) {
                AccountField.EMAIL -> KeyboardType.Email
                AccountField.PASSWORD -> KeyboardType.Password
                AccountField.IMAP_PORT, AccountField.SMTP_PORT -> KeyboardType.Number
                AccountField.IMAP_HOST, AccountField.SMTP_HOST -> KeyboardType.Uri
                else -> KeyboardType.Text
            },
            onConfirm = { newVal ->
                when (field) {
                    AccountField.EMAIL -> {
                        email = newVal.trim()
                        if (preset.isCustom && imapHost.isBlank() && smtpHost.isBlank()) {
                            MailProviders.suggestForEmail(email)?.let { auto ->
                                imapHost = auto.imapHost
                                imapPort = auto.imapPort.toString()
                                imapSec = auto.imapSecurity
                                smtpHost = auto.smtpHost
                                smtpPort = auto.smtpPort.toString()
                                smtpSec = auto.smtpSecurity
                            }
                        }
                    }
                    AccountField.PASSWORD -> password = newVal
                    AccountField.OAUTH_CLIENT_ID -> oauthClientId = newVal.trim()
                    AccountField.DISPLAY_NAME -> displayName = newVal.trim()
                    AccountField.USERNAME -> username = newVal.trim()
                    AccountField.IMAP_HOST -> imapHost = newVal.trim()
                    AccountField.IMAP_PORT -> imapPort = newVal.filter(Char::isDigit)
                    AccountField.SMTP_HOST -> smtpHost = newVal.trim()
                    AccountField.SMTP_PORT -> smtpPort = newVal.filter(Char::isDigit)
                }
                editingField = null
            }
        )
        return
    }

    val hintText = when (preset.authHint) {
        ProviderAuthHint.APP_PASSWORD -> s.providerHintAppPassword
        ProviderAuthHint.AUTH_CODE -> s.providerHintAuthCode
        ProviderAuthHint.OUTLOOK_NOTE -> s.providerHintOutlook
        ProviderAuthHint.CUSTOM -> s.providerHintCustom
    }

    fun submit() {
        val cleanEmail = email.trim()
        val cleanImap = imapHost.trim()
        val cleanSmtp = smtpHost.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains('@')) {
            errorMsg = s.emailAddress
            return
        }
        if (cleanImap.isEmpty() || cleanSmtp.isEmpty()) {
            errorMsg = "${s.imapServer} / ${s.smtpServer}"
            showServerFields = true
            return
        }
        val baseAccount = MailAccount(
            displayName = displayName.trim().ifBlank { cleanEmail.substringBefore('@') },
            email = cleanEmail,
            username = username.trim().ifBlank { cleanEmail },
            providerId = preset.id,
            imapHost = cleanImap,
            imapPort = imapPort.toIntOrNull() ?: 993,
            imapSecurity = imapSec,
            smtpHost = cleanSmtp,
            smtpPort = smtpPort.toIntOrNull() ?: 465,
            smtpSecurity = smtpSec,
            authType = if (useOAuth && oauthConfig != null) AuthType.XOAUTH2 else AuthType.PASSWORD
        )

        if (useOAuth && oauthConfig != null) {
            if (oauthClientId.isBlank()) {
                errorMsg = s.oauthClientIdRequired
                return
            }
            isTesting = true
            errorMsg = null
            when (oauthConfig.flowType) {
                OAuthFlowType.DEVICE_CODE -> {
                    onStartDeviceCodeOAuth(
                        baseAccount,
                        oauthConfig,
                        oauthClientId,
                        {
                            isTesting = false
                            onSaved()
                        },
                        { err ->
                            isTesting = false
                            errorMsg = err
                        }
                    )
                }
                OAuthFlowType.PKCE_BROWSER -> {
                    onStartPkceOAuth(
                        baseAccount,
                        oauthConfig,
                        oauthClientId,
                        { url ->
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                                errorMsg = s.oauthBrowserHint
                            }.onFailure {
                                isTesting = false
                                errorMsg = "No browser found on device. Use App Password instead."
                            }
                        },
                        {
                            isTesting = false
                            onSaved()
                        },
                        { err ->
                            isTesting = false
                            errorMsg = err
                        }
                    )
                }
            }
            return
        }

        if (password.isEmpty()) {
            errorMsg = s.passwordOrAuthCode
            return
        }
        isTesting = true
        errorMsg = null
        onTestAndSave(
            baseAccount,
            password,
            {
                isTesting = false
                onSaved()
            },
            { err ->
                isTesting = false
                errorMsg = err
            }
        )
    }

    AdaptiveScreenScaffold(
        metrics = metrics,
        scrollState = listState,
        edgeButton = {
            AdaptiveEdgeAction(
                metrics = metrics,
                label = when {
                    isTesting -> s.testingConnection
                    useOAuth && oauthConfig != null -> s.oauthStartLogin
                    else -> s.testAndSave
                },
                iconRes = if (useOAuth && oauthConfig != null && !isTesting) null else R.drawable.ic_check,
                enabled = !isTesting,
                onClick = ::submit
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (preset.isCustom) s.customImap else preset.displayName)
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.labelSmall,
                            color = HoleRordColors.OnSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            if (showOAuthToggle && oauthConfig != null) {
                item {
                    val i1 = remember { MutableInteractionSource() }
                    val i2 = remember { MutableInteractionSource() }
                    ButtonGroup(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                    ) {
                        TextToggleButton(
                            checked = useOAuth,
                            onCheckedChange = { if (it) useOAuth = true },
                            interactionSource = i1,
                            modifier = Modifier.weight(1f).animateWidth(i1),
                            shapes = TextToggleButtonDefaults.animatedShapes(),
                            colors = TextToggleButtonDefaults.colors(
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text(s.authOAuth2, maxLines = 1) }

                        TextToggleButton(
                            checked = !useOAuth,
                            onCheckedChange = { if (it) useOAuth = false },
                            interactionSource = i2,
                            modifier = Modifier.weight(1f).animateWidth(i2),
                            shapes = TextToggleButtonDefaults.animatedShapes(),
                            colors = TextToggleButtonDefaults.colors(
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) { Text(s.authPassword, maxLines = 1) }
                    }
                }
            }

            errorMsg?.let { err ->
                item { StatusBanner(spec = spec, text = err, isError = true, onDismiss = { errorMsg = null }) }
            }

            if (isTesting) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(s.testingConnection, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            val hasBundledOAuthClientId = oauthConfig?.defaultClientId?.isNotBlank() == true
            val displayNamePlaceholder = email.trim().substringBefore('@').ifBlank { s.displayNamePlaceholder }

            item { WearFieldRow(spec, s.emailAddress, email, "name@domain.com") { editingField = AccountField.EMAIL } }
            if (useOAuth && oauthConfig != null) {
                if (!hasBundledOAuthClientId) {
                    item {
                        WearFieldRow(
                            spec = spec,
                            label = s.oauthClientId,
                            value = oauthClientId,
                            placeholder = "Client ID"
                        ) { editingField = AccountField.OAUTH_CLIENT_ID }
                    }
                }
            } else {
                item {
                    WearFieldRow(
                        spec = spec,
                        label = s.passwordOrAuthCode,
                        value = password,
                        placeholder = "••••••",
                        isPassword = true
                    ) { editingField = AccountField.PASSWORD }
                }
            }
            item { WearFieldRow(spec, s.displayNameOptional, displayName, displayNamePlaceholder) { editingField = AccountField.DISPLAY_NAME } }

            if (!preset.isCustom) {
                item {
                    OutlinedButton(
                        onClick = { showServerFields = !showServerFields },
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        label = { Text("IMAP / SMTP") },
                        secondaryLabel = { Text("$imapHost:$imapPort") }
                    )
                }
            }

            if (showServerFields) {
                if (useOAuth && oauthConfig != null && hasBundledOAuthClientId) {
                    item {
                        WearFieldRow(
                            spec = spec,
                            label = s.oauthClientId,
                            value = oauthClientId,
                            placeholder = "Client ID"
                        ) { editingField = AccountField.OAUTH_CLIENT_ID }
                    }
                }
                item { WearFieldRow(spec, s.usernameOptional, username, email.ifBlank { "name@domain.com" }) { editingField = AccountField.USERNAME } }
                item { WearFieldRow(spec, s.imapServer, imapHost, "imap.example.com") { editingField = AccountField.IMAP_HOST } }
                item { WearFieldRow(spec, s.imapPort, imapPort, "993") { editingField = AccountField.IMAP_PORT } }
                item {
                    ListSubHeader(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
                    ) { Text("IMAP ${s.securityMode}") }
                }
                item {
                    ButtonGroup(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
                    ) {
                        listOf(MailSecurity.SSL_TLS, MailSecurity.STARTTLS).forEach { sec ->
                            val i = remember { MutableInteractionSource() }
                            TextToggleButton(
                                checked = imapSec == sec,
                                onCheckedChange = {
                                    if (it) {
                                        imapSec = sec
                                        if (imapPort == "993" || imapPort == "143") {
                                            imapPort = if (sec == MailSecurity.SSL_TLS) "993" else "143"
                                        }
                                    }
                                },
                                interactionSource = i,
                                modifier = Modifier.weight(1f).animateWidth(i),
                                shapes = TextToggleButtonDefaults.animatedShapes(),
                                colors = TextToggleButtonDefaults.colors(
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) { Text(sec.label, maxLines = 1) }
                        }
                    }
                }
                item { WearFieldRow(spec, s.smtpServer, smtpHost, "smtp.example.com") { editingField = AccountField.SMTP_HOST } }
                item { WearFieldRow(spec, s.smtpPort, smtpPort, "465") { editingField = AccountField.SMTP_PORT } }
                item {
                    ListSubHeader(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
                    ) { Text("SMTP ${s.securityMode}") }
                }
                item {
                    ButtonGroup(
                        transformation = SurfaceTransformation(spec),
                        modifier = Modifier.fillMaxWidth().transformedHeight(this, spec)
                    ) {
                        listOf(MailSecurity.SSL_TLS, MailSecurity.STARTTLS).forEach { sec ->
                            val i = remember { MutableInteractionSource() }
                            TextToggleButton(
                                checked = smtpSec == sec,
                                onCheckedChange = {
                                    if (it) {
                                        smtpSec = sec
                                        if (smtpPort == "465" || smtpPort == "587") {
                                            smtpPort = if (sec == MailSecurity.SSL_TLS) "465" else "587"
                                        }
                                    }
                                },
                                interactionSource = i,
                                modifier = Modifier.weight(1f).animateWidth(i),
                                shapes = TextToggleButtonDefaults.animatedShapes(),
                                colors = TextToggleButtonDefaults.colors(
                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) { Text(sec.label, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}
