package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.data.model.MailProviders
import com.xiaoxlh.holerord.data.model.MailSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MailProviderTest {

    @Test
    fun suggestsBuiltInProvidersByDomain() {
        assertEquals("qq", MailProviders.suggestForEmail("alice@qq.com")?.id)
        assertEquals("qq", MailProviders.suggestForEmail("bob@foxmail.com")?.id)
        assertEquals("163", MailProviders.suggestForEmail("dev@163.com")?.id)
        assertEquals("126", MailProviders.suggestForEmail("dev@yeah.net")?.id)
        assertEquals("gmail", MailProviders.suggestForEmail("user@gmail.com")?.id)
        assertEquals("outlook", MailProviders.suggestForEmail("user@hotmail.com")?.id)
        assertEquals("icloud", MailProviders.suggestForEmail("user@icloud.com")?.id)
        assertNull(MailProviders.suggestForEmail("me@my-personal-server.io"))
    }

    @Test
    fun verifiesServerSecurityDefaults() {
        val qq = MailProviders.byId("qq")
        assertEquals("imap.qq.com", qq.imapHost)
        assertEquals(993, qq.imapPort)
        assertEquals(MailSecurity.SSL_TLS, qq.imapSecurity)
        assertEquals(465, qq.smtpPort)

        val outlook = MailProviders.byId("outlook")
        assertEquals(587, outlook.smtpPort)
        assertEquals(MailSecurity.STARTTLS, outlook.smtpSecurity)
    }
}
