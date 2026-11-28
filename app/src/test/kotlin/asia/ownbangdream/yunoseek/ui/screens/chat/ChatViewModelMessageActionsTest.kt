package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelMessageActionsTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository: ChatRepository = mock()
    private val settings: SettingsRepository = mock()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `retry reuses the assistant id and sends history without the old answer`() =
        runTest(dispatcher) {
            val user = message("user-1", MessageRole.USER, "Question", 1_000L)
            val assistant = message("assistant-1", MessageRole.ASSISTANT, "Old answer", 2_000L)
            val vm = setupViewModel(listOf(user, assistant))

            whenever(repository.startNewMessageVersion(assistant.id)).thenReturn(1)
            whenever(repository.getMessagesForRetry("conv-1", assistant.id)).thenReturn(
                listOf(MessageWithAttachments(user, emptyList()))
            )
            whenever(repository.chatStream(any<ChatRequestDto>())).thenReturn(
                flowOf(SseEvent.Delta("New answer"), SseEvent.Done)
            )

            vm.retryMessage(assistant.id)
            advanceUntilIdle()

            verify(repository).startNewMessageVersion(assistant.id)
            verify(repository).getMessagesForRetry("conv-1", assistant.id)
            verify(repository, never()).createMessage(any(), any(), any())
            verify(repository).updateMessageStreaming(assistant.id, true)
            verify(repository).finalizeMessage(
                id = eq(assistant.id),
                content = eq("New answer"),
                reasoning = eq(null),
                searchResults = eq(null),
                usageJson = eq(null),
                isStreaming = eq(false)
            )
            verify(repository).updateMessageStreaming(assistant.id, false)

            val request = argumentCaptor<ChatRequestDto>()
            verify(repository).chatStream(request.capture())
            assertThat(request.firstValue.messages).hasSize(1)
            assertThat(request.firstValue.messages.single().content.toString()).contains("Question")
            assertThat(request.firstValue.messages.map { it.content.toString() })
                .doesNotContain("Old answer")
        }

    @Test
    fun `edit deletes the selected message and everything after it`() = runTest(dispatcher) {
        val user = message("user-2", MessageRole.USER, "Edit me", 1_000L)
        val assistant = message("assistant-2", MessageRole.ASSISTANT, "Later", 2_000L)
        val vm = setupViewModel(listOf(user, assistant))

        vm.editMessage(user.id)
        advanceUntilIdle()

        verify(repository).deleteFromMessage("conv-1", user.id)
    }

    @Test
    fun `switch version delegates to the repository`() = runTest(dispatcher) {
        val assistant = message("assistant-3", MessageRole.ASSISTANT, "Answer", 1_000L)
        val vm = setupViewModel(listOf(assistant))
        whenever(repository.switchMessageVersion(assistant.id, 0)).thenReturn(true)

        vm.switchMessageVersion(assistant.id, 0)
        advanceUntilIdle()

        verify(repository).switchMessageVersion(assistant.id, 0)
    }

    private suspend fun TestScope.setupViewModel(
        messages: List<MessageEntity>
    ): ChatViewModel {
        whenever(repository.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(repository.observeMessagesWithAttachments(any())).thenReturn(flowOf(emptyList()))
        whenever(repository.observeMessagesWithAttachments("conv-1")).thenReturn(
            flowOf(messages.map { MessageWithAttachments(it, emptyList()) })
        )
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

        val vm = ChatViewModel(repository, settings)
        advanceUntilIdle()
        vm.selectConversation("conv-1")
        advanceUntilIdle()
        return vm
    }

    private fun message(
        id: String,
        role: MessageRole,
        content: String,
        createdAt: Long
    ) = MessageEntity(
        id = id,
        conversationId = "conv-1",
        role = role,
        content = content,
        reasoning = null,
        createdAt = Instant.ofEpochMilli(createdAt),
        isStreaming = false,
        searchResults = null
    )
}
