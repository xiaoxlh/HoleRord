package com.xiaoxlh.holerord.data.demo

import com.xiaoxlh.holerord.data.local.HoleRordDatabase
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailAttachment
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.model.MailSecurity
import com.xiaoxlh.holerord.data.remote.RichHtmlParser
import com.xiaoxlh.holerord.ui.i18n.AppLanguage

/**
 * Seeds a realistic offline demo mailbox so users can immediately inspect
 * round & square WearM3 layouts on WSA and Android 14 watches before entering IMAP credentials.
 */
object DemoMailboxSeeder {

    fun createDemoAccount(db: HoleRordDatabase, language: AppLanguage): Long {
        val now = System.currentTimeMillis()
        val isZh = language == AppLanguage.ZH

        val accountId = db.insertAccount(
            MailAccount(
                displayName = if (isZh) "演示邮箱" else "HoleRord Demo",
                email = "demo@holerord.local",
                username = "demo@holerord.local",
                providerId = "custom",
                imapHost = "imap.holerord.local",
                imapPort = 993,
                imapSecurity = MailSecurity.SSL_TLS,
                smtpHost = "smtp.holerord.local",
                smtpPort = 465,
                smtpSecurity = MailSecurity.SSL_TLS,
                isDefault = true,
                isDemo = true,
                lastSyncedAt = now
            )
        )

        db.upsertFolders(
            accountId,
            listOf(
                MailFolder(accountId = accountId, remoteName = "INBOX", displayName = "INBOX", role = FolderRole.INBOX, unreadCount = 2, totalCount = 4),
                MailFolder(accountId = accountId, remoteName = "Sent", displayName = "Sent", role = FolderRole.SENT, unreadCount = 0, totalCount = 1),
                MailFolder(accountId = accountId, remoteName = "Archive", displayName = "Archive", role = FolderRole.ARCHIVE, unreadCount = 0, totalCount = 0),
                MailFolder(accountId = accountId, remoteName = "Trash", displayName = "Trash", role = FolderRole.TRASH, unreadCount = 0, totalCount = 0)
            )
        )

        val welcomeHtml = if (isZh) {
            """
            <h2>欢迎使用 HoleRord</h2>
            <p>这是一封<b>原生 Compose 富文本</b>示例邮件，完全不依赖系统 <code>WebView</code>，在精简手表 ROM 上同样流畅安全。</p>
            <blockquote>专为圆屏与方屏安卓手表设计，纯黑 OLED 搭配 #FF5757 主题强调色。</blockquote>
            <ul>
                <li>支持常见邮箱预设与个人自定义 <b>IMAP / SMTP</b></li>
                <li>支持右滑返回与系统返回键双交互</li>
                <li>无多余功能，专注收发信与离线阅读</li>
            </ul>
            <hr/>
            <p>你可以随时在「设置 → 管理邮箱账号」中移除此演示账号，或直接添加真实邮箱。</p>
            """.trimIndent()
        } else {
            """
            <h2>Welcome to HoleRord</h2>
            <p>This message is rendered with our <b>native Compose rich-HTML engine</b> — zero <code>WebView</code> required, so it works even on stripped Android watch ROMs.</p>
            <blockquote>Built for both round and square Android watches in pure OLED dark mode with #FF5757 accent.</blockquote>
            <ul>
                <li>Built-in provider presets &amp; personal <b>IMAP / SMTP</b></li>
                <li>Dual back navigation: swipe-to-dismiss + system back</li>
                <li>Zero bloat — focused reading, replying, and search</li>
            </ul>
            <hr/>
            <p>Remove this demo mailbox anytime under Settings → Manage Accounts, or add your real email now.</p>
            """.trimIndent()
        }

        val inboxMessages = listOf(
            MailMessage(
                accountId = accountId,
                folderRemoteName = "INBOX",
                uid = 1004L,
                messageIdHeader = "<welcome@holerord.local>",
                fromName = "HoleRord",
                fromEmail = "hello@holerord.local",
                toAddresses = "demo@holerord.local",
                subject = if (isZh) "欢迎体验 HoleRord 手表邮箱" else "Welcome to HoleRord Watch Mail",
                snippet = RichHtmlParser.makeSnippet(RichHtmlParser.toPlainText(welcomeHtml)),
                textBody = RichHtmlParser.toPlainText(welcomeHtml),
                htmlBody = welcomeHtml,
                sentAt = now - 5 * 60_000L,
                isRead = false,
                isStarred = true,
                hasAttachments = true,
                isBodyLoaded = true
            ),
            MailMessage(
                accountId = accountId,
                folderRemoteName = "INBOX",
                uid = 1003L,
                messageIdHeader = "<deploy@holerord.local>",
                fromName = if (isZh) "服务器监控" else "Server Alert",
                fromEmail = "ops@example.org",
                toAddresses = "demo@holerord.local",
                subject = if (isZh) "夜间备份已完成 (00:00)" else "Nightly backup completed (00:00)",
                snippet = if (isZh) "所有数据库快照已校验通过，耗时 42 秒。" else "All database snapshots verified in 42s with zero warnings.",
                textBody = if (isZh) {
                    "您好：\n\n主机 mail-node-01 夜间增量备份已于 00:00 完成。\n- 耗时：42 秒\n- 校验：SHA-256 通过\n- 剩余空间：68%"
                } else {
                    "Hi,\n\nNightly incremental backup on mail-node-01 finished at 00:00.\n- Duration: 42s\n- Checksum: SHA-256 OK\n- Free disk: 68%"
                },
                sentAt = now - 95 * 60_000L,
                isRead = false,
                isStarred = false,
                hasAttachments = false,
                isBodyLoaded = true
            ),
            MailMessage(
                accountId = accountId,
                folderRemoteName = "INBOX",
                uid = 1002L,
                messageIdHeader = "<coffee@holerord.local>",
                fromName = if (isZh) "林明" else "Alex Lin",
                fromEmail = "alex@example.com",
                toAddresses = "demo@holerord.local",
                subject = if (isZh) "周末咖啡 + 手表实测？" else "Weekend coffee + watch test?",
                snippet = if (isZh) "这周六下午有空吗？顺便看看你新做的圆屏手表邮箱！" else "Free Saturday afternoon? Would love to see the new round watch mail app!",
                textBody = if (isZh) {
                    "这周六下午三点老地方喝杯咖啡？\n\n听说你在给 Android 14 圆屏手表写 WearM3 邮箱，正好带出来实机看看效果！"
                } else {
                    "Coffee at 3 PM this Saturday?\n\nHeard you're building a WearM3 mailbox for your Android 14 round watch — bring it along so we can test it!"
                },
                sentAt = now - 6 * 3_600_000L,
                isRead = true,
                isStarred = false,
                hasAttachments = false,
                isBodyLoaded = true
            ),
            MailMessage(
                accountId = accountId,
                folderRemoteName = "INBOX",
                uid = 1001L,
                messageIdHeader = "<receipt@holerord.local>",
                fromName = "GitHub",
                fromEmail = "noreply@github.com",
                toAddresses = "demo@holerord.local",
                subject = if (isZh) "[HoleRord] Release v0.1.0 打包检查" else "[HoleRord] Release v0.1.0 checklist",
                snippet = if (isZh) "minSdk 26，无 WebView 依赖，支持圆方双屏。" else "minSdk 26, WebView-free HTML renderer, round & square screens.",
                textBody = if (isZh) {
                    "Release 检查清单：\n1. 非 Wear OS 手表免 GMS 安装\n2. 纯黑深色主题 + #FF5757 强调色\n3. 常见邮箱预设与自定义 IMAP/SMTP"
                } else {
                    "Release checklist:\n1. Non-Wear OS watch install without GMS\n2. Pure dark OLED + #FF5757 accent\n3. Provider presets + custom IMAP/SMTP"
                },
                sentAt = now - 26 * 3_600_000L,
                isRead = true,
                isStarred = true,
                hasAttachments = false,
                isBodyLoaded = true
            )
        )

        val inserted = db.upsertSyncedMessages(accountId, "INBOX", inboxMessages)
        inserted.firstOrNull { it.uid == 1004L }?.let { welcomeMsg ->
            db.updateMessageBody(
                messageId = welcomeMsg.id,
                textBody = welcomeMsg.textBody,
                htmlBody = welcomeMsg.htmlBody,
                snippet = welcomeMsg.snippet,
                attachments = listOf(
                    MailAttachment(
                        messageId = welcomeMsg.id,
                        fileName = "HoleRord_QuickGuide.txt",
                        mimeType = "text/plain",
                        sizeBytes = 2_480L,
                        partIndex = 0
                    )
                )
            )
        }

        db.upsertSyncedMessages(
            accountId,
            "Sent",
            listOf(
                MailMessage(
                    accountId = accountId,
                    folderRemoteName = "Sent",
                    uid = 2001L,
                    fromName = if (isZh) "演示邮箱" else "HoleRord Demo",
                    fromEmail = "demo@holerord.local",
                    toAddresses = "alex@example.com",
                    subject = if (isZh) "回复：周末咖啡 + 手表实测？" else "Re: Weekend coffee + watch test?",
                    snippet = if (isZh) "没问题，周六见！" else "Sounds great, see you Saturday!",
                    textBody = if (isZh) "没问题，周六下午三点见！" else "Sounds great, see you Saturday at 3 PM!",
                    sentAt = now - 5 * 3_600_000L,
                    isRead = true,
                    isBodyLoaded = true
                )
            )
        )

        return accountId
    }
}
