package com.xiaoxlh.holerord.golden

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText
import com.github.takahirom.roborazzi.captureRoboImage
import com.xiaoxlh.holerord.data.model.AccentMode
import com.xiaoxlh.holerord.data.model.AppSettings
import com.xiaoxlh.holerord.data.model.AuthType
import com.xiaoxlh.holerord.data.model.DraftMessage
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailAttachment
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.model.MailSecurity
import com.xiaoxlh.holerord.data.model.StorageStats
import com.xiaoxlh.holerord.data.remote.DeviceCodeSession
import com.xiaoxlh.holerord.ui.components.LocalClockMillis
import com.xiaoxlh.holerord.ui.i18n.AppLanguage
import com.xiaoxlh.holerord.ui.i18n.ChineseStrings
import com.xiaoxlh.holerord.ui.i18n.LocalStrings
import com.xiaoxlh.holerord.ui.navigation.Route
import com.xiaoxlh.holerord.ui.screens.AboutScreen
import com.xiaoxlh.holerord.ui.screens.AccentColorScreen
import com.xiaoxlh.holerord.ui.screens.AddAccountScreen
import com.xiaoxlh.holerord.ui.screens.BuiltInFilePickerScreen
import com.xiaoxlh.holerord.ui.screens.BuiltInMediaPickerScreen
import com.xiaoxlh.holerord.ui.screens.ComposeBodyEditorScreen
import com.xiaoxlh.holerord.ui.screens.ComposeScreen
import com.xiaoxlh.holerord.ui.screens.InboxScreen
import com.xiaoxlh.holerord.ui.screens.MessageReaderScreen
import com.xiaoxlh.holerord.ui.screens.MoreScreen
import com.xiaoxlh.holerord.ui.screens.OAuthDeviceLoginScreen
import com.xiaoxlh.holerord.ui.screens.OpenSourceLicensesScreen
import com.xiaoxlh.holerord.ui.screens.SearchScreen
import com.xiaoxlh.holerord.ui.screens.SettingsScreen
import com.xiaoxlh.holerord.ui.screens.StarterBrandScreen
import com.xiaoxlh.holerord.ui.screens.StarterGuideScreen
import com.xiaoxlh.holerord.ui.screens.StarterReadyScreen
import com.xiaoxlh.holerord.ui.screens.StarterTermsScreen
import com.xiaoxlh.holerord.ui.screens.StorageScreen
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.HoleRordTheme
import com.xiaoxlh.holerord.ui.theme.WatchMetrics
import com.xiaoxlh.holerord.ui.theme.rememberWatchMetrics
import com.xiaoxlh.holerord.vm.HoleRordUiState

object GoldenTestFixtures {

    // Fixed timestamp: 2026-12-27 09:42:00 CST (UTC+8)
    private const val T_BASE = 1798335720000L

    private val fixedTimeSource = object : TimeSource {
        @Composable
        override fun currentTime(): String = "10:08"
    }

    val settings = AppSettings(
        language = AppLanguage.ZH,
        hasChosenLanguage = true,
        hasAcceptedTerms = true,
        syncIntervalMinutes = 30,
        notificationsEnabled = true,
        fontScale = 1.0f,
        accentMode = AccentMode.CORAL,
        customAccentHex = "#FF5757"
    )

    val outlookAccount = MailAccount(
        id = 1L,
        displayName = "xiaoxlh",
        email = "xiaoxlh@outlook.com",
        username = "xiaoxlh@outlook.com",
        providerId = "outlook",
        imapHost = "outlook.office365.com",
        imapPort = 993,
        imapSecurity = MailSecurity.SSL_TLS,
        smtpHost = "smtp.office365.com",
        smtpPort = 587,
        smtpSecurity = MailSecurity.STARTTLS,
        authType = AuthType.XOAUTH2,
        isDefault = true,
        isDemo = false,
        lastSyncedAt = T_BASE
    )

    val qqAccount = MailAccount(
        id = 2L,
        displayName = "备用邮箱",
        email = "demo@qq.com",
        username = "demo@qq.com",
        providerId = "qq",
        imapHost = "imap.qq.com",
        imapPort = 993,
        imapSecurity = MailSecurity.SSL_TLS,
        smtpHost = "smtp.qq.com",
        smtpPort = 465,
        smtpSecurity = MailSecurity.SSL_TLS,
        authType = AuthType.PASSWORD,
        isDefault = false,
        isDemo = false,
        lastSyncedAt = T_BASE - 3600_000L
    )

