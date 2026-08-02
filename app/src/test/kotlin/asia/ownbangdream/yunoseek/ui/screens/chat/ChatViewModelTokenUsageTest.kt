package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.remote.dto.ChatQuotaDto
import asia.ownbangdream.yunoseek.data.remote.dto.ModelHealthDto
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.i18n.Locale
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
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTokenUsageTest {

    private val dispatcher = StandardTestDispatcher()
    private val repo: ChatRepository = mock()
    private val settings: SettingsRepository = mock()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        whenever(repo.observeActiveConversations()).thenReturn(flowOf(emptyList()))
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
        I18n.setLocale(Locale.ZH_CN)
    }

    @Test
    fun `refreshTokenUsage exposes the server quota`() = runTest(dispatcher) {
        whenever(repo.getModelHealth()).thenReturn(
            ModelHealthDto(chatQuota = ChatQuotaDto(totalTokens = 1_234L, updatedAt = 10L))
        )
        val viewModel = ChatViewModel(repo, settings)
        advanceUntilIdle()

        viewModel.refreshTokenUsage()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.tokenUsage).isEqualTo(1_234L)
        assertThat(viewModel.uiState.value.tokenUsageError).isFalse()
    }

    @Test
    fun `failed refresh keeps the last successful quota`() = runTest(dispatcher) {
        whenever(repo.getModelHealth())
            .thenReturn(ModelHealthDto(chatQuota = ChatQuotaDto(totalTokens = 1_234L)))
            .thenThrow(IllegalStateException("offline"))
        val viewModel = ChatViewModel(repo, settings)
        advanceUntilIdle()

        viewModel.refreshTokenUsage()
        advanceUntilIdle()
        viewModel.refreshTokenUsage()
        advanceUntilIdle()

        assertThat(viewModel.uiState.value.tokenUsage).isEqualTo(1_234L)
        assertThat(viewModel.uiState.value.tokenUsageError).isTrue()
    }

    @Test
    fun `refreshTokenUsage ignores a second request while the first is active`() = runTest(dispatcher) {
        whenever(repo.getModelHealth()).thenReturn(
            ModelHealthDto(chatQuota = ChatQuotaDto(totalTokens = 1_234L))
        )
        val viewModel = ChatViewModel(repo, settings)
        advanceUntilIdle()

        viewModel.refreshTokenUsage()
        viewModel.refreshTokenUsage()
        advanceUntilIdle()

        verify(repo, times(1)).getModelHealth()
    }
}
