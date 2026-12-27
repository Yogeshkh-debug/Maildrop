package com.example.ui.state

import android.app.Application
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.MaildropApp
import com.example.data.SyncResult
import com.example.data.local.AppPreferences
import com.example.data.local.EmailMessageEntity
import com.example.data.local.GmailAliasEntity
import com.example.data.local.TempAccountEntity
import com.example.data.remote.TempMailConfigHolder
import com.example.domain.AppUpdateInfo
import com.example.domain.GmailAliasGenerator
import android.util.Base64
import com.example.notifications.InboxSyncWorker
import com.example.notifications.NotificationHelper
import com.example.ui.components.island.IslandAlertEvent
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MaildropViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MaildropApp
    private val repository = app.container.mailRepository
    private val preferencesRepo = app.container.preferencesRepository
    private val updateRepo = app.container.appUpdateRepository

    val preferences: StateFlow<AppPreferences> = preferencesRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppPreferences()
        )

    private val _preferencesLoaded = MutableStateFlow(false)
    val preferencesLoaded: StateFlow<Boolean> = _preferencesLoaded.asStateFlow()

    val accounts: StateFlow<List<TempAccountEntity>> = repository.accountsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val activeAccount: StateFlow<TempAccountEntity?> = repository.activeAccountFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val activeMessages: StateFlow<List<EmailMessageEntity>> = activeAccount
        .flatMapLatest { acc ->
            if (acc == null) flowOf(emptyList()) else repository.observeMessages(acc.id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val unreadCountsByAccount: StateFlow<Map<String, Int>> = repository.unreadCountsFlow
        .map { tuples -> tuples.associate { it.accountId to it.count } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val totalCachedMessages: StateFlow<Int> = repository.totalCachedMessagesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val savedAliases: StateFlow<List<GmailAliasEntity>> = repository.aliasesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isCreatingAccount = MutableStateFlow(false)
    val isCreatingAccount: StateFlow<Boolean> = _isCreatingAccount.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _availableDomains = MutableStateFlow<List<String>>(emptyList())
    val availableDomains: StateFlow<List<String>> = _availableDomains.asStateFlow()

    private val _isTestingMailTm = MutableStateFlow(false)
    val isTestingMailTm: StateFlow<Boolean> = _isTestingMailTm.asStateFlow()

    private val _mailTmError = MutableStateFlow<String?>(null)
    val mailTmError: StateFlow<String?> = _mailTmError.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow<Long?>(null)
    val lastSyncMillis: StateFlow<Long?> = _lastSyncMillis.asStateFlow()

    private val _qrAddress = MutableStateFlow<String?>(null)
    val qrAddress: StateFlow<String?> = _qrAddress.asStateFlow()

    private val _openSupportPageTrigger = MutableStateFlow(0)
    val openSupportPageTrigger: StateFlow<Int> = _openSupportPageTrigger.asStateFlow()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdates = MutableStateFlow(false)
    val isCheckingUpdates: StateFlow<Boolean> = _isCheckingUpdates.asStateFlow()

    private val _islandAlert = MutableStateFlow<IslandAlertEvent?>(null)
    val islandAlert: StateFlow<IslandAlertEvent?> = _islandAlert.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var pollingJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepo.preferencesFlow.collect { pref ->
                TempMailConfigHolder.customBaseUrl = pref.effectiveBaseUrl
                TempMailConfigHolder.customApiKey = pref.customApiKey
                if (!_preferencesLoaded.value) {
                    _preferencesLoaded.value = true
                    loadDomains()
                    checkForAppUpdate(manual = false)
                }
            }
        }
    }

    fun observeMessage(messageId: String): StateFlow<EmailMessageEntity?> =
        repository.observeMessage(messageId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

    fun startForegroundPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val account = repository.getActiveAccount()
                if (account != null) {
                    syncActiveInbox(silent = true)
                }
                val intervalSec = preferences.value.pollIntervalSeconds.coerceIn(5, 60)
                delay(intervalSec * 1000L)
            }
        }
    }

    fun stopForegroundPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun loadDomains(showToast: Boolean = false) {
        if (_isTestingMailTm.value) return
        viewModelScope.launch {
            _isTestingMailTm.value = true
            _mailTmError.value = null
            repository.fetchAvailableDomains()
                .onSuccess { domains ->
                    _availableDomains.value = domains
                    _isOffline.value = false
                    if (showToast) {
                        _toastEvents.emit("Temp mail ready • ${domains.size} domain${if (domains.size == 1) "" else "s"} active")
                    }
                }
                .onFailure { err ->
                    val msg = err.message ?: "Could not reach Mail.tm"
                    _mailTmError.value = msg
                    if (showToast) {
                        _toastEvents.emit(msg)
                    }
                }
            _isTestingMailTm.value = false
        }
    }

    fun createNewInbox(
        customUsername: String? = null,
        preferredDomain: String? = null,
        label: String = "",
        expiryHoursOverride: Int? = null,
        usernamePrefix: String? = null,
        onCreated: ((TempAccountEntity) -> Unit)? = null
    ) {
        if (_isCreatingAccount.value) return
        viewModelScope.launch {
            _isCreatingAccount.value = true
            _statusMessage.value = null
            val expiry = expiryHoursOverride ?: preferences.value.defaultExpiryHours
            repository.createTempAccount(
                customUsername = customUsername,
                preferredDomain = preferredDomain,
                label = label,
                expiryHours = expiry,
                usernamePrefix = usernamePrefix
            ).onSuccess { account ->
                _isOffline.value = false
                _lastSyncMillis.value = System.currentTimeMillis()
                _islandAlert.value = IslandAlertEvent(
                    id = System.nanoTime(),
                    title = "Inbox Ready",
                    subtitle = account.address
                )
                _toastEvents.emit("Created ${account.address}")
                onCreated?.invoke(account)
            }.onFailure { err ->
                val message = err.message ?: "Could not create disposable inbox."
                _statusMessage.value = message
                _toastEvents.emit(message)
            }
            _isCreatingAccount.value = false
        }
    }

    fun syncActiveInbox(silent: Boolean = false) {
        viewModelScope.launch {
            val account = repository.getActiveAccount() ?: return@launch
            if (!silent) _isRefreshing.value = true
            when (val result = repository.syncAccount(account)) {
                is SyncResult.Success -> {
                    _isOffline.value = false
                    _statusMessage.value = null
                    _lastSyncMillis.value = System.currentTimeMillis()
                    if (result.newMessages.isNotEmpty()) {
                        val newest = result.newMessages.first()
                        val msg = if (result.newMessages.size == 1) {
                            "New email from ${newest.senderName}"
                        } else {
                            "${result.newMessages.size} new emails arrived"
                        }
                        _islandAlert.value = IslandAlertEvent(
                            id = System.nanoTime(),
                            title = newest.senderName.ifBlank { "New Mail" },
                            subtitle = newest.subject,
                            otpCode = newest.extractedOtp
                        )
                        _toastEvents.emit(msg)
                        if (preferences.value.backgroundAlertsEnabled && !silent) {
                            NotificationHelper.showNewEmailNotification(app, newest, account.address)
                        }
                    }
                }
                is SyncResult.Error -> {
                    _isOffline.value = result.isOffline
                    if (!silent || !result.isOffline) {
                        _statusMessage.value = result.message
                    }
                }
            }
            if (!silent) _isRefreshing.value = false
        }
    }

    fun switchAccount(accountId: String) {
        viewModelScope.launch {
            repository.switchActiveAccount(accountId)
            syncActiveInbox(silent = false)
        }
    }

    fun updateAccountLabel(accountId: String, label: String) {
        viewModelScope.launch {
            repository.updateAccountLabel(accountId, label)
            _toastEvents.emit("Mailbox label saved")
        }
    }

    fun updateAccountExpiry(accountId: String, expiryHours: Int) {
        viewModelScope.launch {
            repository.updateAccountExpiry(accountId, expiryHours)
            val msg = if (expiryHours <= 0) "Saved permanently for future logins"
            else "Retention updated"
            _toastEvents.emit(msg)
        }
    }

    fun toggleAccountSaved(accountId: String, save: Boolean) {
        viewModelScope.launch {
            repository.setAccountSaved(accountId, save)
            _islandAlert.value = IslandAlertEvent(
                id = System.nanoTime(),
                title = if (save) "Saved" else "Unsaved",
                subtitle = if (save) "Bookmarked for later" else "Removed from Saved"
            )
            _toastEvents.emit(
                if (save) "Saved temp mail for later access"
                else "Removed from Saved list"
            )
        }
    }

    fun dismissIslandAlert() {
        _islandAlert.value = null
    }

    /**
     * Decodes the Base64-encoded developer UPI ID strictly on demand when the Donate button
     * is clicked so plaintext UPI data is never held in static UI trees or logs.
     */
    fun decodeUpiIdOnDonate(): String {
        val raw = BuildConfig.DEVELOPER_UPI_ID_B64.trim().trim('"', '\'')
        if (raw.contains('@') && !raw.contains('\n')) {
            return raw.replace(" ", "")
        }
        val compact = raw.filterNot { it.isWhitespace() }
        val decoded = runCatching {
            String(Base64.decode(compact, Base64.DEFAULT), Charsets.UTF_8).trim().trim('"', '\'')
        }.getOrNull() ?: runCatching {
            String(Base64.decode(compact, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8).trim().trim('"', '\'')
        }.getOrNull()
        return if (!decoded.isNullOrBlank()) decoded else "[PASTE_YOUR_UPI_ID_HERE]"
    }

    fun markSupportPromptShown() {
        viewModelScope.launch {
            preferencesRepo.setSupportPromptShown(true)
        }
    }

    fun triggerOpenSupportPage() {
        viewModelScope.launch {
            preferencesRepo.setSupportPromptShown(true)
            _openSupportPageTrigger.value += 1
        }
    }

    private var lastUpdateCheckMillis = 0L

    fun checkForAppUpdateOnResume() {
        val now = System.currentTimeMillis()
        if (now - lastUpdateCheckMillis >= 180_000L) {
            checkForAppUpdate(manual = false)
        }
    }

    fun checkForAppUpdate(manual: Boolean = false) {
        if (_isCheckingUpdates.value) return
        viewModelScope.launch {
            _isCheckingUpdates.value = true
            lastUpdateCheckMillis = System.currentTimeMillis()
            updateRepo.checkForUpdate()
                .onSuccess { info ->
                    _availableUpdate.value = info
                    if (info == null) {
                        if (manual) {
                            _toastEvents.emit("You're on the latest version (v${BuildConfig.VERSION_NAME})")
                        }
                    } else {
                        val prefsSnap = preferencesRepo.getSnapshot()
                        if (manual) {
                            // Allow reopening the dialog even if previously dismissed when user manually checks
                            preferencesRepo.setDismissedUpdateKey("")
                            _toastEvents.emit("Update available: ${info.versionLabel}")
                        }
                        if (prefsSnap.notifiedUpdateKey != info.updateKey || manual) {
                            _islandAlert.value = IslandAlertEvent(
                                id = System.nanoTime(),
                                title = "Update ${info.versionLabel}",
                                subtitle = "Tap to view release"
                            )
                        }
                        if (prefsSnap.backgroundAlertsEnabled &&
                            prefsSnap.notifiedUpdateKey != info.updateKey &&
                            NotificationHelper.showUpdateAvailableNotification(app, info)
                        ) {
                            preferencesRepo.setNotifiedUpdateKey(info.updateKey)
                        }
                    }
                }
                .onFailure {
                    if (manual) {
                        _toastEvents.emit("Could not check for updates right now")
                    }
                }
            _isCheckingUpdates.value = false
        }
    }

    fun dismissUpdatePrompt(updateKey: String) {
        viewModelScope.launch {
            preferencesRepo.setDismissedUpdateKey(updateKey)
        }
    }

    fun openUpdateDownload(update: AppUpdateInfo) {
        val candidate = update.releaseUrl.trim()
        val isSafeGitHubUrl = candidate.startsWith("https://github.com/Yogeshkh-debug/Maildrop/", ignoreCase = true) ||
            candidate.startsWith("https://objects.githubusercontent.com/", ignoreCase = true)
        if (!isSafeGitHubUrl) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(candidate)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { app.startActivity(intent) }.isFailure) {
            _toastEvents.tryEmit("No browser found to open release page")
        }
    }

    fun copyUpiId(upiId: String) {
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("UPI ID", upiId).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)
        _toastEvents.tryEmit("Copied!")
    }

    /**
     * Launches Android's OS app chooser when UPI apps (Google Pay, PhonePe, Paytm, BHIM) are installed.
     * Returns true if the chooser launched, or false when the device/emulator has zero UPI apps installed.
     */
    fun openUpiAppChooser(upiId: String, amountInr: Double?, forceChooser: Boolean = false): Boolean {
        val cleanUpi = upiId.trim()
        if (cleanUpi.isBlank() || cleanUpi == "[PASTE_YOUR_UPI_ID_HERE]") {
            _toastEvents.tryEmit("Developer UPI ID is not configured yet")
            return false
        }
        val upiUri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", cleanUpi)
            .appendQueryParameter("pn", "Developer")
            .appendQueryParameter("tn", "Support Maildrop")
            .apply {
                if (amountInr != null && amountInr >= 1.0) {
                    appendQueryParameter("am", String.format(java.util.Locale.US, "%.2f", amountInr))
                }
            }
            .appendQueryParameter("cu", "INR")
            .build()

        val upiIntent = Intent(Intent.ACTION_VIEW, upiUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val handlers = runCatching {
            app.packageManager.queryIntentActivities(upiIntent, 0)
        }.getOrDefault(emptyList())

        if (handlers.isNotEmpty() || forceChooser) {
            val chooser = Intent.createChooser(upiIntent, "Pay with UPI").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching { app.startActivity(chooser) }.isSuccess
        }
        return false
    }

    fun burnInbox(accountId: String) {
        viewModelScope.launch {
            repository.deleteAccount(accountId)
            _islandAlert.value = IslandAlertEvent(
                id = System.nanoTime(),
                title = "Inbox Burned",
                subtitle = "Temporary address destroyed",
                isWarning = true
            )
            _toastEvents.emit("Inbox burned & destroyed")
        }
    }

    fun deleteAccount(accountId: String) {
        viewModelScope.launch {
            repository.deleteAccount(accountId)
            _toastEvents.emit("Address deleted")
        }
    }

    fun openMessage(messageId: String) {
        viewModelScope.launch {
            repository.markMessageRead(messageId)
            repository.ensureMessageBodyLoaded(messageId)
        }
    }

    fun deleteMessage(messageId: String, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            repository.deleteMessage(messageId)
            _toastEvents.emit("Message deleted")
            onDone?.invoke()
        }
    }

    fun copyToClipboard(text: String, label: String = "Maildrop") {
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        _islandAlert.value = IslandAlertEvent(
            id = System.nanoTime(),
            title = "Copied",
            subtitle = label
        )
        _toastEvents.tryEmit("Copied $text")
    }

    fun copyOtp(code: String) {
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Verification code", code).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)
        _islandAlert.value = IslandAlertEvent(
            id = System.nanoTime(),
            title = "Code Copied",
            subtitle = "Clipboard protected",
            otpCode = code
        )
        _toastEvents.tryEmit("Verification code copied")
    }

    fun shareText(text: String, title: String = "Share email address") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(chooser) }
    }

    fun showQrFor(address: String) {
        _qrAddress.value = address
    }

    fun dismissQr() {
        _qrAddress.value = null
    }

    fun saveBaseGmail(email: String) {
        viewModelScope.launch {
            val normalized = if (GmailAliasGenerator.isValidGmail(email)) {
                GmailAliasGenerator.normalizeBaseGmail(email)
            } else {
                email.trim().lowercase()
            }
            preferencesRepo.setSavedBaseGmail(normalized)
        }
    }

    fun saveGmailAlias(
        baseGmail: String,
        aliasAddress: String,
        aliasType: String,
        siteTag: String,
        notes: String = ""
    ) {
        viewModelScope.launch {
            preferencesRepo.setSavedBaseGmail(GmailAliasGenerator.normalizeBaseGmail(baseGmail))
            repository.saveGmailAlias(baseGmail, aliasAddress, aliasType, siteTag, notes)
            _toastEvents.emit("Alias saved to your vault")
        }
    }

    fun toggleAliasFavorite(alias: GmailAliasEntity) {
        viewModelScope.launch {
            repository.toggleAliasFavorite(alias.id, !alias.isFavorite)
        }
    }

    fun updateAliasDetails(id: Long, siteTag: String, notes: String) {
        viewModelScope.launch {
            repository.updateAliasDetails(id, siteTag, notes)
            _toastEvents.emit("Alias notes updated")
        }
    }

    fun deleteAlias(id: Long) {
        viewModelScope.launch {
            repository.deleteAlias(id)
            _toastEvents.emit("Alias removed")
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { preferencesRepo.setTheme(theme) }
    }

    fun setPollIntervalSeconds(seconds: Int) {
        viewModelScope.launch {
            preferencesRepo.setPollIntervalSeconds(seconds)
            stopForegroundPolling()
            startForegroundPolling()
        }
    }

    fun setBackgroundAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setBackgroundAlertsEnabled(enabled)
            if (enabled) {
                InboxSyncWorker.schedule(app)
                _toastEvents.emit("Background alerts enabled")
            } else {
                InboxSyncWorker.cancel(app)
                _toastEvents.emit("Background alerts paused")
            }
        }
    }

    fun setTrackerShieldEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setTrackerShieldEnabled(enabled)
        }
    }

    fun setDefaultExpiryHours(hours: Int) {
        viewModelScope.launch {
            preferencesRepo.setDefaultExpiryHours(hours)
        }
    }

    fun clearMessageCache() {
        viewModelScope.launch {
            repository.clearMessageCache()
            _toastEvents.emit("Offline message cache cleared")
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            repository.wipeAllData()
            preferencesRepo.clearAll()
            _toastEvents.emit("All local Maildrop data wiped")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepo.setOnboardingCompleted(true)
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            preferencesRepo.setOnboardingCompleted(false)
        }
    }

    fun saveCustomApiConfig(baseUrl: String, apiKey: String) {
        viewModelScope.launch {
            preferencesRepo.setCustomApiConfig(baseUrl, apiKey)
            TempMailConfigHolder.customBaseUrl = baseUrl.trim().ifBlank { AppPreferences.DEFAULT_API_BASE_URL }
                .let { if (it.endsWith("/")) it else "$it/" }
            TempMailConfigHolder.customApiKey = apiKey.trim()
            loadDomains()
            val msg = if (apiKey.isBlank() && baseUrl.isBlank()) {
                "Reset to public Mail.tm (no key required)"
            } else {
                "Temp mail API settings saved"
            }
            _toastEvents.emit(msg)
        }
    }

    fun dismissStatusMessage() {
        _statusMessage.value = null
    }
}
