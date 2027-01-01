package com.xiaoxlh.holerord.golden

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.remote.RichHtmlParser
import com.xiaoxlh.holerord.ui.screens.InboxScreen
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "zh-rCN-w240dp-h240dp-round-xhdpi")
class HtmlSnippetVisualCheckTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersSanitizedRealWorldHtmlSnippetsInInbox() {
        val bigHeadPadding = ".rule{margin:0;padding:4px;font-size:14px;} ".repeat(140)
        val rawGithub = """
            <!DOCTYPE html><html><head><style>$bigHeadPadding</style></head>
            <body><div><a href="https://github.com/xiaoxlh/HoleRord">HoleRord</a> CI 构建已通过，共 68 项测试成功。</div></body></html>
        """.trimIndent()
        val rawOutlookMso = """
            <?xml version="1.0"?><![if mso]><table><tr><td><![endif]>
            <o:p>您的账号安全验证已通过，无需额外操作。</o:p><v:rect fillcolor="#fff"></v:rect>
            <!--[if mso]></td></tr></table><![endif]-->
        """.trimIndent()
        val rawHtmlAsPlain = "<html><body><p>验证码为 <b>482910</b>，5 分钟内有效。</p></body></html>"
        val rawZeroWidth = "<div>&zwnj;&nbsp;&#847;\u200B本周订阅精选：手表应用设计规范更新</div>"

        val s1 = RichHtmlParser.makeSnippetFromRaw(rawGithub, isHtml = true)
        val s2 = RichHtmlParser.makeSnippetFromRaw(rawOutlookMso, isHtml = true)
        val s3 = RichHtmlParser.makeSnippetFromRaw(rawHtmlAsPlain, isHtml = false)
        val s4 = RichHtmlParser.sanitizeCachedSnippet(rawZeroWidth)

        listOf(s1, s2, s3, s4).forEach { s ->
            assertTrue("Expected non-blank cleaned snippet", s.isNotBlank())
            assertFalse("Leaked '<' in: $s", s.contains('<'))
            assertFalse("Leaked '>' in: $s", s.contains('>'))
            assertFalse("Leaked comment in: $s", s.contains("<!--"))
            assertFalse("Leaked CSS in: $s", s.contains("margin:0"))
        }

        val tBase = 1798335720000L
        val messages = listOf(
            MailMessage(
                id = 1L, accountId = 1L, folderRemoteName = "INBOX", uid = 1L,
                fromName = "GitHub", fromEmail = "notifications@github.com", toAddresses = "me@outlook.com",
                subject = "CI 构建通过", snippet = s1, sentAt = tBase - 5 * 60_000L, isRead = false, isStarred = true
            ),
            MailMessage(
                id = 2L, accountId = 1L, folderRemoteName = "INBOX", uid = 2L,
                fromName = "Microsoft", fromEmail = "security@microsoft.com", toAddresses = "me@outlook.com",
                subject = "安全验证提醒", snippet = s2, sentAt = tBase - 25 * 60_000L, isRead = false
            ),
            MailMessage(
                id = 3L, accountId = 1L, folderRemoteName = "INBOX", uid = 3L,
                fromName = "系统通知", fromEmail = "noreply@example.com", toAddresses = "me@outlook.com",
                subject = "登录验证码", snippet = s3, sentAt = tBase - 60 * 60_000L, isRead = true
            ),
            MailMessage(
                id = 4L, accountId = 1L, folderRemoteName = "INBOX", uid = 4L,
                fromName = "周刊", fromEmail = "news@example.com", toAddresses = "me@outlook.com",
                subject = "设计规范更新", snippet = s4, sentAt = tBase - 120 * 60_000L, isRead = true
            )
        )

        val state = GoldenTestFixtures.inboxState.copy(messages = messages)
        composeRule.setContent {
            GoldenTestFixtures.WatchFrame { metrics ->
                InboxScreen(
                    metrics = metrics,
                    state = state,
                    onOpenMessage = {}, onOpenDraft = {}, onCompose = {}, onSelectFolder = {},
                    onOpenMore = {}, onOpenSearch = {}, onRefresh = {}, onMarkAllRead = {},
                    onLoadMore = {}, onDismissBanner = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(
            filePath = "build/outputs/snippet_fix_preview_round.png",
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record)
        )
    }
}
