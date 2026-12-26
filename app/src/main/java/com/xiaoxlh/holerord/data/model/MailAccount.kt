package com.xiaoxlh.holerord.data.model

enum class AuthType {
    PASSWORD,
    XOAUTH2; // Reserved for Phase 2 OAuth 2.0 Device Code flow

    companion object {
        fun fromName(value: String?): AuthType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PASSWORD
    }
}

data class MailAccount(
    val id: Long = 0L,
    val displayName: String,
    val email: String,
    val username: String,
    val providerId: String,
    val imapHost: String,
    val imapPort: Int,
    val imapSecurity: MailSecurity,
    val smtpHost: String,
    val smtpPort: Int,
    val smtpSecurity: MailSecurity,
    val authType: AuthType = AuthType.PASSWORD,
    val isDefault: Boolean = false,
    val isDemo: Boolean = false,
    val lastSyncedAt: Long = 0L
) {
    val label: String
        get() = displayName.ifBlank { email }
}
