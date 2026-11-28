package asia.ownbangdream.yunoseek.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.auth.AuthProviderLaunch
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.dto.AuthProviderDto
import asia.ownbangdream.yunoseek.data.repository.ModelHealthRepository
import asia.ownbangdream.yunoseek.data.repository.ModelUsageState
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: SettingsRepository,
    private val modelHealthRepository: ModelHealthRepository? = null,
    private val authSessionRepository: AuthSessionRepository? = null,
    private val authApi: AuthApi? = null,
    private val syncRepository: SyncRepository? = null
) : ViewModel() {

    val state: StateFlow<Settings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val modelUsage: StateFlow<ModelUsageState> = modelHealthRepository?.state
        ?: MutableStateFlow(ModelUsageState())

    val authSession: StateFlow<AuthSession?> = authSessionRepository?.session
        ?.stateIn(viewModelScope, SharingStarted.Eagerly, null)
        ?: MutableStateFlow(null)

    private val _authProviders = MutableStateFlow<List<AuthProviderDto>>(emptyList())
    val authProviders: StateFlow<List<AuthProviderDto>> = _authProviders

    val authError: StateFlow<String?> = authSessionRepository?.lastError
        ?: MutableStateFlow(null)

    private val _claimStatus = MutableStateFlow<String?>(null)
    val claimStatus: StateFlow<String?> = _claimStatus

    fun refreshModelUsage() = viewModelScope.launch {
        modelHealthRepository?.refresh()
    }

    fun measureLatency() = viewModelScope.launch {
        modelHealthRepository?.measureRttMs()
    }

    fun cycleThemeMode() = viewModelScope.launch {
        val next = when (state.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        repo.setThemeMode(next)
    }

    fun cycleLocale() = viewModelScope.launch {
        val next = when (state.value.locale) {
            Locale.ZH_CN -> Locale.ZH_HK
            Locale.ZH_HK -> Locale.ZH_TW
            Locale.ZH_TW -> Locale.JA_JP
            Locale.JA_JP -> Locale.ZH_CN
        }
        repo.setLocale(next)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repo.setThemeMode(mode)
    }

    fun setLocale(locale: Locale) = viewModelScope.launch {
        repo.setLocale(locale)
    }

    fun setDynamicColorEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.setDynamicColorEnabled(enabled)
    }

    fun toggleDynamicColor() = viewModelScope.launch {
        repo.setDynamicColorEnabled(!state.value.dynamicColorEnabled)
    }

    fun refreshAuth() = viewModelScope.launch {
        val api = authApi ?: return@launch
        runCatching { api.getConfig() }
            .onSuccess { config ->
                _authProviders.value = if (config.enabled) {
                    config.providers.mapNotNull { provider ->
                        val normalized = AuthProviderLaunch.normalizeProvider(provider.id) ?: return@mapNotNull null
                        provider.copy(id = normalized)
                    }.distinctBy { it.id }
                } else {
                    emptyList()
                }
            }
            .onFailure { _authProviders.value = emptyList() }

        val current = authSession.value
        if (current != null) {
            val result = runCatching { api.getMe().account }
            result.getOrNull()?.let { account ->
                authSessionRepository?.updateAccount(account)
            }
            if (result.isFailure && authSession.value != null) {
                authSessionRepository?.setError("登录状态刷新失败，可重试。")
            }
        }
    }

    fun claimHandoffToken(token: String) = viewModelScope.launch {
        val api = authApi ?: return@launch
        val sync = syncRepository ?: return@launch
        if (authSession.value == null || token.isBlank()) return@launch
        _claimStatus.value = "syncing"
        try {
            sync.claimHandoff(api, token)
            _claimStatus.value = "success"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _claimStatus.value = "error:${e.message ?: "failed"}"
        }
    }

    fun clearClaimStatus() {
        _claimStatus.value = null
    }

    fun authLoginUrl(providerId: String): String? =
        AuthProviderLaunch.buildLoginUrl(AuthProviderLaunch.DEFAULT_BASE_URL, providerId)

    fun clearAuthError() {
        authSessionRepository?.clearError()
    }

    fun logout() = viewModelScope.launch {
        runCatching { authApi?.logout() }
        authSessionRepository?.clear()
        authSessionRepository?.clearError()
    }
}
