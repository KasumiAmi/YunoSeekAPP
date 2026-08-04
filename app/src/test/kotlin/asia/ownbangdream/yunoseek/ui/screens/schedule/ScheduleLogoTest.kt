package asia.ownbangdream.yunoseek.ui.screens.schedule

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScheduleLogoTest {

    @Test
    fun `uses the official yume mita logo asset`() {
        assertThat(SCHEDULE_LOGO_URL)
            .isEqualTo("https://assets.mugendai-bangdream.top/ico/img_logo.webp")
    }
}