    val accounts = listOf(outlookAccount, qqAccount)

    val inboxFolder = MailFolder(1L, 1L, "INBOX", "INBOX", FolderRole.INBOX, unreadCount = 2, totalCount = 12)
    val starredFolder = MailFolder(2L, 1L, "Starred", "Starred", FolderRole.STARRED, unreadCount = 0, totalCount = 3)
    val sentFolder = MailFolder(3L, 1L, "Sent", "Sent", FolderRole.SENT, unreadCount = 0, totalCount = 8)
    val draftsFolder = MailFolder(4L, 1L, "Drafts", "Drafts", FolderRole.DRAFTS, unreadCount = 0, totalCount = 1)
    val archiveFolder = MailFolder(5L, 1L, "Archive", "Archive", FolderRole.ARCHIVE, unreadCount = 0, totalCount = 4)
    val spamFolder = MailFolder(6L, 1L, "Junk", "Junk", FolderRole.SPAM, unreadCount = 1, totalCount = 2)
    val trashFolder = MailFolder(7L, 1L, "Deleted", "Deleted", FolderRole.TRASH, unreadCount = 0, totalCount = 5)

    val folders = listOf(
        inboxFolder, starredFolder, sentFolder, draftsFolder, archiveFolder, spamFolder, trashFolder
    )

    val sampleMessage1 = MailMessage(
        id = 101L,
        accountId = 1L,
        folderRemoteName = "INBOX",
        uid = 101L,
        fromName = "GitHub",
        fromEmail = "notifications@github.com",
        toAddresses = "xiaoxlh@outlook.com",
        subject = "HoleRord v1.0.0 CI 通过",
        snippet = "Android CI #52000571 已构建成功，欢迎下载测试。",
        textBody = "Android CI #52000571 已构建成功。\n\nRelease: https://github.com/xiaoxlh/HoleRord/releases/tag/v1.0.0",
        htmlBody = """
            <h2>HoleRord v1.0.0</h2>
            <p>恭喜！<b>Android CI</b> 已在 <i>ubuntu-latest</i> 上全部通过。</p>
            <blockquote>圆屏与方屏自适应 WearM3 Expressive，无需 GMS 或 WebView。</blockquote>
            <p>查看详情：<a href="https://github.com/xiaoxlh/HoleRord">HoleRord GitHub</a></p>
        """.trimIndent(),
        sentAt = T_BASE - 12 * 60_000L,
        isRead = false,
        isStarred = true,
        hasAttachments = true,
        isBodyLoaded = true
    )

    val sampleMessage2 = MailMessage(
        id = 102L,
        accountId = 1L,
        folderRemoteName = "INBOX",
        uid = 102L,
        fromName = "Microsoft 账户团队",
        fromEmail = "account-security@microsoft.com",
        toAddresses = "xiaoxlh@outlook.com",
        subject = "安全登录确认",
        snippet = "检测到新的 OAuth 2.0 设备码登录。",
        sentAt = T_BASE - 48 * 60_000L,
        isRead = false,
        isStarred = false,
        hasAttachments = false,
        isBodyLoaded = true
    )

    val sampleMessage3 = MailMessage(
        id = 103L,
        accountId = 1L,
        folderRemoteName = "INBOX",
        uid = 103L,
        fromName = "Lin",
        fromEmail = "lin@example.com",
        toAddresses = "xiaoxlh@outlook.com",
        subject = "周末一起去喝咖啡？",
        snippet = "周六下午三点老地方见～",
        sentAt = T_BASE - 24 * 3600_000L,
        isRead = true,
        isStarred = false,
        hasAttachments = false,
        isBodyLoaded = true
    )

    val sampleSpamMessage = MailMessage(
        id = 201L,
        accountId = 1L,
        folderRemoteName = "Junk",
        uid = 201L,
        fromName = "Newsletter",
        fromEmail = "news@promo.example",
        toAddresses = "xiaoxlh@outlook.com",
        subject = "冬季新品订阅简报",
        snippet = "点击查看本周更新内容。",
        sentAt = T_BASE - 3 * 3600_000L,
        isRead = false,
        isStarred = false,
        hasAttachments = false,
        isBodyLoaded = true
    )

