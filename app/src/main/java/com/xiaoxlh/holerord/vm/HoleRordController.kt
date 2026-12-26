package com.xiaoxlh.holerord.vm

import android.content.Context
import android.net.Uri
import com.xiaoxlh.holerord.data.MailRepository
import com.xiaoxlh.holerord.data.model.AccentMode
import com.xiaoxlh.holerord.data.model.AppSettings
import com.xiaoxlh.holerord.data.model.DraftMessage
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailAttachment
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.model.OutgoingAttachment
import com.xiaoxlh.holerord.data.model.StorageCleanAction
import com.xiaoxlh.holerord.data.model.StorageStats
import com.xiaoxlh.holerord.data.remote.DeviceCodeSession
import com.xiaoxlh.holerord.data.remote.OAuthProviderConfig
import com.xiaoxlh.holerord.data.remote.PkceSession
import com.xiaoxlh.holerord.sync.SyncScheduler
import com.xiaoxlh.holerord.ui.i18n.AppLanguage
import com.xiaoxlh.holerord.ui.i18n.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class HoleRordUiState(
    val isReady: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val accounts: List<MailAccount> = emptyList(),
    val activeAccount: MailAccount? = null,
    val folders: List<MailFolder> = emptyList(),
    val activeFolder: MailFolder? = null,
    val messages: List<MailMessage> = emptyList(),
    val drafts: List<DraftMessage> = emptyList(),
    val isSyncing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val canLoadMore: Boolean = true,
    val readerMessage: MailMessage? = null,
    val readerAttachments: List<MailAttachment> = emptyList(),
    val isLoadingReader: Boolean = false,
    val searchResults: List<MailMessage> = emptyList(),
    val isSearching: Boolean = false,
    val oauthDeviceSession: DeviceCodeSession? = null,
    val oauthRemainingSec: Int = 0,
    val oauthError: String? = null,
    val storageStats: StorageStats? = null,
    val isCleaningStorage: Boolean = false,
    val statusNotice: String? = null,
    val errorBanner: String? = null
)

