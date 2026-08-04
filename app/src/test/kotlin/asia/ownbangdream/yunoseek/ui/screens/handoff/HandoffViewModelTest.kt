package asia.ownbangdream.yunoseek.ui.screens.handoff

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HandoffViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var chatRepo: ChatRepository
    private lateinit var settingsRepo: FakeSettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        chatRepo = mock()
        settingsRepo = FakeSettingsRepository(context)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `initial state shows token from settings`() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = "tok123")
        val vm = HandoffViewModel(chatRepo, settingsRepo)
        advanceUntilIdle()
        assertThat(vm.state.value.token).isEqualTo("tok123")
    }

    @Test
    fun `createHandoff sets token and calls chatRepo setHandoffToken`() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = null)
        whenever(chatRepo.createHandoffToken()).thenReturn("newtok")
        val vm = HandoffViewModel(chatRepo, settingsRepo)
        advanceUntilIdle()
        vm.createHandoff()
        advanceUntilIdle()
        assertThat(vm.state.value.token).isEqualTo("newtok")
        verify(chatRepo).setHandoffToken("newtok")
    }

    @Test
    fun `createHandoff error is exposed to the UI`() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = null)
        whenever(chatRepo.createHandoffToken()).thenThrow(RuntimeException("network"))
        val vm = HandoffViewModel(chatRepo, settingsRepo)

        advanceUntilIdle()
        vm.createHandoff()
        advanceUntilIdle()

        assertThat(vm.state.value.pushResult)
            .isEqualTo(HandoffPushResult.Error("network"))
    }

    @Test
    fun `push calls chatRepo pushHandoff with token`() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = "tok123")
        val vm = HandoffViewModel(chatRepo, settingsRepo)
        advanceUntilIdle()
        vm.push()
        advanceUntilIdle()
        verify(chatRepo).pushHandoff("tok123")
        assertThat(vm.state.value.pushResult).isEqualTo(HandoffPushResult.SUCCESS)
    }

    @Test
    fun `pull calls chatRepo pullHandoff with token`() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = "tok123")
        val vm = HandoffViewModel(chatRepo, settingsRepo)
        advanceUntilIdle()
        vm.pull()
        advanceUntilIdle()
        verify(chatRepo).pullHandoff("tok123")
    }

    @Test
    fun restoreFromTokenPullsBeforeReplacingCurrentToken() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = "old-token")
        val vm = HandoffViewModel(chatRepo, settingsRepo)
        advanceUntilIdle()

        vm.restoreFromToken("other-token")
        advanceUntilIdle()

        verify(chatRepo).pullHandoff("other-token")
        assertThat(vm.state.value.token).isEqualTo("other-token")
    }

    @Test
    fun `push error sets error state`() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = "tok123")
        whenever(chatRepo.pushHandoff("tok123")).thenThrow(RuntimeException("network"))
        val vm = HandoffViewModel(chatRepo, settingsRepo)
        advanceUntilIdle()
        vm.push()
        advanceUntilIdle()
        assertThat(vm.state.value.pushResult).isInstanceOf(HandoffPushResult.Error::class.java)
    }

    @Test
    fun `push cancellation is not converted into an error state`() = runTest(dispatcher) {
        settingsRepo.settings.value = Settings(handoffToken = "tok123")
        whenever(chatRepo.pushHandoff("tok123"))
            .thenThrow(CancellationException("screen closed"))
        val vm = HandoffViewModel(chatRepo, settingsRepo)
        advanceUntilIdle()

        val job = vm.push()
        advanceUntilIdle()

        assertThat(job.isCancelled).isTrue()
        assertThat(vm.state.value.pushResult).isEqualTo(HandoffPushResult.LOADING)
    }
}

private class FakeSettingsRepository(
    context: Context
) : SettingsRepository(context, name = "test_settings_${System.nanoTime()}") {
    val settings = MutableStateFlow(Settings())
    override val settingsFlow: StateFlow<Settings> = settings.asStateFlow()
    override suspend fun setHandoffToken(value: String?) { settings.value = settings.value.copy(handoffToken = value) }
    override suspend fun setFirstLaunch(value: Boolean) { settings.value = settings.value.copy(firstLaunch = value) }
}
