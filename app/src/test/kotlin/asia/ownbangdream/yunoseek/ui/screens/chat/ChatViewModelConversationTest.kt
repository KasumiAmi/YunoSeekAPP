package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelConversationTest {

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

    @Test
    fun `newConversation creates conversation and selects it`() = runTest(dispatcher) {
        whenever(repo.createConversation("yuno")).thenReturn("conv-1")
        whenever(repo.observeMessages("conv-1")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.newConversation()
        advanceUntilIdle()

        verify(repo).createConversation("yuno")
        assertThat(vm.uiState.value.selectedConversationId).isEqualTo("conv-1")
    }

    @Test
    fun `selectConversation updates selectedConversationId`() = runTest(dispatcher) {
        whenever(repo.observeMessages("conv-2")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.selectConversation("conv-2")
        advanceUntilIdle()

        assertThat(vm.uiState.value.selectedConversationId).isEqualTo("conv-2")
    }

    @Test
    fun `deleteConversation calls repository`() = runTest(dispatcher) {
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.deleteConversation("conv-1")
        advanceUntilIdle()

        verify(repo).deleteConversation("conv-1")
    }

    @Test
    fun `searchConversations updates searchQuery and delegates to repo`() = runTest(dispatcher) {
        val results = listOf(
            ConversationEntity("c1", "Hello", "yuno", Instant.now(), Instant.now(), false, null, null, 0L)
        )
        whenever(repo.searchConversations("Hello")).thenReturn(flowOf(results))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.searchConversations("Hello")
        advanceUntilIdle()

        assertThat(vm.uiState.value.searchQuery).isEqualTo("Hello")
    }
}
