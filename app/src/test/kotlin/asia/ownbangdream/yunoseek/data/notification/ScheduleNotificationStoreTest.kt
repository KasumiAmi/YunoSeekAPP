package asia.ownbangdream.yunoseek.data.notification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.i18n.Locale
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScheduleNotificationStoreTest {

    private lateinit var context: Context
    private lateinit var store: ScheduleNotificationStore
    private lateinit var preferenceName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        preferenceName = "schedule_notification_test_${System.nanoTime()}"
        store = ScheduleNotificationStore(context, preferenceName)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun `saved plan round trips all fields`() {
        val plan = ScheduleNotificationPlan(
            targetAtMs = 1_000L,
            episodeNumber = 8,
            episodeTitleZh = "满分表现",
            episodeTitleJa = "満点のパフォーマンス",
            profileKey = "yuno",
            locale = Locale.ZH_CN
        )

        store.save(plan)

        assertThat(store.load()).isEqualTo(plan)
    }

    @Test
    fun `invalid target is ignored`() {
        context.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
            .edit()
            .putLong("target_at_ms", 0L)
            .commit()

        assertThat(store.load()).isNull()
    }

    @Test
    fun `marking target notified is idempotent and queryable`() {
        assertThat(store.wasNotified(1_000L)).isFalse()

        store.markNotified(1_000L)
        store.markNotified(1_000L)

        assertThat(store.wasNotified(1_000L)).isTrue()
        assertThat(store.wasNotified(2_000L)).isFalse()
    }
}
