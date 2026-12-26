package com.xiaoxlh.holerord.data.model

enum class MailSecurity(val label: String) {
    SSL_TLS("SSL/TLS"),
    STARTTLS("STARTTLS"),
    NONE("None");

    companion object {
        fun fromName(value: String?): MailSecurity =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SSL_TLS
    }
}

enum class ProviderAuthHint {
    APP_PASSWORD,
    AUTH_CODE,
    OUTLOOK_NOTE,
    CUSTOM
}

data class MailProviderPreset(
    val id: String,
    val displayName: String,
    val domains: List<String>,
    val imapHost: String,
    val imapPort: Int,
    val imapSecurity: MailSecurity,
    val smtpHost: String,
    val smtpPort: Int,
    val smtpSecurity: MailSecurity,
    val authHint: ProviderAuthHint
) {
    val isCustom: Boolean get() = id == MailProviders.CUSTOM_ID
}

object MailProviders {
    const val CUSTOM_ID = "custom"

    val all: List<MailProviderPreset> = listOf(
        MailProviderPreset(
            id = "qq",
            displayName = "QQ Mail",
            domains = listOf("qq.com", "foxmail.com"),
            imapHost = "imap.qq.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.qq.com",
            smtpPort = 465,
            smtpSecurity = MailSecurity.SSL_TLS,
            authHint = ProviderAuthHint.AUTH_CODE
        ),
        MailProviderPreset(
            id = "163",
            displayName = "163 Mail",
            domains = listOf("163.com"),
            imapHost = "imap.163.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.163.com",
            smtpPort = 465,
            smtpSecurity = MailSecurity.SSL_TLS,
            authHint = ProviderAuthHint.AUTH_CODE
        ),
        MailProviderPreset(
            id = "126",
            displayName = "126 Mail",
            domains = listOf("126.com", "yeah.net"),
            imapHost = "imap.126.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.126.com",
            smtpPort = 465,
            smtpSecurity = MailSecurity.SSL_TLS,
            authHint = ProviderAuthHint.AUTH_CODE
        ),
        MailProviderPreset(
            id = "gmail",
            displayName = "Gmail",
            domains = listOf("gmail.com", "googlemail.com"),
            imapHost = "imap.gmail.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.gmail.com",
            smtpPort = 465,
            smtpSecurity = MailSecurity.SSL_TLS,
            authHint = ProviderAuthHint.APP_PASSWORD
        ),
        MailProviderPreset(
            id = "outlook",
            displayName = "Outlook / Hotmail",
            domains = listOf("outlook.com", "hotmail.com", "live.com", "msn.com"),
            imapHost = "outlook.office365.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.office365.com",
            smtpPort = 587,
            smtpSecurity = MailSecurity.STARTTLS,
            authHint = ProviderAuthHint.OUTLOOK_NOTE
        ),
        MailProviderPreset(
            id = "icloud",
            displayName = "iCloud Mail",
            domains = listOf("icloud.com", "me.com", "mac.com"),
            imapHost = "imap.mail.me.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.mail.me.com",
            smtpPort = 587,
            smtpSecurity = MailSecurity.STARTTLS,
            authHint = ProviderAuthHint.APP_PASSWORD
        ),
        MailProviderPreset(
            id = "yahoo",
            displayName = "Yahoo Mail",
            domains = listOf("yahoo.com", "yahoo.co.jp", "ymail.com"),
            imapHost = "imap.mail.yahoo.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.mail.yahoo.com",
            smtpPort = 465,
            smtpSecurity = MailSecurity.SSL_TLS,
            authHint = ProviderAuthHint.APP_PASSWORD
        ),
        MailProviderPreset(
            id = "fastmail",
            displayName = "Fastmail",
            domains = listOf("fastmail.com", "fastmail.fm"),
            imapHost = "imap.fastmail.com",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "smtp.fastmail.com",
            smtpPort = 465,
            smtpSecurity = MailSecurity.SSL_TLS,
            authHint = ProviderAuthHint.APP_PASSWORD
        ),
        MailProviderPreset(
            id = CUSTOM_ID,
            displayName = "Custom IMAP/SMTP",
            domains = emptyList(),
            imapHost = "",
            imapPort = 993,
            imapSecurity = MailSecurity.SSL_TLS,
            smtpHost = "",
            smtpPort = 465,
            smtpSecurity = MailSecurity.SSL_TLS,
            authHint = ProviderAuthHint.CUSTOM
        )
    )

    fun byId(id: String): MailProviderPreset =
        all.firstOrNull { it.id == id } ?: all.last()

    fun suggestForEmail(email: String): MailProviderPreset? {
        val domain = email.substringAfter('@', "").trim().lowercase()
        if (domain.isEmpty()) return null
        return all.firstOrNull { preset -> preset.domains.any { it == domain } }
    }
}
