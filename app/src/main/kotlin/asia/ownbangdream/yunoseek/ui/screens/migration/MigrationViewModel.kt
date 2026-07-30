package asia.ownbangdream.yunoseek.ui.screens.migration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class MigrationStep { WELCOME, GUIDE, INPUT }

sealed interface MigrationResult {
    data object IDLE : MigrationResult
    data object LOADING : MigrationResult
    data object SUCCESS : MigrationResult
    data class Error(val message: String) : MigrationResult
}

data class MigrationUiState(
    val step: MigrationStep = MigrationStep.WELCOME,
    val migrationResult: MigrationResult = MigrationResult.IDLE
)

@HiltViewModel
class MigrationViewModel @Inject constructor(
    private val chatRepo: ChatRepository,
    private val settingsRepo: SettingsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MigrationUiState())
    val state: StateFlow<MigrationUiState> = _state.asStateFlow()

    fun nextStep() {
        val next = when (_state.value.step) {
            MigrationStep.WELCOME -> MigrationStep.GUIDE
            MigrationStep.GUIDE -> MigrationStep.INPUT
            MigrationStep.INPUT -> MigrationStep.INPUT
        }
        _state.value = _state.value.copy(step = next)
    }

    fun skip() = viewModelScope.launch {
        settingsRepo.setFirstLaunch(false)
    }

    fun migrate(token: String) = viewModelScope.launch {
        if (token.isBlank()) return@launch
        _state.value = _state.value.copy(migrationResult = MigrationResult.LOADING)
        try {
            chatRepo.pullHandoff(token)
            chatRepo.setHandoffToken(token)
            settingsRepo.setFirstLaunch(false)
            _state.value = _state.value.copy(migrationResult = MigrationResult.SUCCESS)
        } catch (e: Throwable) {
            _state.value = _state.value.copy(migrationResult = MigrationResult.Error(e.localizedMessage ?: e.toString()))
        }
    }
}
