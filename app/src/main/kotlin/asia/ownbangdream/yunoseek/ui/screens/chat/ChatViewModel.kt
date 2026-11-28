package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageContent
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import asia.ownbangdream.yunoseek.data.usage.TokenUsageRepository
import asia.ownbangdream.yunoseek.i18n.Locale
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

data class ActiveStreamState(
    val conversationId: String,
    val messageId: String,
    val content: String = "",
    val reasoning: String? = null,
    val searchResults: String? = null,
    val usageJson: String? = null
)

data class ChatUiState(
    val conversations: List<ConversationEntity> = emptyList(),
    val selectedConversationId: String? = null,
    val messages: List<MessageWithAttachments> = emptyList(),
    val searchQuery: String = "",
    val isStreaming: Boolean = false,
    val error: String? = null,
    val currentProfile: Profile? = null,
    val locale: Locale = Locale.ZH_CN,
    val welcomeTitle: String = "",
    val reasoningEnabled: Boolean = false,
    val reasoningEffort: String = "medium",
    val webSearchEnabled: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository,
    private val tokenUsageRepository: TokenUsageRepository? = null,
    private val syncRepository: SyncRepository? = null,
    private val authSessionRepository: AuthSessionRepository? = null,
    private val authApi: AuthApi? = null
) : ViewModel() {

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _isStreaming = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    private val _activeStream = MutableStateFlow<ActiveStreamState?>(null)

    private val conversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) chatRepository.observeActiveConversations()
            else chatRepository.searchConversations(query)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val dbMessages: StateFlow<List<MessageWithAttachments>> = _selectedConversationId
        .flatMapLatest { id ->
            if (id != null) chatRepository.observeMessagesWithAttachments(id)
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val liveMessages: StateFlow<List<MessageWithAttachments>> = combine(
        dbMessages,
        _activeStream
    ) { persisted, stream ->
        if (stream == null) {
            persisted
        } else {
            persisted.map { item ->
                if (item.message.id == stream.messageId) {
                    item.copy(
                        message = item.message.copy(
                            content = stream.content,
                            reasoning = stream.reasoning,
                            searchResults = stream.searchResults ?: item.message.searchResults,
                            usageJson = stream.usageJson ?: item.message.usageJson,
                            isStreaming = true
                        )
                    )
                } else {
                    item
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val settings: StateFlow<Settings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val uiState: StateFlow<ChatUiState> = combine(
        conversations,
        _selectedConversationId,
        liveMessages,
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
            locale = s.locale,
            welcomeTitle = profile?.let { welcomeTitleForProfile(it, s.locale) } ?: "",
            reasoningEnabled = s.reasoningEnabled,
            reasoningEffort = s.reasoningEffort,
            webSearchEnabled = s.webSearchEnabled
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatUiState())

    private var streamJob: Job? = null

    fun selectConversation(id: String) {
        _selectedConversationId.value = id
        viewModelScope.launch {
            val boundKey = chatRepository.getConversationProfileKey(id)
            if (boundKey != null && Profiles.getByKey(boundKey) != null) {
                settingsRepository.setCurrentProfileKey(boundKey)
            }
        }
    }

    fun newConversation() {
        _selectedConversationId.value = null
    }

    fun toggleReasoning() = viewModelScope.launch {
        settingsRepository.setReasoningEnabled(!uiState.value.reasoningEnabled)
    }

    fun setReasoningEffort(effort: String) {
        val normalized = effort.trim().lowercase()
        if (normalized !in setOf("low", "medium", "high")) return
        viewModelScope.launch {
            settingsRepository.setReasoningEffort(normalized)
        }
    }

    fun toggleWebSearch() = viewModelScope.launch {
        settingsRepository.setWebSearchEnabled(!uiState.value.webSearchEnabled)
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

    fun sendMessage(text: String, attachments: List<AttachmentDraft> = emptyList()) {
        if ((text.isBlank() && attachments.isEmpty()) || _isStreaming.value) return
        _isStreaming.value = true
        _error.value = null

        streamJob = viewModelScope.launch {
            var assistantMsgId: String? = null
            var streamCompleted = false
            try {
                val conversationId = _selectedConversationId.value
                    ?: chatRepository.createConversation(
                        settingsRepository.settingsFlow.first().currentProfileKey
                    ).also { _selectedConversationId.value = it }

                val isFirstMessage = chatRepository
                    .getMessagesWithAttachments(conversationId)
                    .isEmpty()

                val userMessageId = chatRepository.createMessage(conversationId, MessageRole.USER, text)
                if (attachments.isNotEmpty()) {
                    chatRepository.insertAttachments(userMessageId, attachments)
                }
                val preview = text.takeIf { it.isNotBlank() }
                    ?: attachments.firstOrNull()?.fileName
                    ?: "Image attachment"
                chatRepository.updateConversationPreview(conversationId, preview.take(100))

                val currentSettings = settingsRepository.settingsFlow.first()
                val history = chatRepository.getMessagesWithAttachments(conversationId)
                val request = buildChatRequest(conversationId, history, currentSettings)

                assistantMsgId = chatRepository.createMessage(conversationId, MessageRole.ASSISTANT, "")
                chatRepository.updateMessageStreaming(assistantMsgId, true)
                streamCompleted = streamAssistantResponse(
                    conversationId,
                    requireNotNull(assistantMsgId),
                    request
                )
                if (streamCompleted && isFirstMessage && text.isNotBlank()) {
                    viewModelScope.launch {
                        updateConversationTitle(
                            conversationId = conversationId,
                            firstMessage = text,
                            locale = currentSettings.locale.code
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.toString()
            } finally {
                _activeStream.value = null
                assistantMsgId?.let { chatRepository.updateMessageStreaming(it, false) }
                if (streamCompleted) {
                    syncAfterAnswer()
                }
                _isStreaming.value = false
            }
        }
    }

    fun retryMessage(messageId: String) {
        if (_isStreaming.value) return
        val conversationId = _selectedConversationId.value ?: return
        val target = uiState.value.messages
            .firstOrNull { it.message.id == messageId }
            ?.message
            ?: return
        if (target.role != MessageRole.ASSISTANT || target.isStreaming) return

        _isStreaming.value = true
        _error.value = null
        streamJob = viewModelScope.launch {
            var assistantMsgId: String? = null
            var streamCompleted = false
            try {
                chatRepository.startNewMessageVersion(messageId) ?: return@launch
                assistantMsgId = messageId
                val currentSettings = settingsRepository.settingsFlow.first()
                val history = chatRepository.getMessagesForRetry(conversationId, messageId)
                val request = buildChatRequest(conversationId, history, currentSettings)
                chatRepository.updateMessageStreaming(messageId, true)
                streamCompleted = streamAssistantResponse(conversationId, messageId, request)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.toString()
            } finally {
                _activeStream.value = null
                assistantMsgId?.let { chatRepository.updateMessageStreaming(it, false) }
                if (streamCompleted) {
                    syncAfterAnswer()
                }
                _isStreaming.value = false
            }
        }
    }

    fun editMessage(messageId: String) {
        if (_isStreaming.value) return
        val conversationId = _selectedConversationId.value ?: return
        val target = uiState.value.messages.firstOrNull { it.message.id == messageId }?.message
        if (target?.role != MessageRole.USER) return
        viewModelScope.launch {
            chatRepository.deleteFromMessage(conversationId, messageId)
        }
    }

    fun switchMessageVersion(messageId: String, targetVersion: Int) {
        if (_isStreaming.value) return
        viewModelScope.launch {
            chatRepository.switchMessageVersion(messageId, targetVersion)
        }
    }

    private suspend fun buildChatRequest(
        conversationId: String,
        history: List<MessageWithAttachments>,
        currentSettings: Settings
    ): ChatRequestDto {
        val messages = history.map { item ->
            val msg = item.message
            val imageDataUris = item.attachments
                .filter { it.type == AttachmentType.IMAGE }
                .mapNotNull { attachment ->
                    val inlinePayload = attachment.base64String
                        .substringAfter("base64,", attachment.base64String)
                        .trim()
                    if (inlinePayload.isNotEmpty()) {
                        "data:${attachment.mimeType};base64,$inlinePayload"
                    } else {
                        chatRepository.encodeAttachmentDataUri(attachment)
                    }
                }
            ChatMessageDto(
                role = msg.role.name.lowercase(),
                content = ChatMessageContent.from(msg.content, imageDataUris),
                reasoningContent = msg.reasoning,
                profileKey = currentSettings.currentProfileKey,
                profileName = null
            )
        }
        return ChatRequestDto(
            conversationId = conversationId,
            messages = messages,
            reasoning = currentSettings.reasoningEnabled,
            reasoningEffort = currentSettings.reasoningEffort,
            webSearch = currentSettings.webSearchEnabled,
            // Primary route uses native multimodal image_url rather than legacy standalone vision transcription.
            vision = false,
            profileKey = currentSettings.currentProfileKey,
            locale = currentSettings.locale.code
        )
    }

    private suspend fun streamAssistantResponse(
        conversationId: String,
        assistantMsgId: String,
        request: ChatRequestDto
    ): Boolean {
        val assistantContent = StringBuilder()
        val reasoningContent = StringBuilder()
        var latestSearchResults: String? = null
        var latestUsageJson: String? = null
        var providerUsage: Long? = null
        var streamHadError = false
        var lastUiEmitMs = 0L
        var lastCheckpointMs = System.currentTimeMillis()
        val uiThrottleMs = 40L
        val checkpointIntervalMs = 4_000L

        fun emitUiState(force: Boolean) {
            val now = System.currentTimeMillis()
            if (force || now - lastUiEmitMs >= uiThrottleMs) {
                _activeStream.value = ActiveStreamState(
                    conversationId = conversationId,
                    messageId = assistantMsgId,
                    content = assistantContent.toString(),
                    reasoning = if (request.reasoning == true && reasoningContent.isNotEmpty()) {
                        reasoningContent.toString()
                    } else {
                        null
                    },
                    searchResults = latestSearchResults,
                    usageJson = latestUsageJson
                )
                lastUiEmitMs = now
            }
        }

        suspend fun checkpointIfDue() {
            val now = System.currentTimeMillis()
            if (now - lastCheckpointMs >= checkpointIntervalMs) {
                chatRepository.setMessageContent(assistantMsgId, assistantContent.toString())
                if (request.reasoning == true && reasoningContent.isNotEmpty()) {
                    chatRepository.setMessageReasoning(assistantMsgId, reasoningContent.toString())
                }
                lastCheckpointMs = now
            }
        }

        try {
            chatRepository.chatStream(request).collect { event ->
                when (event) {
                    is SseEvent.Delta -> {
                        assistantContent.append(event.content)
                        emitUiState(force = false)
                        checkpointIfDue()
                    }
                    is SseEvent.ReasoningDelta -> {
                        if (request.reasoning == true) {
                            reasoningContent.append(event.content)
                            emitUiState(force = false)
                            checkpointIfDue()
                        }
                    }
                    is SseEvent.SearchResults -> {
                        latestSearchResults = event.results
                        emitUiState(force = true)
                    }
                    is SseEvent.TurnUsage -> {
                        latestUsageJson = event.rawJson
                        if (event.breakdown.totalTokens > 0L) {
                            providerUsage = event.breakdown.totalTokens
                        }
                        emitUiState(force = true)
                    }
                    is SseEvent.Usage -> {
                        providerUsage = event.totalTokens
                    }
                    is SseEvent.Error -> {
                        streamHadError = true
                        _error.value = event.message
                    }
                    is SseEvent.Done -> {
                        emitUiState(force = true)
                    }
                }
            }
        } finally {
            val finalContent = assistantContent.toString()
            val finalReasoning = if (request.reasoning == true && reasoningContent.isNotEmpty()) {
                reasoningContent.toString()
            } else {
                null
            }
            if (finalContent.isNotEmpty() || finalReasoning != null || latestSearchResults != null || latestUsageJson != null) {
                chatRepository.finalizeMessage(
                    id = assistantMsgId,
                    content = finalContent,
                    reasoning = finalReasoning,
                    searchResults = latestSearchResults,
                    usageJson = latestUsageJson,
                    isStreaming = false
                )
                if (finalContent.isNotEmpty()) {
                    chatRepository.updateConversationPreview(conversationId, finalContent.take(100))
                }
            } else {
                chatRepository.updateMessageStreaming(assistantMsgId, false)
            }
            _activeStream.value = null
        }

        if (!streamHadError) {
            val token = settingsRepository.settingsFlow.first().handoffToken
            val used = providerUsage ?: TokenUsageEstimator.estimate(
                request = request,
                assistant = assistantContent.toString(),
                reasoning = if (request.reasoning == true) reasoningContent.toString() else ""
            )
            if (!token.isNullOrBlank() && used > 0) {
                tokenUsageRepository?.add(token, used)
            }
        }
        return !streamHadError
    }

    private suspend fun syncAfterAnswer() {
        val repo = syncRepository ?: return
        val session = runCatching { authSessionRepository?.session?.first() }.getOrNull()
        val api = authApi
        if (session != null && api != null) {
            runCatching { repo.syncAccountSnapshot(api) }
            return
        }
        val token = settingsRepository.settingsFlow.first().handoffToken
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return
        runCatching { repo.syncHandoff(token) }
    }

    private suspend fun updateConversationTitle(
        conversationId: String,
        firstMessage: String,
        locale: String
    ) {
        try {
            val title = chatRepository.summarizeConversation(firstMessage, locale)
                ?.take(24)
                ?.takeIf { it.isNotBlank() }
            if (title != null) {
                chatRepository.updateConversationTitle(conversationId, title)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Keep default title quietly if title service fails.
        }
    }

    fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
        _activeStream.value = null
        _isStreaming.value = false
    }

    override fun onCleared() {
        super.onCleared()
        streamJob?.cancel()
    }
}
