package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.data.AttachmentStorage
import com.xiaoxlh.holerord.data.remote.ImapSmtpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImapClientHelpersTest {

    @Test
    fun buildsValidRfc2971ImapClientIdMap() {
        val id = ImapSmtpClient.buildClientIdMap()
        assertEquals("HoleRord", id["name"])
        assertEquals("xiaoxlh", id["vendor"])
        assertTrue(!id["version"].isNullOrBlank())
    }

    @Test
    fun classifiesPreviewableImageAttachments() {
        assertTrue(AttachmentStorage.isPreviewableImage("image/png", "photo.bin"))
        assertTrue(AttachmentStorage.isPreviewableImage("application/octet-stream", "chart.JPG"))
        assertTrue(AttachmentStorage.isPreviewableImage("", "sticker.webp"))
        assertFalse(AttachmentStorage.isPreviewableImage("application/pdf", "report.pdf"))
        assertFalse(AttachmentStorage.isPreviewableImage("text/plain", "notes.txt"))
    }
}
