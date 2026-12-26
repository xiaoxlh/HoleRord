package com.xiaoxlh.holerord.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.wear.compose.foundation.BasicSwipeToDismissBox
import androidx.wear.compose.foundation.rememberSwipeToDismissBoxState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.TimeText
import com.xiaoxlh.holerord.NotificationTarget
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.ui.screens.AboutScreen
import com.xiaoxlh.holerord.ui.screens.AccentColorScreen
import com.xiaoxlh.holerord.ui.screens.AccountsScreen
import com.xiaoxlh.holerord.ui.screens.AddAccountScreen
import com.xiaoxlh.holerord.ui.screens.ComposeScreen
import com.xiaoxlh.holerord.ui.screens.FoldersScreen
import com.xiaoxlh.holerord.ui.screens.InboxScreen
import com.xiaoxlh.holerord.ui.screens.MessageReaderScreen
import com.xiaoxlh.holerord.ui.screens.OpenSourceLicensesScreen
import com.xiaoxlh.holerord.ui.screens.SearchScreen
import com.xiaoxlh.holerord.ui.screens.SettingsScreen
import com.xiaoxlh.holerord.ui.screens.StarterBrandScreen
import com.xiaoxlh.holerord.ui.screens.StarterGuideScreen
import com.xiaoxlh.holerord.ui.screens.StarterReadyScreen
import com.xiaoxlh.holerord.ui.screens.StarterTermsScreen
import com.xiaoxlh.holerord.ui.screens.StorageScreen
import com.xiaoxlh.holerord.ui.theme.HoleRordColors
import com.xiaoxlh.holerord.ui.theme.rememberWatchMetrics
import com.xiaoxlh.holerord.vm.HoleRordController

@Composable
fun HoleRordNavHost(
    controller: HoleRordController,
    notificationTarget: NotificationTarget? = null,
    onConsumeNotification: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onExitApp: () -> Unit = {}
) {
    val state by controller.uiState.collectAsState()
    val metrics = rememberWatchMetrics()

    if (!state.isReady) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(HoleRordColors.Background)
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val backStack = remember {
        mutableStateListOf<Route>(
            when {
                state.accounts.isNotEmpty() -> Route.Inbox
                state.settings.hasAcceptedTerms -> Route.StarterReady
                else -> Route.StarterBrand
            }
        )
    }

    LaunchedEffect(notificationTarget, state.accounts.size) {
        val target = notificationTarget ?: return@LaunchedEffect
        if (target.messageId > 0L && state.accounts.isNotEmpty()) {
            controller.openMessageFromNotification(target.accountId, target.messageId)
            backStack.clear()
            backStack.add(Route.Inbox)
            backStack.add(Route.Reader(target.messageId))
            onConsumeNotification()
        }
    }

    LaunchedEffect(state.accounts.size) {
        val top = backStack.lastOrNull()
        val isStarterOrAdd = top == Route.StarterBrand ||
            top is Route.StarterGuide ||
            top is Route.StarterTerms ||
            top == Route.StarterReady ||
            top is Route.AddAccount
        if (state.accounts.isEmpty() && !isStarterOrAdd) {
            backStack.clear()
            backStack.add(if (state.settings.hasAcceptedTerms) Route.StarterReady else Route.StarterBrand)
        }
    }

    fun push(route: Route) {
        backStack.add(route)
    }

    fun pop() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun replaceAll(route: Route) {
        backStack.clear()
        backStack.add(route)
    }

    val current = backStack.last()
    val previous = if (backStack.size > 1) backStack[backStack.lastIndex - 1] else null
    val hasBackStack = previous != null

    // Defer notification permission prompt until the user actually reaches Inbox
    LaunchedEffect(current) {
        if (current == Route.Inbox) {
            onRequestNotificationPermission()
        }
    }

    // Intercept system back ONLY on sub-screens; on root screen let the watch OS exit immediately!
    BackHandler(enabled = hasBackStack) {
        pop()
    }

    AppScaffold(
        timeText = { if (metrics.isRound) TimeText() }
    ) {
        if (!hasBackStack) {
            // Root screen: NO SwipeToDismissBox interception so OS edge-swipe exit works natively
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HoleRordColors.Background)
            ) {
                RenderRoute(
                    route = current,
                    controller = controller,
                    state = state,
                    metrics = metrics,
                    onPush = ::push,
                    onPop = ::pop,
                    onReplaceAll = ::replaceAll,
                    onExitApp = onExitApp
                )
            }
        } else {
            val swipeState = rememberSwipeToDismissBoxState()
            BasicSwipeToDismissBox(
                state = swipeState,
                userSwipeEnabled = true,
                backgroundKey = previous,
                contentKey = current,
                onDismissed = { pop() },
                modifier = Modifier
                    .fillMaxSize()
                    .background(HoleRordColors.Background)
            ) { isBackground ->
                val routeToRender = if (isBackground) previous else current
                RenderRoute(
                    route = routeToRender,
                    controller = controller,
                    state = state,
                    metrics = metrics,
                    onPush = ::push,
                    onPop = ::pop,
                    onReplaceAll = ::replaceAll,
                    onExitApp = onExitApp
                )
            }
        }
    }
}