class HoleRordController(
    private val appContext: Context,
    private val repository: MailRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _uiState = MutableStateFlow(HoleRordUiState(settings = repository.settings.value))
    val uiState: StateFlow<HoleRordUiState> = _uiState.asStateFlow()

    private var oauthPollJob: Job? = null
    private var activePkceSession: PkceSession? = null
    private var activePkceAccount: MailAccount? = null
    private var activePkceOnSuccess: (() -> Unit)? = null
    private var activePkceOnError: ((String) -> Unit)? = null

    init {
        scope.launch {
            repository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        refreshAllFromLocal(autoSyncRemote = true)
    }

    fun clearBanner() {
        _uiState.update { it.copy(errorBanner = null, statusNotice = null) }
    }

    private fun formatFriendlyError(err: Throwable): String {
        val base = err.localizedMessage ?: err.javaClass.simpleName
        val isNetError = err is UnknownHostException ||
            err is SocketTimeoutException ||
            err is ConnectException ||
            err is SocketException ||
            err.cause is UnknownHostException ||
            err.cause is SocketTimeoutException ||
            err.cause is ConnectException
        return if (isNetError) {
            base + stringsFor(_uiState.value.settings.language).networkSleepTip
        } else {
            base
        }
    }

    fun setLanguage(language: AppLanguage) {
        repository.updateSettings { it.copy(language = language, hasChosenLanguage = true) }
    }

    fun acceptTerms() {
        repository.updateSettings { it.copy(hasAcceptedTerms = true) }
    }

    fun setSyncInterval(minutes: Int) {
        repository.updateSettings { it.copy(syncIntervalMinutes = minutes) }
        SyncScheduler.schedule(appContext, minutes)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(notificationsEnabled = enabled) }
    }

    fun setFontScale(scale: Float) {
        repository.updateSettings { it.copy(fontScale = scale) }
    }

    fun setAccentMode(mode: AccentMode) {
        repository.updateSettings { it.copy(accentMode = mode) }
    }

    fun setCustomAccentHex(hex: String) {
        val normalized = "#" + hex.trim().removePrefix("#").uppercase()
        repository.updateSettings { it.copy(accentMode = AccentMode.CUSTOM, customAccentHex = normalized) }
    }

    fun refreshAllFromLocal(autoSyncRemote: Boolean = false) {
        scope.launch {
            val accounts = repository.getAccounts()
            val currentId = _uiState.value.activeAccount?.id
            val active = accounts.firstOrNull { it.id == currentId } ?: accounts.firstOrNull()
            if (active == null) {
                _uiState.update {
                    it.copy(
                        isReady = true,
                        accounts = emptyList(),
                        activeAccount = null,
                        folders = emptyList(),
                        activeFolder = null,
                        messages = emptyList(),
                        drafts = emptyList()
                    )
                }
                return@launch
            }
            loadAccountState(accounts, active, preferredFolderRemote = _uiState.value.activeFolder?.remoteName)
            if (autoSyncRemote && !active.isDemo) {
                syncActiveFolder()
            }
        }
    }

    private suspend fun loadAccountState(
        accounts: List<MailAccount>,
        account: MailAccount,
        preferredFolderRemote: String? = null
    ) {
        val rawFolders = repository.getFolders(account.id)
        val folders = buildList {
            addAll(rawFolders)
            if (none { it.role == FolderRole.STARRED }) {
                add(
                    1.coerceAtMost(size),
                    MailFolder(
                        accountId = account.id,
                        remoteName = VIRTUAL_STARRED,
                        displayName = "Starred",
                        role = FolderRole.STARRED
                    )
                )
            }
            if (none { it.role == FolderRole.DRAFTS }) {
                add(
                    MailFolder(
                        accountId = account.id,
                        remoteName = VIRTUAL_DRAFTS,
                        displayName = "Drafts",
                        role = FolderRole.DRAFTS
                    )
                )
            }
        }
        val activeFolder = folders.firstOrNull { it.remoteName == preferredFolderRemote }
            ?: folders.firstOrNull { it.role == FolderRole.INBOX }
            ?: folders.firstOrNull()

        val drafts = repository.getDrafts(account.id)
        val messages = if (activeFolder != null && activeFolder.role != FolderRole.DRAFTS) {
            repository.getMessages(account.id, activeFolder.remoteName, activeFolder.role)
        } else {
            emptyList()
        }

        _uiState.update {
            it.copy(
                isReady = true,
                accounts = accounts,
                activeAccount = account,
                folders = folders,
                activeFolder = activeFolder,
                messages = messages,
                drafts = drafts
            )
        }
    }

    fun selectAccount(account: MailAccount) {
        scope.launch {
            val accounts = repository.getAccounts()
            loadAccountState(accounts, account, preferredFolderRemote = null)
            if (!account.isDemo) {
                syncActiveFolder()
            }
        }
    }

    fun selectFolder(folder: MailFolder) {
        scope.launch {
            val account = _uiState.value.activeAccount ?: return@launch
            val drafts = repository.getDrafts(account.id)
            val messages = if (folder.role == FolderRole.DRAFTS) {
                emptyList()
            } else {
                repository.getMessages(account.id, folder.remoteName, folder.role)
            }
            _uiState.update {
                it.copy(
                    activeFolder = folder,
                    messages = messages,
                    drafts = drafts,
                    canLoadMore = !account.isDemo && folder.role != FolderRole.STARRED && folder.role != FolderRole.DRAFTS,
                    errorBanner = null
                )
            }
            if (!account.isDemo && folder.role != FolderRole.STARRED && folder.role != FolderRole.DRAFTS) {
                syncActiveFolder()
            }
        }
    }

    fun markAllRead() {
        val account = _uiState.value.activeAccount ?: return
        val folder = _uiState.value.activeFolder ?: return
        if (folder.role == FolderRole.STARRED || folder.role == FolderRole.DRAFTS) return
        scope.launch {
            runCatching {
                repository.markAllRead(account, folder.remoteName)
            }.onFailure { err ->
                _uiState.update { it.copy(errorBanner = formatFriendlyError(err)) }
            }
            refreshMessagesQuietly()
        }
    }

    fun loadMoreMessages() {
        val account = _uiState.value.activeAccount ?: return
        val folder = _uiState.value.activeFolder ?: return
        if (account.isDemo || folder.role == FolderRole.STARRED || folder.role == FolderRole.DRAFTS) return
        if (_uiState.value.isLoadingMore || _uiState.value.isSyncing) return
        val loadedCount = _uiState.value.messages.size
        scope.launch {
            _uiState.update { it.copy(isLoadingMore = true, errorBanner = null) }
            runCatching {
                repository.loadMoreMessages(account, folder.remoteName, loadedCount)
            }.onSuccess { fetched ->
                val accounts = repository.getAccounts()
                val refreshed = accounts.firstOrNull { it.id == account.id } ?: account
                loadAccountState(accounts, refreshed, preferredFolderRemote = folder.remoteName)
                _uiState.update {
                    it.copy(isLoadingMore = false, canLoadMore = fetched >= _uiState.value.settings.maxCachedPerFolder)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoadingMore = false, errorBanner = formatFriendlyError(err)) }
            }
        }
    }

    fun syncActiveFolder() {
        val account = _uiState.value.activeAccount ?: return
        val folder = _uiState.value.activeFolder ?: return
        if (account.isDemo || folder.role == FolderRole.STARRED || folder.role == FolderRole.DRAFTS) return
        if (_uiState.value.isSyncing) return

        scope.launch {
            _uiState.update { it.copy(isSyncing = true, errorBanner = null) }
            runCatching {
                if (_uiState.value.folders.none { it.role == FolderRole.INBOX && it.id > 0L }) {
                    repository.syncFolders(account)
                }
                repository.syncFolderMessages(account, folder.remoteName)
            }.onFailure { err ->
                _uiState.update { it.copy(errorBanner = formatFriendlyError(err)) }
            }
            val accounts = repository.getAccounts()
            val refreshed = accounts.firstOrNull { it.id == account.id } ?: account
            loadAccountState(accounts, refreshed, preferredFolderRemote = folder.remoteName)
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    fun loadDemoMailbox(onDone: () -> Unit) {
        scope.launch {
            repository.updateSettings { it.copy(hasChosenLanguage = true) }
            val demo = repository.createDemoMailbox(_uiState.value.settings.language)
            val accounts = repository.getAccounts()
            loadAccountState(accounts, demo)
            onDone()
        }
    }

    fun testAndSaveAccount(
        account: MailAccount,
        password: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            runCatching {
                repository.updateSettings { it.copy(hasChosenLanguage = true) }
                repository.testAndAddAccount(account, password)
            }.onSuccess { saved ->
                val accounts = repository.getAccounts()
                loadAccountState(accounts, saved)
                onSuccess()
            }.onFailure { err ->
                onError(err.localizedMessage ?: err.javaClass.simpleName)
            }
        }
    }

    fun startDeviceCodeOAuth(
        account: MailAccount,
        config: OAuthProviderConfig,
        clientId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        oauthPollJob?.cancel()
        oauthPollJob = scope.launch {
            _uiState.update { it.copy(oauthError = null) }
            val session = runCatching {
                repository.oauth2Manager.startDeviceCodeFlow(config, clientId)
            }.getOrElse { err ->
                val msg = err.localizedMessage ?: err.javaClass.simpleName
                onError(msg)
                return@launch
            }
            _uiState.update {
                it.copy(
                    oauthDeviceSession = session,
                    oauthRemainingSec = session.expiresInSec,
                    oauthError = null
                )
            }
            runCatching {
                val bundle = repository.oauth2Manager.pollDeviceCodeToken(session) { remaining ->
                    _uiState.update { it.copy(oauthRemainingSec = remaining) }
                }
                repository.updateSettings { it.copy(hasChosenLanguage = true) }
                repository.testAndAddOAuthAccount(account, bundle)
            }.onSuccess { saved ->
                _uiState.update { it.copy(oauthDeviceSession = null, oauthError = null) }
                val accounts = repository.getAccounts()
                loadAccountState(accounts, saved)
                onSuccess()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: err.javaClass.simpleName
                _uiState.update { it.copy(oauthError = msg) }
                onError(msg)
            }
        }
    }

    fun cancelOAuth() {
        oauthPollJob?.cancel()
        oauthPollJob = null
        activePkceSession = null
        activePkceAccount = null
        _uiState.update { it.copy(oauthDeviceSession = null, oauthError = null) }
    }

    fun startPkceOAuth(
        account: MailAccount,
        config: OAuthProviderConfig,
        clientId: String,
        onOpenUrl: (String) -> Unit,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        runCatching {
            val session = repository.oauth2Manager.createPkceSession(config, clientId, account.email)
            activePkceSession = session
            activePkceAccount = account
            activePkceOnSuccess = onSuccess
            activePkceOnError = onError
            onOpenUrl(session.authorizeUrl)
        }.onFailure { err ->
            onError(err.localizedMessage ?: err.javaClass.simpleName)
        }
    }

    fun handleOAuthRedirectUri(uri: Uri) {
        val session = activePkceSession ?: return
        val account = activePkceAccount ?: return
        val onSuccess = activePkceOnSuccess
        val onError = activePkceOnError
        activePkceSession = null
        activePkceAccount = null
        activePkceOnSuccess = null
        activePkceOnError = null

        val err = uri.getQueryParameter("error")
        if (!err.isNullOrBlank()) {
            onError?.invoke(uri.getQueryParameter("error_description") ?: err)
            return
        }
        val stateParam = uri.getQueryParameter("state")
        val code = uri.getQueryParameter("code")
        if (stateParam != session.state || code.isNullOrBlank()) {
            onError?.invoke("Invalid OAuth2 callback state or missing authorization code.")
            return
        }
        scope.launch {
            runCatching {
                val bundle = repository.oauth2Manager.exchangePkceCode(session, code)
                repository.updateSettings { it.copy(hasChosenLanguage = true) }
                repository.testAndAddOAuthAccount(account, bundle)
            }.onSuccess { saved ->
                val accounts = repository.getAccounts()
                loadAccountState(accounts, saved)
                onSuccess?.invoke()
            }.onFailure { e ->
                onError?.invoke(e.localizedMessage ?: e.javaClass.simpleName)
            }
        }
    }

    fun setDefaultAccount(accountId: Long) {
        scope.launch {
            repository.setDefaultAccount(accountId)
            refreshAllFromLocal(autoSyncRemote = false)
        }
    }

    fun removeAccount(accountId: Long) {
        scope.launch {
            repository.removeAccount(accountId)
            refreshAllFromLocal(autoSyncRemote = false)
        }
    }

    fun openMessageFromNotification(accountId: Long, messageId: Long) {
        scope.launch {
            val accounts = repository.getAccounts()
            if (accountId > 0L && _uiState.value.activeAccount?.id != accountId) {
                val targetAccount = accounts.firstOrNull { it.id == accountId }
                if (targetAccount != null) {
                    loadAccountState(accounts, targetAccount, preferredFolderRemote = null)
                }
            }
            openMessageInternal(messageId)
        }
    }

    fun openMessage(messageId: Long) {
        scope.launch { openMessageInternal(messageId) }
    }

    private suspend fun openMessageInternal(messageId: Long) {
        val cached = repository.getMessage(messageId) ?: return
        val account = _uiState.value.accounts.firstOrNull { it.id == cached.accountId }
            ?: repository.getAccounts().firstOrNull { it.id == cached.accountId }
            ?: return

        _uiState.update {
            it.copy(
                readerMessage = cached,
                readerAttachments = repository.getAttachments(messageId),
                isLoadingReader = !cached.isBodyLoaded && !account.isDemo,
                errorBanner = null
            )
        }

        runCatching {
            repository.loadFullMessage(account, cached)
        }.onSuccess { (full, attachments) ->
            _uiState.update {
                it.copy(
                    readerMessage = full,
                    readerAttachments = attachments,
                    isLoadingReader = false
                )
            }
            refreshMessagesQuietly()
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isLoadingReader = false,
                    errorBanner = formatFriendlyError(err)
                )
            }
        }
    }

    fun toggleStar(message: MailMessage) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            val newVal = !message.isStarred
            repository.setStarred(account, message, newVal)
            if (_uiState.value.readerMessage?.id == message.id) {
                _uiState.update { it.copy(readerMessage = it.readerMessage?.copy(isStarred = newVal)) }
            }
            refreshMessagesQuietly()
        }
    }

    fun toggleRead(message: MailMessage) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            val newVal = !message.isRead
            repository.setRead(account, message, newVal)
            if (_uiState.value.readerMessage?.id == message.id) {
                _uiState.update { it.copy(readerMessage = it.readerMessage?.copy(isRead = newVal)) }
            }
            refreshMessagesQuietly()
        }
    }

    fun archiveMessage(message: MailMessage, onDone: () -> Unit) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            runCatching { repository.archiveMessage(account, message) }
                .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            refreshMessagesQuietly()
            onDone()
        }
    }

    fun deleteMessage(message: MailMessage, onDone: () -> Unit) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            runCatching { repository.deleteMessage(account, message) }
                .onFailure { err -> _uiState.update { it.copy(errorBanner = err.localizedMessage) } }
            refreshMessagesQuietly()
            onDone()
        }
    }

    fun downloadAttachment(
        message: MailMessage,
        attachment: MailAttachment,
        onReady: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            runCatching { repository.downloadAttachment(account, message, attachment) }
                .onSuccess(onReady)
                .onFailure { err -> onError(err.localizedMessage ?: err.javaClass.simpleName) }
        }
    }

    fun sendEmail(
        to: String,
        cc: String,
        subject: String,
        body: String,
        htmlBody: String?,
        attachments: List<OutgoingAttachment>,
        inReplyTo: String,
        draftId: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            runCatching {
                repository.sendEmail(account, to, cc, subject, body, htmlBody, attachments, inReplyTo, draftId)
            }.onSuccess {
                refreshMessagesQuietly()
                onSuccess()
            }.onFailure { err ->
                onError(formatFriendlyError(err))
            }
        }
    }

    fun saveDraft(
        to: String,
        cc: String,
        subject: String,
        body: String,
        inReplyTo: String,
        draftId: Long,
        onSaved: (Long) -> Unit
    ) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            val savedId = repository.saveDraft(
                DraftMessage(
                    id = draftId,
                    accountId = account.id,
                    toAddresses = to,
                    ccAddresses = cc,
                    subject = subject,
                    body = body,
                    inReplyTo = inReplyTo
                )
            )
            refreshMessagesQuietly()
            onSaved(savedId)
        }
    }

    fun deleteDraft(draftId: Long) {
        scope.launch {
            repository.deleteDraft(draftId)
            refreshMessagesQuietly()
        }
    }

    fun searchLocal(query: String) {
        val account = _uiState.value.activeAccount ?: return
        scope.launch {
            val results = repository.searchLocal(account.id, query)
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun searchServer(query: String) {
        val account = _uiState.value.activeAccount ?: return
        val folder = _uiState.value.activeFolder?.remoteName?.takeIf {
            it != VIRTUAL_STARRED && it != VIRTUAL_DRAFTS
        } ?: "INBOX"
        scope.launch {
            _uiState.update { it.copy(isSearching = true, errorBanner = null) }
            runCatching {
                repository.searchServer(account, folder, query)
            }.onSuccess { results ->
                _uiState.update { it.copy(searchResults = results, isSearching = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isSearching = false, errorBanner = formatFriendlyError(err))
                }
            }
        }
    }

    fun refreshStorageStats() {
        scope.launch {
            val stats = runCatching { repository.getStorageStats() }.getOrNull()
            if (stats != null) {
                _uiState.update { it.copy(storageStats = stats) }
            }
        }
    }

    fun cleanStorage(action: StorageCleanAction, onDone: () -> Unit) {
        if (_uiState.value.isCleaningStorage) return
        scope.launch {
            _uiState.update { it.copy(isCleaningStorage = true) }
            runCatching { repository.cleanStorage(action) }
            refreshAllFromLocal(autoSyncRemote = false)
            val stats = runCatching { repository.getStorageStats() }.getOrNull()
            _uiState.update { it.copy(storageStats = stats ?: it.storageStats, isCleaningStorage = false) }
            onDone()
        }
    }

    private suspend fun refreshMessagesQuietly() {
        val account = _uiState.value.activeAccount ?: return
        val accounts = repository.getAccounts()
        loadAccountState(accounts, account, preferredFolderRemote = _uiState.value.activeFolder?.remoteName)
    }

    companion object {
        const val VIRTUAL_STARRED = "__holerord_starred__"
        const val VIRTUAL_DRAFTS = "__holerord_drafts__"
    }
}
