package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.ui.components.LinkSafetyInspector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkSafetyInspectorTest {

    @Test
    fun safeHttpsLinkIsNotHighRisk() {
        val report = LinkSafetyInspector.inspect(
            rawUrl = "https://github.com/xiaoxlh/HoleRord",
            displayLabel = "HoleRord Repo",
            isSpamSource = false
        )
        assertEquals("github.com", report.host)
        assertFalse(report.isHighRisk)
        assertFalse(report.isSpamSource)
        assertFalse(report.isDomainMismatch)
        assertFalse(report.isInsecureHttp)
        assertFalse(report.isSuspiciousHost)
    }

    @Test
    fun legitimateLinkInSpamIsNotHighRisk() {
        val report = LinkSafetyInspector.inspect(
            rawUrl = "https://account.microsoft.com/security",
            displayLabel = "account.microsoft.com",
            isSpamSource = true
        )
        assertEquals("account.microsoft.com", report.host)
        assertTrue(report.isSpamSource)
        assertFalse(report.isDomainMismatch)
        assertFalse(report.isSuspiciousHost)
        assertFalse(report.isHighRisk)
    }

    @Test
    fun detectsSpoofedDomainLabelAndSpamSource() {
        val report = LinkSafetyInspector.inspect(
            rawUrl = "https://evil-phish.example/login",
            displayLabel = "https://account.microsoft.com/security",
            isSpamSource = true
        )
        assertEquals("evil-phish.example", report.host)
        assertTrue(report.isHighRisk)
        assertTrue(report.isSpamSource)
        assertTrue(report.isDomainMismatch)
    }

    @Test
    fun allowsSameSubdomainWithoutFalsePositiveMismatch() {
        val report = LinkSafetyInspector.inspect(
            rawUrl = "https://login.microsoft.com/oauth",
            displayLabel = "microsoft.com",
            isSpamSource = false
        )
        assertFalse(report.isDomainMismatch)
        assertFalse(report.isHighRisk)
    }

    @Test
    fun detectsHttpAndIpOrPunycodeHosts() {
        val ipReport = LinkSafetyInspector.inspect("http://192.168.1.50/verify")
        assertTrue(ipReport.isInsecureHttp)
        assertTrue(ipReport.isSuspiciousHost)
        assertTrue(ipReport.isHighRisk)

        val punyReport = LinkSafetyInspector.inspect("https://xn--pple-43d.com/login")
        assertTrue(punyReport.isSuspiciousHost)
        assertTrue(punyReport.isHighRisk)
    }
}
