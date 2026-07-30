package asia.ownbangdream.yunoseek.ui.screens.archive

import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ArchiveViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var chatRepo: ChatRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        chatRepo = mock()
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `state loads archived conversations`() = runTest(dispatcher) {
        val conv = ConversationEntity(
            id = "1", title = "Old", profileKey = "yuno",
            createdAt = Instant.now(), updatedAt = Instant.now(),
            pinned = false, archivedAt = Instant.now(), lastMessagePreview = null, tokenCount = 0
        )
        whenever(chatRepo.observeArchivedConversations()).thenReturn(flowOf(listOf(conv)))
        val vm = ArchiveViewModel(chatRepo)
        advanceUntilIdle()
        assertThat(vm.state.value.conversations).hasSize(1)
        assertThat(vm.state.value.conversations[0].title).isEqualTo("Old")
    }

    @Test
    fun `restore calls chatRepo unarchiveConversation`() = runTest(dispatcher) {
        whenever(chatRepo.observeArchivedConversations()).thenReturn(flowOf(emptyList()))
        val vm = ArchiveViewModel(chatRepo)
        advanceUntilIdle()
        vm.restore("1")
        advanceUntilIdle()
        verify(chatRepo).unarchiveConversation("1")
    }

    @Test
    fun `delete calls chatRepo deleteConversation`() = runTest(dispatcher) {
        whenever(chatRepo.observeArchivedConversations()).thenReturn(flowOf(emptyList()))
        val vm = ArchiveViewModel(chatRepo)
        advanceUntilIdle()
        vm.delete("1")
        advanceUntilIdle()
        verify(chatRepo).deleteConversation("1")
    }

    @Test
    fun `search filters by query`() = runTest(dispatcher) {
        whenever(chatRepo.observeArchivedConversations()).thenReturn(flowOf(emptyList()))
        whenever(chatRepo.searchConversations("test")).thenReturn(flowOf(emptyList()))
        val vm = ArchiveViewModel(chatRepo)
        advanceUntilIdle()
        vm.search("test")
        advanceUntilIdle()
        verify(chatRepo).searchConversations("test")
    }
}
