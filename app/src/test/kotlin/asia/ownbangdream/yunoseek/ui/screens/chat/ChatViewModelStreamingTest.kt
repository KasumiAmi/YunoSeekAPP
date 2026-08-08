package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.data.usage.TokenUsageRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.atLeast
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelStreamingTest {

    private val dispatcher = StandardTestDispatcher()
    private val requestJson = Json { encodeDefaults = true }
    private val repo: ChatRepository = mock()
    private val settings: SettingsRepository = mock()
    private val tokenUsage: TokenUsageRepository = mock()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun TestScope.setupViewModelWithConversation(reasoningEnabled: Boolean = false): ChatViewModel {
        whenever(repo.createConversation("yuno")).thenReturn("conv-1")
        whenever(repo.observeMessagesWithAttachments("conv-1")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeMessagesWithAttachments(any())).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings(reasoningEnabled = reasoningEnabled)))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.newConversation()
        advanceUntilIdle()

        return vm
    }

    @Test
    fun `sendMessage creates user and assistant messages, streams deltas`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.Delta("Hello"), SseEvent.Delta(" World"), SseEvent.Done)
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        verify(repo).createMessage("conv-1", MessageRole.USER, "Hi")
        verify(repo).createMessage("conv-1", MessageRole.ASSISTANT, "")
        val requestCaptor = argumentCaptor<ChatRequestDto>()
        verify(repo).chatStream(requestCaptor.capture())
        val encodedRequest = requestJson.encodeToString(
            ChatRequestDto.serializer(),
            requestCaptor.firstValue
        )
        assertThat(encodedRequest).contains("\"vision\":false")
        // Throttled flush: final content must be persisted via setMessageContent
        verify(repo, atLeast(1)).setMessageContent("msg-ai", "Hello World")
        verify(repo).updateMessageStreaming("msg-ai", false)
    }

    @Test
    fun `first completed response replaces default conversation title`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.Delta("Hello"), SseEvent.Done)
        )
        whenever(repo.summarizeConversation("Hi", "zh-CN"))
            .thenReturn("关于问候的对话")

        vm.sendMessage("Hi")
        advanceUntilIdle()

        verify(repo).summarizeConversation("Hi", "zh-CN")
        verify(repo).updateConversationTitle("conv-1", "关于问候的对话")
    }

    @Test
    fun `title generation failure does not turn a completed chat into an error`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.Delta("Hello"), SseEvent.Done)
        )
        whenever(repo.summarizeConversation("Hi", "zh-CN"))
            .thenThrow(RuntimeException("title service unavailable"))

        vm.sendMessage("Hi")
        advanceUntilIdle()

        assertThat(vm.uiState.value.error).isNull()
        verify(repo, never()).updateConversationTitle(any(), any())
    }

    @Test
    fun `sendMessage persists attachments and sends multimodal history`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()
        val draft = AttachmentDraft(
            id = "draft-1",
            type = AttachmentType.IMAGE,
            base64String = "YWJj",
            fileName = "photo.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3L
        )

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Describe this")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(
            listOf(
                MessageWithAttachments(
                    message = MessageEntity(
                        id = "msg-user",
                        conversationId = "conv-1",
                        role = MessageRole.USER,
                        content = "Describe this",
                        reasoning = null,
                        createdAt = Instant.EPOCH,
                        isStreaming = false,
                        searchResults = null
                    ),
                    attachments = listOf(draft.toEntity("msg-user"))
                )
            )
        )
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(flowOf(SseEvent.Done))

        vm.sendMessage("Describe this", listOf(draft))
        advanceUntilIdle()

        verify(repo).insertAttachments("msg-user", listOf(draft))
        val requestCaptor = argumentCaptor<ChatRequestDto>()
        verify(repo).chatStream(requestCaptor.capture())
        val content = requestCaptor.firstValue.messages.single().content
        assertThat(content).isInstanceOf(JsonArray::class.java)
        assertThat(content.toString()).contains("data:image/jpeg;base64,YWJj")
        val encodedRequest = requestJson.encodeToString(
            ChatRequestDto.serializer(),
            requestCaptor.firstValue
        )
        assertThat(encodedRequest).contains("\"vision\":true")
    }

    @Test
    fun `sendMessage accepts an image without text`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()
        val draft = AttachmentDraft(
            id = "draft-blank",
            type = AttachmentType.IMAGE,
            base64String = "YWJj",
            fileName = "photo.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3L
        )

        whenever(repo.createMessage("conv-1", MessageRole.USER, "")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(
            listOf(
                MessageWithAttachments(
                    message = MessageEntity(
                        id = "msg-user",
                        conversationId = "conv-1",
                        role = MessageRole.USER,
                        content = "",
                        reasoning = null,
                        createdAt = Instant.EPOCH,
                        isStreaming = false,
                        searchResults = null
                    ),
                    attachments = listOf(draft.toEntity("msg-user"))
                )
            )
        )
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(flowOf(SseEvent.Done))

        vm.sendMessage("", listOf(draft))
        advanceUntilIdle()

        verify(repo).createMessage("conv-1", MessageRole.USER, "")
        verify(repo).insertAttachments("msg-user", listOf(draft))
        verify(repo, never()).summarizeConversation(any(), any())
        val requestCaptor = argumentCaptor<ChatRequestDto>()
        verify(repo).chatStream(requestCaptor.capture())
        assertThat(requestCaptor.firstValue.messages.single().content)
            .isInstanceOf(JsonArray::class.java)
        val encodedRequest = requestJson.encodeToString(
            ChatRequestDto.serializer(),
            requestCaptor.firstValue
        )
        assertThat(encodedRequest).contains("\"vision\":true")
    }

    @Test
    fun `sendMessage with reasoning delta appends to reasoning field`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation(reasoningEnabled = true)

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.ReasoningDelta("thinking..."), SseEvent.Done)
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        // Throttled flush: final reasoning must be persisted via setMessageReasoning
        verify(repo, atLeast(1)).setMessageReasoning("msg-ai", "thinking...")
    }

    @Test
    fun `sendMessage with reasoning disabled does not persist reasoning delta`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.ReasoningDelta("hidden thinking..."), SseEvent.Done)
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        verify(repo, never()).setMessageReasoning(any(), any())
    }

    @Test
    fun `sendMessage with search results sets searchResults`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.SearchResults("[{\"url\":\"x\"}]"), SseEvent.Done)
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        verify(repo).setMessageSearchResults("msg-ai", "[{\"url\":\"x\"}]")
    }

    @Test
    fun `sendMessage updates conversation preview`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.Delta("Hello"), SseEvent.Done)
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        val order = inOrder(repo)
        order.verify(repo).updateConversationPreview("conv-1", "Hi")
        order.verify(repo).updateConversationPreview("conv-1", "Hello")
    }

    @Test
    fun `completed answer immediately synchronizes the handoff snapshot`() = runTest(dispatcher) {
        whenever(repo.createConversation("yuno")).thenReturn("conv-1")
        whenever(repo.observeMessagesWithAttachments("conv-1")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings(handoffToken = "handoff-a")))
        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(flowOf(SseEvent.Delta("answer"), SseEvent.Done))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()
        vm.sendMessage("Hi")
        advanceUntilIdle()

        val order = inOrder(repo)
        order.verify(repo).updateMessageStreaming("msg-ai", false)
        order.verify(repo).syncHandoff("handoff-a")
    }

    @Test
    fun `retried answer immediately synchronizes the handoff snapshot`() = runTest(dispatcher) {
        val target = MessageWithAttachments(
            message = MessageEntity(
                id = "msg-ai",
                conversationId = "conv-1",
                role = MessageRole.ASSISTANT,
                content = "old answer",
                reasoning = null,
                createdAt = Instant.EPOCH,
                isStreaming = false,
                searchResults = null
            ),
            attachments = emptyList()
        )
        whenever(repo.createConversation("yuno")).thenReturn("conv-1")
        whenever(repo.observeMessagesWithAttachments("conv-1")).thenReturn(flowOf(listOf(target)))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings(handoffToken = "handoff-a")))
        whenever(repo.startNewMessageVersion("msg-ai")).thenReturn(1)
        whenever(repo.getMessagesForRetry("conv-1", "msg-ai")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(flowOf(SseEvent.Delta("answer"), SseEvent.Done))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()
        vm.selectConversation("conv-1")
        advanceUntilIdle()
        vm.retryMessage("msg-ai")
        advanceUntilIdle()

        val order = inOrder(repo)
        order.verify(repo).updateMessageStreaming("msg-ai", false)
        order.verify(repo).syncHandoff("handoff-a")
    }

    @Test
    fun `stopStreaming cancels the stream job`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flow {
                delay(10000)
                emit(SseEvent.Delta("late"))
            }
        )

        vm.sendMessage("Hi")
        // Do NOT advance — call stopStreaming immediately so the stream job is cancelled
        vm.stopStreaming()
        advanceUntilIdle()

        assertThat(vm.uiState.value.isStreaming).isFalse()
        verify(repo, never()).setMessageContent(any(), any())
    }

    @Test
    fun `sendMessage on error sets error state and stops streaming`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.Error("network error"))
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        assertThat(vm.uiState.value.error).isEqualTo("network error")
        assertThat(vm.uiState.value.isStreaming).isFalse()
        verify(repo).updateMessageStreaming("msg-ai", false)
        verify(repo, never()).summarizeConversation(any(), any())
    }

    @Test
    fun `sendMessage on chatStream exception clears streaming flag via finally and sets error`() =
        runTest(dispatcher) {
            val vm = setupViewModelWithConversation()

            whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
            whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
            whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
            whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
                flow<SseEvent> { throw RuntimeException("stream exploded") }
            )

            vm.sendMessage("Hi")
            advanceUntilIdle()

            assertThat(vm.uiState.value.error).isEqualTo("stream exploded")
            assertThat(vm.uiState.value.isStreaming).isFalse()
            // finally block must clear the isStreaming column even on exception
            verify(repo).updateMessageStreaming("msg-ai", true)
            verify(repo).updateMessageStreaming("msg-ai", false)
        }

    @Test
    fun completedProviderUsageIsAddedOnceToCurrentHandoffBucket() = runTest(dispatcher) {
        whenever(repo.createConversation("yuno")).thenReturn("conv-1")
        whenever(repo.observeMessagesWithAttachments("conv-1")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(
            MutableStateFlow(Settings(handoffToken = "handoff-a"))
        )
        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessagesWithAttachments("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(
                SseEvent.Usage(11),
                SseEvent.Usage(19),
                SseEvent.Delta("answer"),
                SseEvent.Done
            )
        )

        val vm = ChatViewModel(repo, settings, tokenUsage)
        advanceUntilIdle()
        vm.sendMessage("Hi")
        advanceUntilIdle()

        verify(tokenUsage).add("handoff-a", 19)
    }
}
