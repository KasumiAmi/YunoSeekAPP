package asia.ownbangdream.yunoseek.ui.screens.schedule

import asia.ownbangdream.yunoseek.data.remote.dto.Episode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScheduleEpisodePresentationTest {

    @Test
    fun `localized synopsis prefers requested locale and falls back`() {
        val episode = Episode(number = 1, synopsisZh = "中文", synopsisJa = "日本語")

        assertThat(episode.localizedSynopsis(isJa = false)).isEqualTo("中文")
        assertThat(episode.localizedSynopsis(isJa = true)).isEqualTo("日本語")
        assertThat(Episode(number = 2, synopsisZh = "中文").localizedSynopsis(isJa = true))
            .isEqualTo("中文")
    }

    @Test
    fun `localized synopsis ignores blank values`() {
        val episode = Episode(number = 1, synopsisZh = "  ", synopsisJa = "日本語")

        assertThat(episode.localizedSynopsis(isJa = false)).isEqualTo("日本語")
        assertThat(Episode(number = 2).localizedSynopsis(isJa = false)).isNull()
    }

    @Test
    fun `safe image urls keeps distinct HTTPS values and caps at three`() {
        val episode = Episode(
            number = 1,
            imageUrls = listOf(
                "http://insecure.example/a.jpg",
                "https://example.com/a.jpg",
                "https://example.com/a.jpg",
                "https://example.com/b.jpg",
                "https://example.com/c.jpg",
                "https://example.com/d.jpg"
            )
        )

        assertThat(episode.safeImageUrls()).containsExactly(
            "https://example.com/a.jpg",
            "https://example.com/b.jpg",
            "https://example.com/c.jpg"
        )
    }
}
