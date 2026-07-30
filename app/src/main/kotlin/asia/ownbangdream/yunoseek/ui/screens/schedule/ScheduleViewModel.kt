// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleViewModel.kt
package asia.ownbangdream.yunoseek.ui.screens.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.data.repository.ScheduleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Schedule 页 UI 状态。
 */
sealed interface ScheduleUiState {
    data object Loading : ScheduleUiState
    data class Loaded(val data: AnimeScheduleDto) : ScheduleUiState
    data class Error(val message: String) : ScheduleUiState
}

/**
 * Schedule 页 ViewModel（spec 9.6）。
 */
@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val repository: ScheduleRepository
) : ViewModel() {

    private val _state = MutableStateFlow<ScheduleUiState>(ScheduleUiState.Loading)
    val state: StateFlow<ScheduleUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = ScheduleUiState.Loading
            _state.value = try {
                val dto = repository.getAnimeSchedule()
                ScheduleUiState.Loaded(dto)
            } catch (e: Throwable) {
                ScheduleUiState.Error(e.localizedMessage ?: e.toString())
            }
        }
    }
}
