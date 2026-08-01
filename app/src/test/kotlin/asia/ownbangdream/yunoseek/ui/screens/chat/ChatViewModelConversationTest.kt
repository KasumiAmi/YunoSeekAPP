package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.profile.Profiles
import asia.ownbangdream.yunoseek.ui.profile.welcomeTitleForProfile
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
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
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
        I18n.setLocale(Locale.ZH_CN)
    }

    @Test
    fun `locale change recomputes localized welcome title`() = runTest(dispatcher) {
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        val settingsFlow = MutableStateFlow(Settings(locale = Locale.ZH_CN))
        whenever(settings.settingsFlow).thenReturn(settingsFlow)

        I18n.setLocale(Locale.ZH_CN)
        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()
        val zhTitle = vm.uiState.value.welcomeTitle

        settingsFlow.value = settingsFlow.value.copy(locale = Locale.JA_JP)
        advanceUntilIdle()

        val yuno = Profiles.getByKey("yuno")!!
        assertThat(vm.uiState.value.locale).isEqualTo(Locale.JA_JP)
        assertThat(vm.uiState.value.welcomeTitle)
            .isEqualTo(welcomeTitleForProfile(yuno, Locale.JA_JP))
        assertThat(vm.uiState.value.welcomeTitle).isNotEqualTo(zhTitle)
    }

    @Test
    fun `newConversation clears selection to show empty state`() = runTest(dispatcher) {
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.newConversation()
        advanceUntilIdle()

        // B3: newConversation 不再立即创建对话，而是置 null 显示 empty state，等首条消息时才创建
        verify(repo, never()).createConversation(any())
        assertThat(vm.uiState.value.selectedConversationId).isNull()
    }

    @Test
    fun `selectConversation updates selectedConversationId`() = runTest(dispatcher) {
        whenever(repo.observeMessagesWithAttachments("conv-2")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(repo.getConversationProfileKey("conv-2")).thenReturn(null)
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.selectConversation("conv-2")
        advanceUntilIdle()

        assertThat(vm.uiState.value.selectedConversationId).isEqualTo("conv-2")
    }

    @Test
    fun `selectConversation syncs currentProfileKey to conversation binding`() = runTest(dispatcher) {
        whenever(repo.observeMessagesWithAttachments("conv-3")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(repo.getConversationProfileKey("conv-3")).thenReturn("miyako")
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings(currentProfileKey = "yuno")))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.selectConversation("conv-3")
        advanceUntilIdle()

        // 点击会话时全局 currentProfileKey 切到该会话绑定的角色（驱动主题色 + currentProfile）
        verify(settings).setCurrentProfileKey("miyako")
        assertThat(vm.uiState.value.selectedConversationId).isEqualTo("conv-3")
    }

    @Test
    fun `selectConversation does not sync profile when key missing or invalid`() = runTest(dispatcher) {
        whenever(repo.observeMessagesWithAttachments("conv-x")).thenReturn(flowOf(emptyList()))
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(repo.getConversationProfileKey("conv-x")).thenReturn("not-a-real-profile")
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings(currentProfileKey = "yuno")))

        val vm = ChatViewModel(repo, settings)
        advanceUntilIdle()

        vm.selectConversation("conv-x")
        advanceUntilIdle()

        // 无效 key 不应改写全局 currentProfileKey
        verify(settings, never()).setCurrentProfileKey(any())
        assertThat(vm.uiState.value.selectedConversationId).isEqualTo("conv-x")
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
