package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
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
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelStreamingTest {

    private val dispatcher = StandardTestDispatcher()
    private val repo: ChatRepository = mock()
    private val settings: SettingsRepository = mock()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun TestScope.setupViewModelWithConversation(): ChatViewModel {
        whenever(repo.createConversation("yuno")).thenReturn("conv-1")
        whenever(repo.observeMessages("conv-1")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeMessages(any())).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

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
        whenever(repo.getMessages("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.Delta("Hello"), SseEvent.Delta(" World"), SseEvent.Done)
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        verify(repo).createMessage("conv-1", MessageRole.USER, "Hi")
        verify(repo).createMessage("conv-1", MessageRole.ASSISTANT, "")
        // Throttled flush: final content must be persisted via setMessageContent
        verify(repo, atLeast(1)).setMessageContent("msg-ai", "Hello World")
        verify(repo).updateMessageStreaming("msg-ai", false)
    }

    @Test
    fun `sendMessage with reasoning delta appends to reasoning field`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessages("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.ReasoningDelta("thinking..."), SseEvent.Done)
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        // Throttled flush: final reasoning must be persisted via setMessageReasoning
        verify(repo, atLeast(1)).setMessageReasoning("msg-ai", "thinking...")
    }

    @Test
    fun `sendMessage with search results sets searchResults`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessages("conv-1")).thenReturn(emptyList())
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
        whenever(repo.getMessages("conv-1")).thenReturn(emptyList())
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
    fun `stopStreaming cancels the stream job`() = runTest(dispatcher) {
        val vm = setupViewModelWithConversation()

        whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
        whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
        whenever(repo.getMessages("conv-1")).thenReturn(emptyList())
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
        whenever(repo.getMessages("conv-1")).thenReturn(emptyList())
        whenever(repo.chatStream(any<ChatRequestDto>())).thenReturn(
            flowOf(SseEvent.Error("network error"))
        )

        vm.sendMessage("Hi")
        advanceUntilIdle()

        assertThat(vm.uiState.value.error).isEqualTo("network error")
        assertThat(vm.uiState.value.isStreaming).isFalse()
        verify(repo).updateMessageStreaming("msg-ai", false)
    }

    @Test
    fun `sendMessage on chatStream exception clears streaming flag via finally and sets error`() =
        runTest(dispatcher) {
            val vm = setupViewModelWithConversation()

            whenever(repo.createMessage("conv-1", MessageRole.USER, "Hi")).thenReturn("msg-user")
            whenever(repo.createMessage("conv-1", MessageRole.ASSISTANT, "")).thenReturn("msg-ai")
            whenever(repo.getMessages("conv-1")).thenReturn(emptyList())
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
}
