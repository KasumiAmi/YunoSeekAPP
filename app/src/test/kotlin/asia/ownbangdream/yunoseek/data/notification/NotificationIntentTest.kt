package asia.ownbangdream.yunoseek.data.notification

import android.content.Intent
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationIntentTest {

    @Test
    fun `only schedule notification intent opens schedule route`() {
        assertThat(
            notificationOpenRoute(
                Intent().putExtra(ScheduleNotificationContract.EXTRA_OPEN_SCHEDULE, true)
            )
        ).isEqualTo(Routes.SCHEDULE)

        assertThat(notificationOpenRoute(Intent())).isNull()
        assertThat(notificationOpenRoute(null)).isNull()
    }
}
