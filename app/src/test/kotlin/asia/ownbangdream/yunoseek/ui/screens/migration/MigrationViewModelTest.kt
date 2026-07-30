package asia.ownbangdream.yunoseek.ui.screens.migration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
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
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationViewModelTest {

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
    fun `initial step is WELCOME`() {
        val vm = MigrationViewModel(chatRepo, settingsRepo)
        assertThat(vm.state.value.step).isEqualTo(MigrationStep.WELCOME)
    }

    @Test
    fun `nextStep advances WELCOME to GUIDE`() {
        val vm = MigrationViewModel(chatRepo, settingsRepo)
        vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(MigrationStep.GUIDE)
    }

    @Test
    fun `nextStep advances GUIDE to INPUT`() {
        val vm = MigrationViewModel(chatRepo, settingsRepo)
        vm.nextStep(); vm.nextStep()
        assertThat(vm.state.value.step).isEqualTo(MigrationStep.INPUT)
    }

    @Test
    fun `skip calls setFirstLaunch false`() = runTest(dispatcher) {
        val vm = MigrationViewModel(chatRepo, settingsRepo)
        vm.skip()
        advanceUntilIdle()
        assertThat(settingsRepo.firstLaunchValue).isFalse()
    }

    @Test
    fun `migrate with valid token pulls handoff and sets firstLaunch false`() = runTest(dispatcher) {
        val vm = MigrationViewModel(chatRepo, settingsRepo)
        vm.nextStep(); vm.nextStep()
        vm.migrate("tok123")
        advanceUntilIdle()
        verify(chatRepo).pullHandoff("tok123")
        verify(chatRepo).setHandoffToken("tok123")
        assertThat(settingsRepo.firstLaunchValue).isFalse()
        assertThat(vm.state.value.migrationResult).isEqualTo(MigrationResult.SUCCESS)
    }

    @Test
    fun `migrate with error sets error result`() = runTest(dispatcher) {
        whenever(chatRepo.pullHandoff("bad")).thenThrow(RuntimeException("fail"))
        val vm = MigrationViewModel(chatRepo, settingsRepo)
        vm.nextStep(); vm.nextStep()
        vm.migrate("bad")
        advanceUntilIdle()
        assertThat(vm.state.value.migrationResult).isInstanceOf(MigrationResult.Error::class.java)
        assertThat(settingsRepo.firstLaunchValue).isTrue()
    }

    @Test
    fun `migrate with blank token does nothing`() = runTest(dispatcher) {
        val vm = MigrationViewModel(chatRepo, settingsRepo)
        vm.nextStep(); vm.nextStep()
        vm.migrate("")
        advanceUntilIdle()
        verifyNoInteractions(chatRepo)
        assertThat(settingsRepo.firstLaunchValue).isTrue()
    }
}

private class FakeSettingsRepository(
    context: Context
) : SettingsRepository(context, name = "test_settings_${System.nanoTime()}") {
    val settings = MutableStateFlow(Settings())
    override val settingsFlow: StateFlow<Settings> = settings.asStateFlow()
    override suspend fun setHandoffToken(value: String?) { settings.value = settings.value.copy(handoffToken = value) }
    override suspend fun setFirstLaunch(value: Boolean) { settings.value = settings.value.copy(firstLaunch = value) }
    val firstLaunchValue: Boolean get() = settings.value.firstLaunch
}
