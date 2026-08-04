package asia.ownbangdream.yunoseek.ui.screens.schedule

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScheduleImageFallbackTest {

    @Test
    fun `uses localized fallback label for japanese`() {
        assertThat(scheduleImageFallbackLabel(isJapanese = true)).isEqualTo("画像なし")
    }

    @Test
    fun `uses chinese fallback label otherwise`() {
        assertThat(scheduleImageFallbackLabel(isJapanese = false)).isEqualTo("暂无图片")
    }
}
