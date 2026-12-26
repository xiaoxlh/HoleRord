package com.xiaoxlh.holerord.data.remote

import android.util.Base64
import com.xiaoxlh.holerord.BuildConfig
import com.xiaoxlh.holerord.data.crypto.CredentialVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

enum class OAuthFlowType {
    DEVICE_CODE, // RFC 8628 — ideal for browserless watches (Outlook / Microsoft 365)
    PKCE_BROWSER // RFC 7636 — system browser / Custom Tab redirect (Gmail)
}

data class OAuthProviderConfig(
    val providerId: String,
    val flowType: OAuthFlowType,
    val deviceCodeEndpoint: String = "",
    val authEndpoint: String = "",
    val tokenEndpoint: String,
    val scopes: String,
    val defaultClientId: String = ""
)

object OAuthProviders {
    val REDIRECT_URI: String = "${BuildConfig.APPLICATION_ID}:/oauth2redirect"

    val outlook = OAuthProviderConfig(
        providerId = "outlook",
        flowType = OAuthFlowType.DEVICE_CODE,
        deviceCodeEndpoint = "https://login.microsoftonline.com/common/oauth2/v2.0/devicecode",
        tokenEndpoint = "https://login.microsoftonline.com/common/oauth2/v2.0/token",
        scopes = "https://outlook.office.com/IMAP.AccessAsUser.All https://outlook.office.com/SMTP.Send offline_access openid email profile",
        defaultClientId = BuildConfig.OUTLOOK_OAUTH_CLIENT_ID
    )

    val gmail = OAuthProviderConfig(
        providerId = "gmail",
        flowType = OAuthFlowType.PKCE_BROWSER,
        authEndpoint = "https://accounts.google.com/o/oauth2/v2/auth",
        tokenEndpoint = "https://oauth2.googleapis.com/token",
        scopes = "https://mail.google.com/ email profile",
        defaultClientId = BuildConfig.GMAIL_OAUTH_CLIENT_ID
    )

    fun forProvider(providerId: String): OAuthProviderConfig? = when (providerId) {
        "outlook" -> outlook
        "gmail" -> gmail
        else -> null
    }
}

data class DeviceCodeSession(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresInSec: Int,
    val intervalSec: Int,
    val message: String,
    val tokenEndpoint: String,
    val clientId: String,
    val scopes: String
)

data class PkceSession(
    val state: String,
    val codeVerifier: String,
    val codeChallenge: String,
    val authorizeUrl: String,
    val tokenEndpoint: String,
    val clientId: String,
    val scopes: String
)

