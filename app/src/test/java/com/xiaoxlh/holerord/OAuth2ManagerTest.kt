package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.data.remote.OAuthFlowType
import com.xiaoxlh.holerord.data.remote.OAuthProviders
import com.xiaoxlh.holerord.data.remote.OAuthTokenBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OAuth2ManagerTest {

    @Test
    fun verifiesProviderOAuthEndpointsAndScopes() {
        val outlook = OAuthProviders.forProvider("outlook")
        assertNotNull(outlook)
        assertEquals(OAuthFlowType.DEVICE_CODE, outlook!!.flowType)
        assertTrue(outlook.scopes.contains("https://outlook.office.com/IMAP.AccessAsUser.All"))
        assertTrue(outlook.scopes.contains("https://outlook.office.com/SMTP.Send"))
        assertTrue(outlook.scopes.contains("offline_access"))

        val gmail = OAuthProviders.forProvider("gmail")
        assertNotNull(gmail)
        assertEquals(OAuthFlowType.PKCE_BROWSER, gmail!!.flowType)
        assertTrue(gmail.scopes.contains("https://mail.google.com/"))

        assertNull(OAuthProviders.forProvider("qq"))
    }

    @Test
    fun detectsTokenExpirationWithSafetyBuffer() {
        val now = 1_000_000L
        val fresh = OAuthTokenBundle(
            accessToken = "tok",
            refreshToken = "ref",
            expiresAtMs = now + 120_000L,
            tokenEndpoint = "https://example.com/token",
            clientId = "cid",
            scopes = "offline_access"
        )
        assertFalse(fresh.isExpiringSoon(now))

        val expiringSoon = fresh.copy(expiresAtMs = now + 30_000L)
        assertTrue(expiringSoon.isExpiringSoon(now))
    }
}
