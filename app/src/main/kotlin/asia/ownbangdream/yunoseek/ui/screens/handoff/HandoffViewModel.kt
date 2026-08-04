package asia.ownbangdream.yunoseek.ui.screens.handoff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.ip.IpInfoRepository
import asia.ownbangdream.yunoseek.data.ip.IpInfoState
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.data.usage.TokenUsageRepository
import asia.ownbangdream.yunoseek.data.usage.TokenUsageSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi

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
    val restoreInput: String = "",
    val pushResult: HandoffPushResult = HandoffPushResult.IDLE,
    val pullResult: HandoffPushResult = HandoffPushResult.IDLE,
    val restoreResult: HandoffPushResult = HandoffPushResult.IDLE
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class HandoffViewModel @Inject constructor(
    private val chatRepo: ChatRepository,
    private val settingsRepo: SettingsRepository,
    private val tokenUsageRepository: TokenUsageRepository? = null,
    private val ipInfoRepository: IpInfoRepository? = null
) : ViewModel() {

    private val _pushResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _pullResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _restoreResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _restoreInput = MutableStateFlow("")

    private val tokenFlow = settingsRepo.settingsFlow.map { it.handoffToken }
    private val localUsageFlow = tokenFlow.flatMapLatest { token ->
        tokenUsageRepository?.observe(token) ?: flowOf(TokenUsageSnapshot())
    }
    private val ipInfoFlow: StateFlow<IpInfoState> = ipInfoRepository?.state
        ?: MutableStateFlow(IpInfoState())

    private val identityState = combine(tokenFlow, localUsageFlow, ipInfoFlow) { token, usage, ipInfo ->
        Triple(token, usage, ipInfo)
    }

    private val actionState = combine(_pushResult, _pullResult, _restoreResult) { push, pull, restore ->
        Triple(push, pull, restore)
    }

    val state: StateFlow<HandoffUiState> = combine(
        identityState,
        actionState,
        _restoreInput
    ) { identity, actions, restoreInput ->
        HandoffUiState(
            token = identity.first,
            localTokenUsage = identity.second,
            ipInfo = identity.third,
            restoreInput = restoreInput,
            pushResult = actions.first,
            pullResult = actions.second,
            restoreResult = actions.third
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HandoffUiState())

    fun createHandoff() = viewModelScope.launch {
        _pushResult.value = HandoffPushResult.LOADING
        try {
            val token = chatRepo.createHandoffToken()
            chatRepo.setHandoffToken(token)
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

    fun restoreFromToken(input: String = _restoreInput.value) = viewModelScope.launch {
        val token = input.trim()
        if (token.isBlank()) return@launch
        _restoreResult.value = HandoffPushResult.LOADING
        try {
            chatRepo.pullHandoff(token)
            chatRepo.setHandoffToken(token)
            settingsRepo.setHandoffToken(token)
            _restoreInput.value = ""
            _restoreResult.value = HandoffPushResult.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _restoreResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }

    fun refreshIp() = viewModelScope.launch {
        ipInfoRepository?.refresh()
    }

    fun push() = viewModelScope.launch {
        val token = state.value.token ?: return@launch
        _pushResult.value = HandoffPushResult.LOADING
        try {
            chatRepo.pushHandoff(token)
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
            chatRepo.pullHandoff(token)
            _pullResult.value = HandoffPushResult.SUCCESS
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            _pullResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }
}
