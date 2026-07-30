package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatUiState(
    val conversations: List<ConversationEntity> = emptyList(),
    val selectedConversationId: String? = null,
    val messages: List<MessageEntity> = emptyList(),
    val searchQuery: String = "",
    val isStreaming: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _isStreaming = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    private val conversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) chatRepository.observeActiveConversations()
            else chatRepository.searchConversations(query)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val messages: StateFlow<List<MessageEntity>> = _selectedConversationId
        .flatMapLatest { id ->
            if (id != null) chatRepository.observeMessages(id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val uiState: StateFlow<ChatUiState> = combine(
        conversations,
        _selectedConversationId,
        messages,
        _searchQuery,
        combine(_isStreaming, _error) { streaming, err -> streaming to err }
    ) { convs, selected, msgs, query, streamErr ->
        ChatUiState(
            conversations = convs,
            selectedConversationId = selected,
            messages = msgs,
            searchQuery = query,
            isStreaming = streamErr.first,
            error = streamErr.second
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatUiState())

    private var streamJob: Job? = null

    fun selectConversation(id: String) {
        _selectedConversationId.value = id
    }

    fun newConversation() {
        viewModelScope.launch {
            val profileKey = settingsRepository.settingsFlow.first().currentProfileKey
            val id = chatRepository.createConversation(profileKey)
            _selectedConversationId.value = id
        }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            chatRepository.deleteConversation(id)
            if (_selectedConversationId.value == id) {
                _selectedConversationId.value = null
            }
        }
    }

    fun pinConversation(id: String, pinned: Boolean) {
        viewModelScope.launch { chatRepository.pinConversation(id, pinned) }
    }

    fun archiveConversation(id: String) {
        viewModelScope.launch {
            chatRepository.archiveConversation(id)
            if (_selectedConversationId.value == id) {
                _selectedConversationId.value = null
            }
        }
    }

    fun searchConversations(query: String) {
        _searchQuery.value = query
    }

    fun clearError() {
        _error.value = null
    }

    // sendMessage and stopStreaming will be added in Task 5
}
