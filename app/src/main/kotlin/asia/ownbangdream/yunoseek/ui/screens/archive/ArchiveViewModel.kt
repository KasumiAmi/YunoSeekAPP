package asia.ownbangdream.yunoseek.ui.screens.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ArchiveUiState(
    val conversations: List<ConversationEntity> = emptyList(),
    val searchQuery: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArchiveViewModel @Inject constructor(
    private val chatRepo: ChatRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")

    val state: StateFlow<ArchiveUiState> = _searchQuery
        .flatMapLatest { query ->
            val flow = if (query.isBlank()) chatRepo.observeArchivedConversations()
            else chatRepo.searchConversations(query)
            combine(flow, _searchQuery) { convs, q ->
                ArchiveUiState(conversations = convs, searchQuery = q)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ArchiveUiState())

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun restore(id: String) = viewModelScope.launch {
        chatRepo.unarchiveConversation(id)
    }

    fun delete(id: String) = viewModelScope.launch {
        chatRepo.deleteConversation(id)
    }
}
