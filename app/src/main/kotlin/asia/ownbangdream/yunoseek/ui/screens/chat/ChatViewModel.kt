package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageContent
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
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
    val liquidGlassEnabled: Boolean = false,
    val reasoningEnabled: Boolean = false,
    val webSearchEnabled: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository,
    private val tokenUsageRepository: TokenUsageRepository? = null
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

    private val messages: StateFlow<List<MessageWithAttachments>> = _selectedConversationId
        .flatMapLatest { id ->
            if (id != null) chatRepository.observeMessagesWithAttachments(id)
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
            locale = s.locale,
            welcomeTitle = profile?.let { welcomeTitleForProfile(it, s.locale) } ?: "",
            liquidGlassEnabled = s.liquidGlassEnabled,
            reasoningEnabled = s.reasoningEnabled,
            webSearchEnabled = s.webSearchEnabled
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatUiState())

    private var streamJob: Job? = null

    fun selectConversation(id: String) {
        // 立即切换选中态以保证 UI 响应；角色同步在协程中完成
        _selectedConversationId.value = id
        viewModelScope.launch {
            // 对齐 RN store.ts setActiveConversation：点击会话时把全局 currentProfileKey
            // 同步为该会话绑定的角色（创建时固定，shuffleProfile 不改写已有绑定）。
            // 全局 currentProfileKey 驱动 MainActivity 的主题色与 uiState.currentProfile，
            // 因此这里同步后主题色与聊天对象都会切到该会话绑定的角色。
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
                // Auto-create conversation if none selected (matches original RN behavior)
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

                val settings = settingsRepository.settingsFlow.first()
                val history = chatRepository.getMessagesWithAttachments(conversationId)
                val messages = history.map { item ->
                    val msg = item.message
                    val imageDataUris = item.attachments
                        .filter { it.type == AttachmentType.IMAGE }
                        .map { attachment ->
                            "data:${attachment.mimeType};base64,${attachment.base64String}"
                        }
                    ChatMessageDto(
                        role = msg.role.name.lowercase(),
                        content = ChatMessageContent.from(msg.content, imageDataUris),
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
                streamCompleted = streamAssistantResponse(
                    conversationId,
                    requireNotNull(assistantMsgId),
                    request
                )
                if (streamCompleted && isFirstMessage && text.isNotBlank()) {
                    // Keep title generation out of the streaming lifecycle so
                    // the composer becomes usable as soon as the answer ends.
                    viewModelScope.launch {
                        updateConversationTitle(
                            conversationId = conversationId,
                            firstMessage = text,
                            locale = settings.locale.code
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.toString()
            } finally {
                assistantMsgId?.let { chatRepository.updateMessageStreaming(it, false) }
                if (streamCompleted) {
                    syncHandoffAfterAnswer()
                }
                _isStreaming.value = false
            }
        }
    }

    /** Retry an assistant answer in place while preserving the previous version. */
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
                val request = buildChatRequest(history, currentSettings)
                chatRepository.updateMessageStreaming(messageId, true)
                streamCompleted = streamAssistantResponse(conversationId, messageId, request)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.toString()
            } finally {
                assistantMsgId?.let { chatRepository.updateMessageStreaming(it, false) }
                if (streamCompleted) {
                    syncHandoffAfterAnswer()
                }
                _isStreaming.value = false
            }
        }
    }

    /** Edit a user message by truncating it and all generated content after it. */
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

    private fun buildChatRequest(
        history: List<MessageWithAttachments>,
        currentSettings: Settings
    ): ChatRequestDto {
        val messages = history.map { item ->
            val msg = item.message
            val imageDataUris = item.attachments
                .filter { it.type == AttachmentType.IMAGE }
                .map { attachment ->
                    "data:${attachment.mimeType};base64,${attachment.base64String}"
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
            messages = messages,
            reasoning = currentSettings.reasoningEnabled,
            reasoningEffort = currentSettings.reasoningEffort,
            webSearch = currentSettings.webSearchEnabled,
            profileKey = currentSettings.currentProfileKey,
            locale = currentSettings.locale.name
        )
    }

    private suspend fun streamAssistantResponse(
        conversationId: String,
        assistantMsgId: String,
        request: ChatRequestDto
    ): Boolean {
        val assistantContent = StringBuilder()
        val reasoningContent = StringBuilder()
        var providerUsage: Long? = null
        var streamHadError = false
        var lastFlushTime = 0L
        val flushIntervalMs = 100L

        suspend fun flushIfNeeded(force: Boolean) {
            val now = System.currentTimeMillis()
            if (force || now - lastFlushTime >= flushIntervalMs) {
                chatRepository.setMessageContent(assistantMsgId, assistantContent.toString())
                if (request.reasoning == true && reasoningContent.isNotEmpty()) {
                    chatRepository.setMessageReasoning(assistantMsgId, reasoningContent.toString())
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
                    if (request.reasoning == true) {
                        reasoningContent.append(event.content)
                        flushIfNeeded(force = false)
                    }
                }
                is SseEvent.SearchResults -> {
                    chatRepository.setMessageSearchResults(assistantMsgId, event.results)
                }
                is SseEvent.Usage -> {
                    providerUsage = event.totalTokens
                }
                is SseEvent.Error -> {
                    streamHadError = true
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
        flushIfNeeded(force = true)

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

    /**
     * Push the completed local answer and apply the server merge immediately.
     * The foreground coordinator remains the retry/fallback path when the
     * network is unavailable.
     */
    private suspend fun syncHandoffAfterAnswer() {
        val token = settingsRepository.settingsFlow.first().handoffToken
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return
        runCatching { chatRepository.syncHandoff(token) }
    }

    /**
     * Title generation is a best-effort follow-up to a successful first
     * answer. A title-service failure must never replace a valid chat result
     * with a chat error.
     */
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
            // The reply is already complete; keep the default title quietly.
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
