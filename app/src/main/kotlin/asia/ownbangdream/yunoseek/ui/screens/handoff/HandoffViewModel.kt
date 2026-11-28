package asia.ownbangdream.yunoseek.ui.screens.handoff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.ip.IpInfoRepository
import asia.ownbangdream.yunoseek.data.ip.IpInfoState
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import asia.ownbangdream.yunoseek.data.usage.TokenUsageRepository
import asia.ownbangdream.yunoseek.data.usage.TokenUsageSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HandoffPushResult {
    data object IDLE : HandoffPushResult
    data object LOADING : HandoffPushResult
    data object SUCCESS : HandoffPushResult
    data class Error(val message: String) : HandoffPushResult
}

data class HandoffUiState(
    val token: String? = null,
    val localTokenUsage: TokenUsageSnapshot = TokenUsageSnapshot(),
    val ipInfo: IpInfoState = IpInfoState(),
    val authSession: AuthSession? = null,
    val restoreInput: String = "",
    val claimInput: String = "",
    val pushResult: HandoffPushResult = HandoffPushResult.IDLE,
    val pullResult: HandoffPushResult = HandoffPushResult.IDLE,
    val restoreResult: HandoffPushResult = HandoffPushResult.IDLE,
    val claimResult: HandoffPushResult = HandoffPushResult.IDLE
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class HandoffViewModel @Inject constructor(
    private val syncRepo: SyncRepository,
    private val settingsRepo: SettingsRepository,
    private val tokenUsageRepository: TokenUsageRepository? = null,
    private val ipInfoRepository: IpInfoRepository? = null,
    private val authSessionRepository: AuthSessionRepository? = null,
    private val authApi: AuthApi? = null
) : ViewModel() {

    private val _pushResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _pullResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _restoreResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _claimResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _restoreInput = MutableStateFlow("")
    private val _claimInput = MutableStateFlow("")

    private val tokenFlow = settingsRepo.settingsFlow.map { it.handoffToken }
    private val localUsageFlow = tokenFlow.flatMapLatest { token ->
        tokenUsageRepository?.observe(token) ?: flowOf(TokenUsageSnapshot())
    }
    private val ipInfoFlow: StateFlow<IpInfoState> = ipInfoRepository?.state
        ?: MutableStateFlow(IpInfoState())
    private val authSessionFlow = authSessionRepository?.session ?: flowOf(null)

    private val identityState = combine(
        tokenFlow,
        localUsageFlow,
        ipInfoFlow,
        authSessionFlow
    ) { token, usage, ipInfo, session ->
        Quad(token, usage, ipInfo, session)
    }

    private val actionState = combine(
        _pushResult,
        _pullResult,
        _restoreResult,
        _claimResult
    ) { push, pull, restore, claim ->
        Quad(push, pull, restore, claim)
    }

    val state: StateFlow<HandoffUiState> = combine(
        identityState,
        actionState,
        _restoreInput,
        _claimInput
    ) { identity, actions, restoreInput, claimInput ->
        HandoffUiState(
            token = identity.first,
            localTokenUsage = identity.second,
            ipInfo = identity.third,
            authSession = identity.fourth,
            restoreInput = restoreInput,
            claimInput = claimInput.ifBlank { identity.first.orEmpty() },
            pushResult = actions.first,
            pullResult = actions.second,
            restoreResult = actions.third,
            claimResult = actions.fourth
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HandoffUiState())

    fun createHandoff() = viewModelScope.launch {
        _pushResult.value = HandoffPushResult.LOADING
        try {
            val token = syncRepo.createHandoffToken()
            syncRepo.setHandoffToken(token)
            settingsRepo.setHandoffToken(token)
            _pushResult.value = HandoffPushResult.IDLE
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _pushResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }

    fun setRestoreInput(value: String) {
        _restoreInput.value = value
    }

    fun setClaimInput(value: String) {
        _claimInput.value = value
    }

    fun restoreFromToken(input: String = _restoreInput.value) = viewModelScope.launch {
        val token = input.trim()
        if (token.isBlank()) return@launch
        _restoreResult.value = HandoffPushResult.LOADING
        try {
            syncRepo.pullHandoff(token)
            syncRepo.setHandoffToken(token)
            settingsRepo.setHandoffToken(token)
            _restoreInput.value = ""
            _restoreResult.value = HandoffPushResult.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _restoreResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }

    fun claimIntoAccount(input: String = state.value.claimInput) = viewModelScope.launch {
        val token = input.trim()
        val api = authApi
        if (token.isBlank() || api == null || state.value.authSession == null) return@launch
        _claimResult.value = HandoffPushResult.LOADING
        try {
            syncRepo.claimHandoff(api, token)
            _claimInput.value = ""
            _claimResult.value = HandoffPushResult.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _claimResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }

    fun refreshIp() = viewModelScope.launch {
        ipInfoRepository?.refresh()
    }

    fun push() = viewModelScope.launch {
        val token = state.value.token ?: return@launch
        _pushResult.value = HandoffPushResult.LOADING
        try {
            syncRepo.pushHandoff(token)
            _pushResult.value = HandoffPushResult.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _pushResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }

    fun pull() = viewModelScope.launch {
        val token = state.value.token ?: return@launch
        _pullResult.value = HandoffPushResult.LOADING
        try {
            syncRepo.pullHandoff(token)
            _pullResult.value = HandoffPushResult.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _pullResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
