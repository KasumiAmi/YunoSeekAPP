package asia.ownbangdream.yunoseek.ui.screens.schedule

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScheduleImageRequestTest {

    @Test
    fun `official image requests use browser-compatible headers`() {
        val headers = scheduleImageRequestHeaders(
            "https://anime.bang-dream.com/yumemita/wordpress/wp-content/uploads/episode.png"
        )

        assertThat(headers["User-Agent"]).startsWith("Mozilla/5.0")
        assertThat(headers["Referer"]).isEqualTo("https://anime.bang-dream.com/yumemita/story/")
    }

    @Test
    fun `unrelated image hosts do not receive official-site headers`() {
        assertThat(scheduleImageRequestHeaders("https://example.com/episode.png")).isEmpty()
    }
}
