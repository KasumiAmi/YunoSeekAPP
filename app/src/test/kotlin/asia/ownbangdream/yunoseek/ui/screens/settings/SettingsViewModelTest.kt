package asia.ownbangdream.yunoseek.ui.screens.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ModelHealthRepository
import asia.ownbangdream.yunoseek.data.repository.ModelUsageState
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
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
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var fakeRepo: FakeSettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        fakeRepo = FakeSettingsRepository(context)
    }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun `state reflects settings flow`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(themeMode = ThemeMode.DARK, locale = Locale.JA_JP)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        assertThat(vm.state.value.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(vm.state.value.locale).isEqualTo(Locale.JA_JP)
    }

    @Test
    fun `cycleThemeMode cycles SYSTEM LIGHT DARK SYSTEM`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(themeMode = ThemeMode.SYSTEM)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.cycleThemeMode(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.themeMode).isEqualTo(ThemeMode.LIGHT)
        vm.cycleThemeMode(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.themeMode).isEqualTo(ThemeMode.DARK)
        vm.cycleThemeMode(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.themeMode).isEqualTo(ThemeMode.SYSTEM)
    }

    @Test
    fun `cycleLocale cycles ZH_CN ZH_HK ZH_TW JA_JP ZH_CN`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(locale = Locale.ZH_CN)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.cycleLocale(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.locale).isEqualTo(Locale.ZH_HK)
        vm.cycleLocale(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.locale).isEqualTo(Locale.ZH_TW)
        vm.cycleLocale(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.locale).isEqualTo(Locale.JA_JP)
        vm.cycleLocale(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.locale).isEqualTo(Locale.ZH_CN)
    }

    @Test
    fun `toggleDynamicColor flips boolean`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(dynamicColorEnabled = true)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.toggleDynamicColor(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.dynamicColorEnabled).isFalse()
    }

    @Test
    fun `setDynamicColorEnabled updates setting`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(dynamicColorEnabled = false)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()

        vm.setDynamicColorEnabled(true)
        advanceUntilIdle()

        assertThat(fakeRepo.settings.value.dynamicColorEnabled).isTrue()
    }

    @Test
    fun `setThemeMode directly sets the given mode`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(themeMode = ThemeMode.SYSTEM)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.setThemeMode(ThemeMode.DARK); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.themeMode).isEqualTo(ThemeMode.DARK)
    }

    @Test
    fun `setLocale directly sets the given locale`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(locale = Locale.ZH_CN)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.setLocale(Locale.JA_JP); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.locale).isEqualTo(Locale.JA_JP)
    }

    @Test
    fun modelUsageRefreshAndLatencyDelegateToHealthRepository() = runTest(dispatcher) {
        val healthRepository: ModelHealthRepository = mock()
        val usageState = MutableStateFlow(ModelUsageState(totalTokens = 1_234))
        whenever(healthRepository.state).thenReturn(usageState)

        val vm = SettingsViewModel(fakeRepo, healthRepository)
        advanceUntilIdle()
        assertThat(vm.modelUsage.value.totalTokens).isEqualTo(1_234)

        vm.refreshModelUsage()
        vm.measureLatency()
        advanceUntilIdle()

        verify(healthRepository).refresh()
        verify(healthRepository).measureRttMs()
    }
}

private class FakeSettingsRepository(
    context: Context
) : SettingsRepository(context, name = "test_settings_${System.nanoTime()}") {
    val settings = MutableStateFlow(Settings())
    override val settingsFlow: StateFlow<Settings> = settings.asStateFlow()
    override suspend fun setThemeMode(value: ThemeMode) { settings.value = settings.value.copy(themeMode = value) }
    override suspend fun setLocale(value: Locale) { settings.value = settings.value.copy(locale = value) }
    override suspend fun setReasoningEnabled(value: Boolean) { settings.value = settings.value.copy(reasoningEnabled = value) }
    override suspend fun setWebSearchEnabled(value: Boolean) { settings.value = settings.value.copy(webSearchEnabled = value) }
    override suspend fun setDynamicColorEnabled(value: Boolean) {
        settings.value = settings.value.copy(dynamicColorEnabled = value)
    }
}
