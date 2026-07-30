// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/datastore/SettingsRepositoryTest.kt
package asia.ownbangdream.yunoseek.data.datastore

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsRepositoryTest {

    private lateinit var context: Context
    private lateinit var repo: SettingsRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        // 每个测试用唯一的 DataStore name 避免污染
        repo = SettingsRepository(context, name = "settings_test_${System.nanoTime()}")
    }

    @After
    fun tearDown(): Unit = runTest {
        context.deleteSharedPreferences("settings_test")
    }

    @Test
    fun `settingsFlow emits default values when empty`(): Unit = runTest {
        val settings = repo.settingsFlow.first()
        assertThat(settings.themeMode).isEqualTo(ThemeMode.SYSTEM)
        assertThat(settings.locale).isEqualTo(Locale.ZH_CN)
        assertThat(settings.currentProfileKey).isEqualTo("yuno")
        assertThat(settings.reasoningEnabled).isFalse()
        assertThat(settings.webSearchEnabled).isFalse()
        assertThat(settings.reasoningEffort).isEqualTo("medium")
        assertThat(settings.performanceMode).isEqualTo(PerformanceMode.GLASS)
        assertThat(settings.handoffToken).isNull()
        assertThat(settings.announcementSeen).isNull()
        assertThat(settings.firstLaunch).isTrue()
    }

    @Test
    fun `setThemeMode persists and emits new value`(): Unit = runTest {
        repo.setThemeMode(ThemeMode.DARK)
        val settings = repo.settingsFlow.first()
        assertThat(settings.themeMode).isEqualTo(ThemeMode.DARK)
    }

    @Test
    fun `setLocale persists and emits new value`(): Unit = runTest {
        repo.setLocale(Locale.JA_JP)
        val settings = repo.settingsFlow.first()
        assertThat(settings.locale).isEqualTo(Locale.JA_JP)
    }

    @Test
    fun `setCurrentProfileKey persists and emits new value`(): Unit = runTest {
        repo.setCurrentProfileKey("miyako")
        val settings = repo.settingsFlow.first()
        assertThat(settings.currentProfileKey).isEqualTo("miyako")
    }

    @Test
    fun `setReasoningEnabled persists and emits new value`(): Unit = runTest {
        repo.setReasoningEnabled(true)
        val settings = repo.settingsFlow.first()
        assertThat(settings.reasoningEnabled).isTrue()
    }

    @Test
    fun `setWebSearchEnabled persists and emits new value`(): Unit = runTest {
        repo.setWebSearchEnabled(true)
        val settings = repo.settingsFlow.first()
        assertThat(settings.webSearchEnabled).isTrue()
    }

    @Test
    fun `setReasoningEffort persists and emits new value`(): Unit = runTest {
        repo.setReasoningEffort("high")
        val settings = repo.settingsFlow.first()
        assertThat(settings.reasoningEffort).isEqualTo("high")
    }

    @Test
    fun `setPerformanceMode persists and emits new value`(): Unit = runTest {
        repo.setPerformanceMode(PerformanceMode.LITE)
        val settings = repo.settingsFlow.first()
        assertThat(settings.performanceMode).isEqualTo(PerformanceMode.LITE)
    }

    @Test
    fun `setHandoffToken persists and emits new value`(): Unit = runTest {
        repo.setHandoffToken("token-abc")
        val settings = repo.settingsFlow.first()
        assertThat(settings.handoffToken).isEqualTo("token-abc")
    }

    @Test
    fun `setAnnouncementSeen persists and emits new value`(): Unit = runTest {
        repo.setAnnouncementSeen("2026-07-30")
        val settings = repo.settingsFlow.first()
        assertThat(settings.announcementSeen).isEqualTo("2026-07-30")
    }

    @Test
    fun `setFirstLaunch persists and emits new value`(): Unit = runTest {
        repo.setFirstLaunch(false)
        val settings = repo.settingsFlow.first()
        assertThat(settings.firstLaunch).isFalse()
    }
}