    val sampleAttachments = listOf(
        MailAttachment(1L, 101L, "release-notes.pdf", "application/pdf", 248_320L, 0),
        MailAttachment(2L, 101L, "preview.png", "image/png", 1_245_184L, 1)
    )

    val sampleDrafts = listOf(
        DraftMessage(1L, 1L, "lin@example.com", "", "Re: 周末聚会", "好的，我准时到！", updatedAt = T_BASE - 5 * 60_000L)
    )

    val storageStats = StorageStats(
        databaseBytes = 1_482_752L,
        attachmentCacheBytes = 3_215_360L,
        otherCacheBytes = 425_984L,
        settingsBytes = 12_288L,
        messageCount = 35,
        bodyLoadedCount = 14,
        draftCount = 1
    )

    val oauthSession = DeviceCodeSession(
        deviceCode = "demo-device-code",
        userCode = "HR26-W8K9",
        verificationUri = "https://microsoft.com/devicelogin",
        expiresInSec = 900,
        intervalSec = 5,
        message = "Enter the code",
        tokenEndpoint = "https://login.microsoftonline.com/common/oauth2/v2.0/token",
        clientId = "demo-client-id",
        scopes = "https://outlook.office.com/IMAP.AccessAsUser.All"
    )

    val inboxState = HoleRordUiState(
        isReady = true,
        settings = settings,
        accounts = accounts,
        activeAccount = outlookAccount,
        folders = folders,
        activeFolder = inboxFolder,
        messages = listOf(sampleMessage1, sampleMessage2, sampleMessage3),
        drafts = sampleDrafts,
        isSyncing = false,
        canLoadMore = true,
        readerMessage = sampleMessage1,
        readerAttachments = sampleAttachments,
        searchResults = listOf(sampleMessage1, sampleMessage3),
        storageStats = storageStats
    )

    val spamState = inboxState.copy(
        activeFolder = spamFolder,
        messages = listOf(sampleSpamMessage)
    )

