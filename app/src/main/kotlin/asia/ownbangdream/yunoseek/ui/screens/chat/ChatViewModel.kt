package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.datastore.PerformanceMode
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.Profiles
import asia.ownbangdream.yunoseek.ui.profile.welcomeTitleForProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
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
    val error: String? = null,
    val currentProfile: Profile? = null,
    val welcomeTitle: String = "",
    val performanceMode: PerformanceMode = PerformanceMode.GLASS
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

    private val settings: StateFlow<Settings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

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
    }.combine(settings) { state, s ->
        val profile = Profiles.getByKey(s.currentProfileKey)
        state.copy(
            currentProfile = profile,
            welcomeTitle = profile?.let { welcomeTitleForProfile(it) } ?: "",
            performanceMode = s.performanceMode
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

    fun shuffleProfile() {
        viewModelScope.launch {
            val currentKey = settingsRepository.settingsFlow.first().currentProfileKey
            val newProfile = Profiles.randomProfile(excludeKey = currentKey)
            settingsRepository.setCurrentProfileKey(newProfile.key)
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank() || _isStreaming.value) return
        _isStreaming.value = true
        _error.value = null

        streamJob = viewModelScope.launch {
            var assistantMsgId: String? = null
            try {
                // Auto-create conversation if none selected (matches original RN behavior)
                val conversationId = _selectedConversationId.value
                    ?: chatRepository.createConversation(
                        settingsRepository.settingsFlow.first().currentProfileKey
                    ).also { _selectedConversationId.value = it }

                chatRepository.createMessage(conversationId, MessageRole.USER, text)
                chatRepository.updateConversationPreview(conversationId, text.take(100))

                val settings = settingsRepository.settingsFlow.first()
                val history = chatRepository.getMessages(conversationId)
                val messages = history.map { msg ->
                    ChatMessageDto(
                        role = msg.role.name.lowercase(),
                        content = msg.content,
                        reasoningContent = msg.reasoning,
                        profileKey = settings.currentProfileKey,
                        profileName = null
                    )
                }
                val request = ChatRequestDto(
                    messages = messages,
                    reasoning = settings.reasoningEnabled,
                    reasoningEffort = settings.reasoningEffort,
                    webSearch = settings.webSearchEnabled,
                    profileKey = settings.currentProfileKey,
                    locale = settings.locale.name
                )

                assistantMsgId = chatRepository.createMessage(conversationId, MessageRole.ASSISTANT, "")
                chatRepository.updateMessageStreaming(assistantMsgId, true)

                val assistantContent = StringBuilder()
                val reasoningContent = StringBuilder()
                var lastFlushTime = 0L
                val flushIntervalMs = 100L

                suspend fun flushIfNeeded(force: Boolean) {
                    val now = System.currentTimeMillis()
                    if (force || now - lastFlushTime >= flushIntervalMs) {
                        val aid = assistantMsgId ?: return
                        chatRepository.setMessageContent(aid, assistantContent.toString())
                        if (reasoningContent.isNotEmpty()) {
                            chatRepository.setMessageReasoning(aid, reasoningContent.toString())
                        }
                        lastFlushTime = now
                    }
                }

                chatRepository.chatStream(request).collect { event ->
                    when (event) {
                        is SseEvent.Delta -> {
                            assistantContent.append(event.content)
                            flushIfNeeded(force = false)
                        }
                        is SseEvent.ReasoningDelta -> {
                            reasoningContent.append(event.content)
                            flushIfNeeded(force = false)
                        }
                        is SseEvent.SearchResults -> {
                            chatRepository.setMessageSearchResults(assistantMsgId, event.results)
                        }
                        is SseEvent.Error -> {
                            _error.value = event.message
                        }
                        is SseEvent.Done -> {
                            chatRepository.updateConversationPreview(
                                conversationId,
                                assistantContent.toString().take(100)
                            )
                        }
                    }
                }
                // Final flush to guarantee the last batch is persisted
                flushIfNeeded(force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.toString()
            } finally {
                assistantMsgId?.let { chatRepository.updateMessageStreaming(it, false) }
                _isStreaming.value = false
            }
        }
    }

    fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
        _isStreaming.value = false
    }

    override fun onCleared() {
        super.onCleared()
        streamJob?.cancel()
    }
}
