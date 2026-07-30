package asia.ownbangdream.yunoseek.ui.screens.handoff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val pushResult: HandoffPushResult = HandoffPushResult.IDLE,
    val pullResult: HandoffPushResult = HandoffPushResult.IDLE
)

@HiltViewModel
class HandoffViewModel @Inject constructor(
    private val chatRepo: ChatRepository,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val _pushResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)
    private val _pullResult = MutableStateFlow<HandoffPushResult>(HandoffPushResult.IDLE)

    val state: StateFlow<HandoffUiState> = combine(
        settingsRepo.settingsFlow.map { it.handoffToken },
        _pushResult,
        _pullResult
    ) { token, pushResult, pullResult ->
        HandoffUiState(token = token, pushResult = pushResult, pullResult = pullResult)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HandoffUiState())

    fun createHandoff() = viewModelScope.launch {
        try {
            val token = chatRepo.createHandoffToken()
            chatRepo.setHandoffToken(token)
            settingsRepo.setHandoffToken(token)
        } catch (_: Throwable) {}
    }

    fun push() = viewModelScope.launch {
        val token = state.value.token ?: return@launch
        _pushResult.value = HandoffPushResult.LOADING
        try {
            chatRepo.pushHandoff(token)
            _pushResult.value = HandoffPushResult.SUCCESS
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
        } catch (e: Throwable) {
            _pullResult.value = HandoffPushResult.Error(e.localizedMessage ?: e.toString())
        }
    }
}
