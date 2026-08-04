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
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationPromptSettingsTest {

    private lateinit var context: Context
    private lateinit var repo: SettingsRepository
    private lateinit var name: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        name = "notification_prompt_test_${System.nanoTime()}"
        repo = SettingsRepository(context, name)
    }

    @After
    fun tearDown() {
        context.deleteSharedPreferences(name)
    }

    @Test
    fun `notification prompt is hidden by default`() = runTest {
        assertThat(repo.settingsFlow.first().notificationPermissionPromptShown).isFalse()
    }

    @Test
    fun `notification prompt shown state persists`() = runTest {
        repo.setNotificationPermissionPromptShown(true)

        assertThat(repo.settingsFlow.first().notificationPermissionPromptShown).isTrue()
    }
}
