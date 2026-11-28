package asia.ownbangdream.yunoseek.ui.app

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.BuildConfig
import asia.ownbangdream.yunoseek.data.apk.ApkDownloader
import asia.ownbangdream.yunoseek.data.attachment.AttachmentStorageMigrator
import asia.ownbangdream.yunoseek.data.auth.AuthProviderLaunch
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.auth.AuthSyncCoordinator
import asia.ownbangdream.yunoseek.data.auth.availableProviders
import asia.ownbangdream.yunoseek.data.auth.parseAuthCallback
import asia.ownbangdream.yunoseek.data.auth.toAuthSession
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.handoff.HandoffBootstrap
import asia.ownbangdream.yunoseek.data.handoff.HandoffSyncCoordinator
import asia.ownbangdream.yunoseek.data.notification.ScheduleNotificationScheduler
import asia.ownbangdream.yunoseek.data.notification.nextScheduleNotificationPlan
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.dto.AuthProviderDto
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateInfo
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateRepository
import asia.ownbangdream.yunoseek.data.repository.ScheduleRepository
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import asia.ownbangdream.yunoseek.data.repository.shouldShowApkUpdate
import asia.ownbangdream.yunoseek.data.repository.shouldShowManualApkUpdate
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.ui.components.UpdateCheckStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UpdateOverlayState(
    val updateInfo: ApkUpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val showUpdateStatusDialog: Boolean = false,
    val updateCheckStatus: UpdateCheckStatus = UpdateCheckStatus.IDLE,
    val downloading: Boolean = false,
    val downloadAttempt: Int = 0
)