    @Composable
    fun WatchFrame(
        content: @Composable (WatchMetrics) -> Unit
    ) {
        val metrics = rememberWatchMetrics()
        HoleRordTheme(
            fontScaleFactor = 1.0f,
            accentMode = AccentMode.CORAL,
            customAccentHex = "#FF5757"
        ) {
            CompositionLocalProvider(
                LocalStrings provides ChineseStrings,
                LocalClockMillis provides { T_BASE }
            ) {
                AppScaffold(
                    timeText = {
                        if (metrics.isRound) {
                            TimeText(timeSource = fixedTimeSource)
                        }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HoleRordColors.Background)
                    ) {
                        content(metrics)
                    }
                }
            }
        }
    }

    fun captureScreen(
        rule: ComposeContentTestRule,
        prefix: String,
        name: String,
        pauseClock: Boolean = false,
        afterSetContent: ((ComposeContentTestRule) -> Unit)? = null,
        screen: @Composable (WatchMetrics) -> Unit
    ) {
        if (pauseClock) {
            rule.mainClock.autoAdvance = false
        }
        rule.setContent {
            WatchFrame { metrics -> screen(metrics) }
        }
        if (pauseClock) {
            rule.mainClock.advanceTimeBy(200)
        } else {
            rule.waitForIdle()
        }
        afterSetContent?.invoke(rule)
        if (!pauseClock) {
            rule.waitForIdle()
        }
        rule.onRoot().captureRoboImage("src/test/snapshots/${prefix}_$name.png")
    }

    fun runAllScreens(rule: ComposeContentTestRule, prefix: String) {
        // Call individually via JUnit methods for isolated Compose trees; helper kept for shared builders.
    }

    @Composable
    fun RenderByIndex(index: Int, metrics: WatchMetrics) {
        when (index) {
            1 -> StarterBrandScreen(metrics = metrics, onStart = {})
            2 -> StarterGuideScreen(metrics = metrics, currentLanguage = AppLanguage.ZH, onSelectLanguage = {}, onNext = {})
            3 -> StarterTermsScreen(metrics = metrics, onAgree = {}, onDecline = {})
            4 -> StarterReadyScreen(metrics = metrics, onAddAccount = {}, onLoadDemo = {})
            5, 6 -> InboxScreen(
                metrics = metrics,
                state = inboxState,
                onOpenMessage = {},
                onOpenDraft = {},
                onCompose = {},
                onSelectFolder = {},
                onOpenMore = {},
                onOpenSearch = {},
                onRefresh = {},
                onMarkAllRead = {},
                onLoadMore = {},
                onDismissBanner = {}
            )
            7 -> InboxScreen(
                metrics = metrics,
                state = spamState,
                onOpenMessage = {},
                onOpenDraft = {},
                onCompose = {},
                onSelectFolder = {},
                onOpenMore = {},
                onOpenSearch = {},
                onRefresh = {},
                onMarkAllRead = {},
                onLoadMore = {},
                onDismissBanner = {}
            )
            8 -> MessageReaderScreen(
                metrics = metrics,
                message = sampleMessage1,
                attachments = sampleAttachments,
                isLoading = false,
                isSpam = false,
                onReply = {},
                onReplyAll = {},
                onForward = {},
                onToggleStar = {},
                onToggleRead = {},
                onArchive = {},
                onDelete = {},
                onComposeTo = {},
                onDownloadAttachment = { _, _, _, _ -> }
            )
            9 -> ComposeScreen(
                metrics = metrics,
                args = Route.Compose(
                    initialTo = "lin@example.com",
                    initialSubject = "HoleRord v1.0.0",
                    initialBody = "**你好**，这是一封手表发出的邮件。"
                ),
                onSend = { _, _, _, _, _, _, _, _, _, _ -> },
                onSaveDraft = { _, _, _, _, _, _, _ -> },
                onSentFinished = {}
            )
            10 -> ComposeBodyEditorScreen(
                metrics = metrics,
                initialText = "# 标题\n**粗体** 与 *斜体*\n- 列表项一\n[HoleRord](https://github.com/xiaoxlh/HoleRord)",
                initialRich = true,
                onConfirm = { _, _ -> }
            )
            11 -> BuiltInMediaPickerScreen(metrics = metrics, onPicked = {}, onBack = {})
            12 -> BuiltInFilePickerScreen(metrics = metrics, onPicked = {}, onBack = {})
            13 -> MoreScreen(
                metrics = metrics,
                accounts = accounts,
                activeAccount = outlookAccount,
                onSelectAccount = {},
                onAddAccount = {},
                onOpenSettings = {}
            )
            14 -> SearchScreen(
                metrics = metrics,
                results = listOf(sampleMessage1, sampleMessage3),
                isSearching = false,
                onSearchLocal = {},
                onSearchServer = {},
                onOpenMessage = {}
            )
            15 -> AddAccountScreen(
                metrics = metrics,
                initialProviderId = null,
                oauthDeviceSession = null,
                oauthRemainingSec = 0,
                oauthError = null,
                onPickProvider = {},
                onTestAndSave = { _, _, _, _ -> },
                onStartDeviceCodeOAuth = { _, _, _, _, _ -> },
                onStartPkceOAuth = { _, _, _, _, _, _ -> },
                onCancelOAuth = {},
                onSaved = {}
            )
            16 -> OAuthDeviceLoginScreen(
                metrics = metrics,
                session = oauthSession,
                remainingSec = 872,
                errorMessage = null,
                onCancel = {}
            )
            17 -> SettingsScreen(
                metrics = metrics,
                settings = settings,
                onSelectLanguage = {},
                onSelectSyncInterval = {},
                onToggleNotifications = {},
                onSelectFontScale = {},
                onOpenAccentColor = {},
                onManageAccounts = {},
                onOpenStorage = {},
                onOpenAbout = {}
            )
            18 -> AccentColorScreen(
                metrics = metrics,
                currentMode = AccentMode.CORAL,
                customHex = "#FF5757",
                onSelectMode = {},
                onSelectCustomHex = {}
            )
            19 -> StorageScreen(
                metrics = metrics,
                stats = storageStats,
                isCleaning = false,
                onRefresh = {},
                onClean = { _, _ -> }
            )
            20 -> AboutScreen(
                metrics = metrics,
                onOpenLicenses = {},
                onOpenTerms = {},
                onOpenGuide = {}
            )
            21 -> OpenSourceLicensesScreen(metrics = metrics)
        }
    }

    fun openFolderDropdown(rule: ComposeContentTestRule) {
        rule.onNodeWithText("收件箱").performClick()
        rule.waitForIdle()
    }
}
