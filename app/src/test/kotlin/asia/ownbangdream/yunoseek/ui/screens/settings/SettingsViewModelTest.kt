package asia.ownbangdream.yunoseek.ui.screens.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.PerformanceMode
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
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
    fun `cyclePerformanceMode cycles GLASS LITE AUTO GLASS`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(performanceMode = PerformanceMode.GLASS)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.cyclePerformanceMode(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.performanceMode).isEqualTo(PerformanceMode.LITE)
        vm.cyclePerformanceMode(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.performanceMode).isEqualTo(PerformanceMode.AUTO)
        vm.cyclePerformanceMode(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.performanceMode).isEqualTo(PerformanceMode.GLASS)
    }

    @Test
    fun `toggleReasoning flips boolean`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(reasoningEnabled = false)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.toggleReasoning(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.reasoningEnabled).isTrue()
    }

    @Test
    fun `toggleWebSearch flips boolean`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(webSearchEnabled = false)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.toggleWebSearch(); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.webSearchEnabled).isTrue()
    }
}

private class FakeSettingsRepository(
    context: Context
) : SettingsRepository(context, name = "test_settings_${System.nanoTime()}") {
    val settings = MutableStateFlow(Settings())
    override val settingsFlow: StateFlow<Settings> = settings.asStateFlow()
    override suspend fun setThemeMode(value: ThemeMode) { settings.value = settings.value.copy(themeMode = value) }
    override suspend fun setLocale(value: Locale) { settings.value = settings.value.copy(locale = value) }
    override suspend fun setPerformanceMode(value: PerformanceMode) { settings.value = settings.value.copy(performanceMode = value) }
    override suspend fun setReasoningEnabled(value: Boolean) { settings.value = settings.value.copy(reasoningEnabled = value) }
    override suspend fun setWebSearchEnabled(value: Boolean) { settings.value = settings.value.copy(webSearchEnabled = value) }
}