@HiltViewModel
class AppSessionViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val apkUpdateRepository: ApkUpdateRepository,
    val apkDownloader: ApkDownloader,
    private val handoffBootstrap: HandoffBootstrap,
    private val handoffSyncCoordinator: HandoffSyncCoordinator,
    private val authApi: AuthApi,
    private val authSessionRepository: AuthSessionRepository,
    private val authSyncCoordinator: AuthSyncCoordinator,
    private val syncRepository: SyncRepository,
    private val scheduleRepository: ScheduleRepository,
    private val scheduleNotificationScheduler: ScheduleNotificationScheduler,
    private val attachmentStorageMigrator: AttachmentStorageMigrator
) : ViewModel() {

    val settings: StateFlow<Settings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val authSession: StateFlow<AuthSession?> = authSessionRepository.session
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val authError: StateFlow<String?> = authSessionRepository.lastError

    private val _authProviders = MutableStateFlow<List<AuthProviderDto>>(emptyList())
    val authProviders: StateFlow<List<AuthProviderDto>> = _authProviders.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateOverlayState())
    val updateState: StateFlow<UpdateOverlayState> = _updateState.asStateFlow()

    private val _scheduleFinished = MutableStateFlow(false)
    val scheduleFinished: StateFlow<Boolean> = _scheduleFinished.asStateFlow()

    private val _claimStatus = MutableStateFlow<String?>(null)
    val claimStatus: StateFlow<String?> = _claimStatus.asStateFlow()

    private val consumedAuthTickets = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            attachmentStorageMigrator.migrateIfNeeded()
        }
        viewModelScope.launch {
            val s = settingsRepository.settingsFlow.first()
            if (s.firstLaunch || s.handoffToken.isNullOrBlank()) {
                if (s.firstLaunch) {
                    settingsRepository.setFirstLaunch(false)
                }
                handoffBootstrap.ensureToken()
            }
        }
        viewModelScope.launch {
            refreshAuthProviders()
        }
    }

    fun syncLocale(locale: asia.ownbangdream.yunoseek.i18n.Locale) {
        I18n.setLocale(locale)
    }

    suspend fun refreshScheduleNotifications(notificationPermissionGranted: Boolean) {
        val schedule = try {
            scheduleRepository.getAnimeSchedule()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            return
        }
        val finished = schedule.isFinished()
        _scheduleFinished.value = finished
        if (!notificationPermissionGranted || finished) return

        val s = settingsRepository.settingsFlow.first()
        nextScheduleNotificationPlan(
            nowMs = System.currentTimeMillis(),
            schedule = schedule,
            profileKey = s.currentProfileKey,
            locale = s.locale
        )?.let { plan ->
            runCatching { scheduleNotificationScheduler.schedule(plan) }
        }
    }

    suspend fun syncGuestForeground(token: String) {
        handoffSyncCoordinator.syncIfReady(token)
    }

    suspend fun syncAccountForeground() {
        authSyncCoordinator.syncIfReady()
    }

    fun handleAuthCallbackUri(uri: Uri?) {
        uri ?: return
        val callback = parseAuthCallback(uri) ?: return
        if (!consumedAuthTickets.add(callback.ticket)) return

        viewModelScope.launch {
            try {
                val response = authApi.exchangeMobileTicket(callback.ticket)
                val session: AuthSession = response.toAuthSession()
                    ?: throw IllegalStateException("Authentication response is incomplete")
                authSessionRepository.save(session)
                authSessionRepository.clearError()
                authSyncCoordinator.syncIfReady()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                consumedAuthTickets.remove(callback.ticket)
                authSessionRepository.setError("登录失败，请返回设置后重试。")
            }
        }
    }

    fun buildAuthLoginUrl(providerId: String): String? =
        AuthProviderLaunch.buildLoginUrl(AuthProviderLaunch.DEFAULT_BASE_URL, providerId)

    fun refreshAuthAndRetry() {
        authSessionRepository.clearError()
        viewModelScope.launch {
            refreshAuthProviders()
            if (authSession.value != null) {
                runCatching { authApi.getMe().account }
                    .getOrNull()
                    ?.let { authSessionRepository.updateAccount(it) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching { authApi.logout() }
            authSessionRepository.clear()
            authSessionRepository.clearError()
        }
    }

    fun claimHandoff(token: String) {
        val normalized = token.trim()
        if (normalized.isBlank() || authSession.value == null) return
        viewModelScope.launch {
            _claimStatus.value = "syncing"
            try {
                syncRepository.claimHandoff(authApi, normalized)
                _claimStatus.value = "success"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                _claimStatus.value = "error:${error.message ?: "failed"}"
            }
        }
    }

    fun clearClaimStatus() {
        _claimStatus.value = null
    }

    fun markNotificationPermissionPromptShown() {
        viewModelScope.launch {
            settingsRepository.setNotificationPermissionPromptShown(true)
        }
    }

    fun runUpdateCheck(manual: Boolean, abi: String) {
        if (_updateState.value.updateCheckStatus == UpdateCheckStatus.CHECKING) return
        _updateState.value = _updateState.value.copy(
            updateCheckStatus = UpdateCheckStatus.CHECKING,
            showUpdateStatusDialog = false,
            showUpdateDialog = false,
            updateInfo = null
        )
        viewModelScope.launch {
            try {
                val info = apkUpdateRepository.checkUpdate(BuildConfig.VERSION_CODE, abi)
                val skipped = settingsRepository.settingsFlow.first().skippedApkVersionCode
                val shouldShow = if (manual) {
                    shouldShowManualApkUpdate(info)
                } else {
                    shouldShowApkUpdate(info, skipped)
                }
                if (shouldShow) {
                    _updateState.value = _updateState.value.copy(
                        updateInfo = info,
                        updateCheckStatus = UpdateCheckStatus.IDLE,
                        showUpdateDialog = true
                    )
                } else if (manual) {
                    _updateState.value = _updateState.value.copy(
                        updateCheckStatus = UpdateCheckStatus.UP_TO_DATE,
                        showUpdateStatusDialog = true
                    )
                } else {
                    _updateState.value = _updateState.value.copy(
                        updateCheckStatus = UpdateCheckStatus.IDLE
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _updateState.value = _updateState.value.copy(
                    updateCheckStatus = if (manual) UpdateCheckStatus.FAILED else UpdateCheckStatus.IDLE,
                    showUpdateStatusDialog = manual
                )
            }
        }
    }

    fun startApkDownload() {
        _updateState.value = _updateState.value.copy(
            showUpdateDialog = false,
            downloading = true,
            downloadAttempt = _updateState.value.downloadAttempt + 1
        )
    }

    fun retryApkDownload() {
        _updateState.value = _updateState.value.copy(
            downloadAttempt = _updateState.value.downloadAttempt + 1
        )
    }

    fun dismissApkDownload() {
        _updateState.value = _updateState.value.copy(downloading = false)
    }

    fun skipUpdateDialog() {
        val code = _updateState.value.updateInfo?.latestVersionCode
        if (code != null) {
            viewModelScope.launch {
                settingsRepository.setSkippedApkVersionCode(code)
            }
        }
        _updateState.value = _updateState.value.copy(showUpdateDialog = false)
    }

    fun dismissUpdateStatusDialog() {
        _updateState.value = _updateState.value.copy(
            showUpdateStatusDialog = false,
            updateCheckStatus = UpdateCheckStatus.IDLE
        )
    }

    fun apkDownloadUrl(abi: String): String = apkUpdateRepository.downloadUrl(abi)

    private suspend fun refreshAuthProviders() {
        _authProviders.value = runCatching { authApi.getConfig().availableProviders() }
            .getOrDefault(emptyList())
    }
}