@Composable
private fun RenderRoute(
    route: Route,
    controller: HoleRordController,
    state: com.xiaoxlh.holerord.vm.HoleRordUiState,
    metrics: com.xiaoxlh.holerord.ui.theme.WatchMetrics,
    onPush: (Route) -> Unit,
    onPop: () -> Unit,
    onReplaceAll: (Route) -> Unit,
    onExitApp: () -> Unit
) {
    when (route) {
        Route.StarterBrand -> StarterBrandScreen(
            metrics = metrics,
            onStart = { onPush(Route.StarterGuide(standalone = false)) }
        )

        is Route.StarterGuide -> StarterGuideScreen(
            metrics = metrics,
            currentLanguage = state.settings.language,
            onSelectLanguage = controller::setLanguage,
            onNext = {
                if (route.standalone) onPop() else onPush(Route.StarterTerms(standalone = false))
            },
            standalone = route.standalone
        )

        is Route.StarterTerms -> StarterTermsScreen(
            metrics = metrics,
            onAgree = {
                if (route.standalone) {
                    onPop()
                } else {
                    controller.acceptTerms()
                    onReplaceAll(Route.StarterReady)
                }
            },
            onDecline = onExitApp,
            standalone = route.standalone
        )

        Route.StarterReady -> StarterReadyScreen(
            metrics = metrics,
            onAddAccount = { onPush(Route.AddAccount()) },
            onLoadDemo = { controller.loadDemoMailbox { onReplaceAll(Route.Inbox) } }
        )

        Route.Inbox -> InboxScreen(
            metrics = metrics,
            state = state,
            onOpenMessage = { msg ->
                controller.openMessage(msg.id)
                onPush(Route.Reader(msg.id))
            },
            onOpenDraft = { draft ->
                onPush(
                    Route.Compose(
                        initialTo = draft.toAddresses,
                        initialCc = draft.ccAddresses,
                        initialSubject = draft.subject,
                        initialBody = draft.body,
                        inReplyTo = draft.inReplyTo,
                        draftId = draft.id
                    )
                )
            },
            onCompose = { onPush(Route.Compose()) },
            onOpenFolders = { onPush(Route.Folders) },
            onOpenSearch = { onPush(Route.Search) },
            onRefresh = controller::syncActiveFolder,
            onMarkAllRead = controller::markAllRead,
            onLoadMore = controller::loadMoreMessages,
            onDismissBanner = controller::clearBanner
        )

        is Route.Reader -> {
            val readerMsg = state.readerMessage?.takeIf { it.id == route.messageId } ?: state.readerMessage
            val isSpamMsg = remember(readerMsg?.folderRemoteName, state.folders) {
                val remote = readerMsg?.folderRemoteName.orEmpty()
                val role = state.folders.firstOrNull { it.remoteName == remote }?.role
                    ?: FolderRole.detect(remote)
                role == FolderRole.SPAM
            }
            MessageReaderScreen(
                metrics = metrics,
                message = readerMsg,
                attachments = state.readerAttachments,
                isLoading = state.isLoadingReader,
                isSpam = isSpamMsg,
                onReply = { msg -> onPush(replyRoute(msg, replyAll = false, selfEmail = state.activeAccount?.email.orEmpty())) },
                onReplyAll = { msg -> onPush(replyRoute(msg, replyAll = true, selfEmail = state.activeAccount?.email.orEmpty())) },
                onForward = { msg -> onPush(forwardRoute(msg)) },
                onToggleStar = controller::toggleStar,
                onToggleRead = controller::toggleRead,
                onArchive = { msg -> controller.archiveMessage(msg, onPop) },
                onDelete = { msg -> controller.deleteMessage(msg, onPop) },
                onComposeTo = { addr -> onPush(Route.Compose(initialTo = addr)) },
                onDownloadAttachment = { msg, att, onReady, onError ->
                    controller.downloadAttachment(
                        message = msg,
                        attachment = att,
                        onReady = onReady,
                        onError = onError
                    )
                }
            )
        }

        is Route.Compose -> ComposeScreen(
            metrics = metrics,
            args = route,
            onSend = controller::sendEmail,
            onSaveDraft = controller::saveDraft,
            onSentFinished = onPop
        )

        Route.Folders -> FoldersScreen(
            metrics = metrics,
            accounts = state.accounts,
            activeAccount = state.activeAccount,
            folders = state.folders,
            activeFolder = state.activeFolder,
            draftCount = state.drafts.size,
            onSelectAccount = { acct ->
                controller.selectAccount(acct)
                onPop()
            },
            onSelectFolder = { folder ->
                controller.selectFolder(folder)
                onPop()
            },
            onAddAccount = { onPush(Route.AddAccount()) },
            onOpenSettings = { onPush(Route.Settings) }
        )

        Route.Search -> SearchScreen(
            metrics = metrics,
            results = state.searchResults,
            isSearching = state.isSearching,
            onSearchLocal = controller::searchLocal,
            onSearchServer = controller::searchServer,
            onOpenMessage = { msg ->
                controller.openMessage(msg.id)
                onPush(Route.Reader(msg.id))
            }
        )

        Route.Accounts -> AccountsScreen(
            metrics = metrics,
            accounts = state.accounts,
            onSetDefault = controller::setDefaultAccount,
            onRemoveAccount = controller::removeAccount,
            onAddAccount = { onPush(Route.AddAccount()) }
        )

        is Route.AddAccount -> AddAccountScreen(
            metrics = metrics,
            initialProviderId = route.providerId,
            oauthDeviceSession = state.oauthDeviceSession,
            oauthRemainingSec = state.oauthRemainingSec,
            oauthError = state.oauthError,
            onPickProvider = { id -> onPush(Route.AddAccount(providerId = id)) },
            onTestAndSave = controller::testAndSaveAccount,
            onStartDeviceCodeOAuth = controller::startDeviceCodeOAuth,
            onStartPkceOAuth = controller::startPkceOAuth,
            onCancelOAuth = controller::cancelOAuth,
            onSaved = { onReplaceAll(Route.Inbox) }
        )

        Route.Settings -> SettingsScreen(
            metrics = metrics,
            settings = state.settings,
            onSelectLanguage = controller::setLanguage,
            onSelectSyncInterval = controller::setSyncInterval,
            onToggleNotifications = controller::setNotificationsEnabled,
            onSelectFontScale = controller::setFontScale,
            onOpenAccentColor = { onPush(Route.AccentColor) },
            onManageAccounts = { onPush(Route.Accounts) },
            onOpenStorage = { onPush(Route.Storage) },
            onOpenAbout = { onPush(Route.About) }
        )

        Route.Storage -> StorageScreen(
            metrics = metrics,
            stats = state.storageStats,
            isCleaning = state.isCleaningStorage,
            onRefresh = controller::refreshStorageStats,
            onClean = controller::cleanStorage
        )

        Route.AccentColor -> AccentColorScreen(
            metrics = metrics,
            currentMode = state.settings.accentMode,
            customHex = state.settings.customAccentHex,
            onSelectMode = controller::setAccentMode,
            onSelectCustomHex = controller::setCustomAccentHex
        )

        Route.About -> AboutScreen(
            metrics = metrics,
            onOpenLicenses = { onPush(Route.OpenSourceLicenses) },
            onOpenTerms = { onPush(Route.StarterTerms(standalone = true)) },
            onOpenGuide = { onPush(Route.StarterGuide(standalone = true)) }
        )

        Route.OpenSourceLicenses -> OpenSourceLicensesScreen(metrics = metrics)
    }
}

private fun replyRoute(msg: MailMessage, replyAll: Boolean, selfEmail: String): Route.Compose {
    val subject = if (msg.subject.startsWith("Re:", ignoreCase = true)) msg.subject else "Re: ${msg.subject}"
    val to = msg.fromEmail
    val cc = if (replyAll) {
        (msg.toAddresses.split(',') + msg.ccAddresses.split(','))
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.contains(selfEmail, ignoreCase = true) && !it.contains(to, ignoreCase = true) }
            .distinct()
            .joinToString(", ")
    } else ""
    return Route.Compose(
        initialTo = to,
        initialCc = cc,
        initialSubject = subject,
        inReplyTo = msg.messageIdHeader,
        isReply = true
    )
}

private fun forwardRoute(msg: MailMessage): Route.Compose {
    val subject = if (msg.subject.startsWith("Fwd:", ignoreCase = true)) msg.subject else "Fwd: ${msg.subject}"
    val quoted = "\n\n--- Forwarded ---\nFrom: ${msg.fromName} <${msg.fromEmail}>\nSubject: ${msg.subject}\n\n${msg.textBody}"
    return Route.Compose(
        initialSubject = subject,
        initialBody = quoted
    )
}