data class OAuthTokenBundle(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMs: Long,
    val tokenEndpoint: String,
    val clientId: String,
    val scopes: String
) {
    fun isExpiringSoon(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs >= (expiresAtMs - 60_000L)

    fun toJson(): String = JSONObject().apply {
        put("access_token", accessToken)
        put("refresh_token", refreshToken)
        put("expires_at_ms", expiresAtMs)
        put("token_endpoint", tokenEndpoint)
        put("client_id", clientId)
        put("scopes", scopes)
    }.toString()

    companion object {
        fun fromJson(raw: String): OAuthTokenBundle? = runCatching {
            val obj = JSONObject(raw)
            OAuthTokenBundle(
                accessToken = obj.getString("access_token"),
                refreshToken = obj.optString("refresh_token", ""),
                expiresAtMs = obj.optLong("expires_at_ms", 0L),
                tokenEndpoint = obj.getString("token_endpoint"),
                clientId = obj.getString("client_id"),
                scopes = obj.optString("scopes", "")
            )
        }.getOrNull()
    }
}

/**
 * Pure-Kotlin zero-dependency OAuth 2.0 engine for HoleRord:
 * - RFC 8628 Device Code Flow (Microsoft Outlook / Office 365 — no browser required on watch)
 * - RFC 7636 PKCE Authorization Code Flow (Gmail)
 * - Automatic refresh_token renewal backed by Android Keystore CredentialVault
 */
class OAuth2Manager(private val vault: CredentialVault) {

    fun saveTokens(accountId: Long, bundle: OAuthTokenBundle) {
        vault.saveSecret(accountId, bundle.toJson())
    }

    suspend fun getValidAccessToken(accountId: Long): String = withContext(Dispatchers.IO) {
        val raw = vault.getSecret(accountId) ?: error("Missing OAuth2 token for account $accountId")
        val bundle = OAuthTokenBundle.fromJson(raw) ?: error("Corrupted OAuth2 token bundle")
        if (!bundle.isExpiringSoon()) {
            return@withContext bundle.accessToken
        }
        if (bundle.refreshToken.isBlank()) {
            error("OAuth2 token expired and no refresh token is available; please re-sign in.")
        }
        val refreshed = refreshAccessToken(bundle)
        saveTokens(accountId, refreshed)
        refreshed.accessToken
    }

    suspend fun startDeviceCodeFlow(
        config: OAuthProviderConfig,
        clientId: String
    ): DeviceCodeSession = withContext(Dispatchers.IO) {
        require(config.deviceCodeEndpoint.isNotBlank()) { "Device code flow not supported for ${config.providerId}" }
        require(clientId.isNotBlank()) { "OAuth Client ID is required" }

        val response = postForm(
            url = config.deviceCodeEndpoint,
            params = mapOf(
                "client_id" to clientId.trim(),
                "scope" to config.scopes
            )
        )
        if (response.optString("error").isNotBlank()) {
            error(response.optString("error_description").ifBlank { response.optString("error") })
        }

        DeviceCodeSession(
            deviceCode = response.getString("device_code"),
            userCode = response.getString("user_code"),
            verificationUri = response.optString("verification_uri")
                .ifBlank { response.optString("verification_url", "https://microsoft.com/devicelogin") },
            expiresInSec = response.optInt("expires_in", 900),
            intervalSec = response.optInt("interval", 5).coerceAtLeast(3),
            message = response.optString("message", ""),
            tokenEndpoint = config.tokenEndpoint,
            clientId = clientId.trim(),
            scopes = config.scopes
        )
    }

    suspend fun pollDeviceCodeToken(
        session: DeviceCodeSession,
        onTick: (remainingSec: Int) -> Unit = {}
    ): OAuthTokenBundle = withContext(Dispatchers.IO) {
        val deadlineMs = System.currentTimeMillis() + session.expiresInSec * 1000L
        var pollIntervalMs = session.intervalSec * 1000L

        while (System.currentTimeMillis() < deadlineMs) {
            val remaining = ((deadlineMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
            onTick(remaining)
            delay(pollIntervalMs)

            val response = postForm(
                url = session.tokenEndpoint,
                params = mapOf(
                    "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                    "client_id" to session.clientId,
                    "device_code" to session.deviceCode
                )
            )

            val err = response.optString("error", "")
            when {
                err.isBlank() && response.has("access_token") -> {
                    val expiresIn = response.optLong("expires_in", 3600L)
                    return@withContext OAuthTokenBundle(
                        accessToken = response.getString("access_token"),
                        refreshToken = response.optString("refresh_token", ""),
                        expiresAtMs = System.currentTimeMillis() + expiresIn * 1000L,
                        tokenEndpoint = session.tokenEndpoint,
                        clientId = session.clientId,
                        scopes = session.scopes
                    )
                }
                err == "authorization_pending" -> continue
                err == "slow_down" -> {
                    pollIntervalMs += 5_000L
                    continue
                }
                err == "expired_token" -> error("Login code expired. Please request a new code.")
                err == "access_denied" -> error("Authorization denied by user.")
                else -> error(response.optString("error_description").ifBlank { err.ifBlank { "OAuth2 polling failed" } })
            }
        }
        error("Login code expired. Please try again.")
    }

    fun createPkceSession(
        config: OAuthProviderConfig,
        clientId: String,
        loginHintEmail: String = ""
    ): PkceSession {
        require(config.authEndpoint.isNotBlank()) { "Browser PKCE not configured for ${config.providerId}" }
        require(clientId.isNotBlank()) { "OAuth Client ID is required" }

        val verifier = generateRandomUrlSafe(48)
        val challenge = computeS256Challenge(verifier)
        val state = generateRandomUrlSafe(16)

        val query = buildMap {
            put("client_id", clientId.trim())
            put("redirect_uri", OAuthProviders.REDIRECT_URI)
            put("response_type", "code")
            put("scope", config.scopes)
            put("state", state)
            put("code_challenge", challenge)
            put("code_challenge_method", "S256")
            put("access_type", "offline")
            put("prompt", "consent")
            if (loginHintEmail.isNotBlank()) put("login_hint", loginHintEmail.trim())
        }.entries.joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }

        return PkceSession(
            state = state,
            codeVerifier = verifier,
            codeChallenge = challenge,
            authorizeUrl = "${config.authEndpoint}?$query",
            tokenEndpoint = config.tokenEndpoint,
            clientId = clientId.trim(),
            scopes = config.scopes
        )
    }

    suspend fun exchangePkceCode(
        session: PkceSession,
        authorizationCode: String
    ): OAuthTokenBundle = withContext(Dispatchers.IO) {
        val response = postForm(
            url = session.tokenEndpoint,
            params = mapOf(
                "grant_type" to "authorization_code",
                "client_id" to session.clientId,
                "code" to authorizationCode,
                "redirect_uri" to OAuthProviders.REDIRECT_URI,
                "code_verifier" to session.codeVerifier
            )
        )
        if (response.optString("error").isNotBlank()) {
            error(response.optString("error_description").ifBlank { response.optString("error") })
        }
        val expiresIn = response.optLong("expires_in", 3600L)
        OAuthTokenBundle(
            accessToken = response.getString("access_token"),
            refreshToken = response.optString("refresh_token", ""),
            expiresAtMs = System.currentTimeMillis() + expiresIn * 1000L,
            tokenEndpoint = session.tokenEndpoint,
            clientId = session.clientId,
            scopes = session.scopes
        )
    }

    private fun refreshAccessToken(bundle: OAuthTokenBundle): OAuthTokenBundle {
        val response = postForm(
            url = bundle.tokenEndpoint,
            params = mapOf(
                "grant_type" to "refresh_token",
                "client_id" to bundle.clientId,
                "refresh_token" to bundle.refreshToken,
                "scope" to bundle.scopes
            )
        )
        if (response.optString("error").isNotBlank()) {
            error(response.optString("error_description").ifBlank { response.optString("error") })
        }
        val expiresIn = response.optLong("expires_in", 3600L)
        return bundle.copy(
            accessToken = response.getString("access_token"),
            refreshToken = response.optString("refresh_token").ifBlank { bundle.refreshToken },
            expiresAtMs = System.currentTimeMillis() + expiresIn * 1000L
        )
    }

    private fun postForm(url: String, params: Map<String, String>): JSONObject {
        val body = params.entries.joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(body) }
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.use { s ->
                BufferedReader(InputStreamReader(s, StandardCharsets.UTF_8)).readText()
            }.orEmpty()
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8")

    companion object {
        fun generateRandomUrlSafe(byteCount: Int): String {
            val bytes = ByteArray(byteCount)
            SecureRandom().nextBytes(bytes)
            return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        }

        fun computeS256Challenge(verifier: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(verifier.toByteArray(StandardCharsets.US_ASCII))
            return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        }
    }
}
