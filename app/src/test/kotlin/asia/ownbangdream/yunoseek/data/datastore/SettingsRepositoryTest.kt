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
        assertThat(settings.handoffToken).isNull()
        assertThat(settings.handoffDeletedConversations).isEmpty()
        assertThat(settings.announcementSeen).isNull()
        assertThat(settings.firstLaunch).isTrue()
        assertThat(settings.dynamicColorEnabled).isFalse()
        assertThat(settings.skippedApkVersionCode).isNull()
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
    fun `setHandoffToken persists and emits new value`(): Unit = runTest {
        repo.setHandoffToken("token-abc")
        val settings = repo.settingsFlow.first()
        assertThat(settings.handoffToken).isEqualTo("token-abc")
    }

    @Test
    fun `handoff deletion tombstones persist and can be cleared`(): Unit = runTest {
        repo.markHandoffConversationDeleted("conversation-1", deletedAt = 1234L)
        repo.markHandoffConversationDeleted("conversation-1", deletedAt = 1200L)
        assertThat(repo.settingsFlow.first().handoffDeletedConversations)
            .containsEntry("conversation-1", 1234L)

        repo.clearHandoffConversationDeleted("conversation-1")
        assertThat(repo.settingsFlow.first().handoffDeletedConversations).doesNotContainKey("conversation-1")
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

    @Test
    fun `setSkippedApkVersionCode persists and can be cleared`(): Unit = runTest {
        repo.setSkippedApkVersionCode(8)
        assertThat(repo.settingsFlow.first().skippedApkVersionCode).isEqualTo(8)

        repo.setSkippedApkVersionCode(null)
        assertThat(repo.settingsFlow.first().skippedApkVersionCode).isNull()
    }

    @Test
    fun `setDynamicColorEnabled persists and emits new value`(): Unit = runTest {
        repo.setDynamicColorEnabled(true)
        assertThat(repo.settingsFlow.first().dynamicColorEnabled).isTrue()
        repo.setDynamicColorEnabled(false)
        assertThat(repo.settingsFlow.first().dynamicColorEnabled).isFalse()
    }
}
