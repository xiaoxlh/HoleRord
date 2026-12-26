package com.xiaoxlh.holerord

import com.xiaoxlh.holerord.data.model.FolderRole
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderRoleTest {

    @Test
    fun detectsRolesFromImapAttributesAndMultilingualNames() {
        assertEquals(FolderRole.SENT, FolderRole.detect("CustomSent", listOf("\\Sent")))
        assertEquals(FolderRole.TRASH, FolderRole.detect("[Gmail]/Bin", listOf("\\Trash")))
        assertEquals(FolderRole.INBOX, FolderRole.detect("INBOX"))
        assertEquals(FolderRole.SENT, FolderRole.detect("已发送"))
        assertEquals(FolderRole.DRAFTS, FolderRole.detect("草稿箱"))
        assertEquals(FolderRole.TRASH, FolderRole.detect("已删除"))
        assertEquals(FolderRole.SPAM, FolderRole.detect("垃圾邮件"))
        assertEquals(FolderRole.CUSTOM, FolderRole.detect("Projects/2026"))
    }
}
