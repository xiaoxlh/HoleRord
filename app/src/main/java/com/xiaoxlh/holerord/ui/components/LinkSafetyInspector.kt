package com.xiaoxlh.holerord.ui.components

import java.net.URI
import java.util.Locale

data class LinkSafetyReport(
    val normalizedUrl: String,
    val host: String,
    val isSpamSource: Boolean,
    val isDomainMismatch: Boolean,
    val isInsecureHttp: Boolean,
    val isSuspiciousHost: Boolean
) {
    val isHighRisk: Boolean
        get() = isDomainMismatch || isSuspiciousHost
}

object LinkSafetyInspector {

    private val ipv4Regex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    private val hostFallbackRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://(?:[^@/?#]+@)?(\\[[^\\]]+]|[^:/?#]+)")
    private val labelDomainRegex = Regex("^(?:https?://)?((?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,})(?:[:/?#].*)?$")

    fun inspect(
        rawUrl: String,
        displayLabel: String? = null,
        isSpamSource: Boolean = false
    ): LinkSafetyReport {
        val trimmed = rawUrl.trim()
        val normalized = if (trimmed.startsWith("www.", ignoreCase = true)) {
            "https://$trimmed"
        } else {
            trimmed
        }
        val host = extractHost(normalized)
        val isInsecureHttp = normalized.startsWith("http://", ignoreCase = true)
        val isSuspiciousHost = host.isNotEmpty() && (
            ipv4Regex.matches(host) ||
                (host.startsWith("[") && host.endsWith("]")) ||
                host.contains("xn--", ignoreCase = true)
            )
        val isDomainMismatch = detectDomainMismatch(host, displayLabel)

        return LinkSafetyReport(
            normalizedUrl = normalized,
            host = host,
            isSpamSource = isSpamSource,
            isDomainMismatch = isDomainMismatch,
            isInsecureHttp = isInsecureHttp,
            isSuspiciousHost = isSuspiciousHost
        )
    }

    private fun extractHost(url: String): String {
        val parsedHost = runCatching { URI(url).host }.getOrNull()?.trim()
        if (!parsedHost.isNullOrEmpty()) {
            return parsedHost.lowercase(Locale.ROOT)
        }
        val match = hostFallbackRegex.find(url)
        return match?.groupValues?.getOrNull(1)?.trim()?.lowercase(Locale.ROOT).orEmpty()
    }

    private fun detectDomainMismatch(actualHost: String, displayLabel: String?): Boolean {
        if (actualHost.isBlank() || displayLabel.isNullOrBlank()) return false
        val cleanLabel = displayLabel.trim().trimEnd('↗', ' ', '.', ',', ';')
        val labelMatch = labelDomainRegex.matchEntire(cleanLabel) ?: return false
        val labelHost = stripWww(labelMatch.groupValues[1].lowercase(Locale.ROOT))
        val targetHost = stripWww(actualHost.lowercase(Locale.ROOT))
        if (labelHost.isBlank() || targetHost.isBlank()) return false
        return labelHost != targetHost &&
            !targetHost.endsWith(".$labelHost") &&
            !labelHost.endsWith(".$targetHost")
    }

    private fun stripWww(host: String): String =
        if (host.startsWith("www.")) host.removePrefix("www.") else host
}
