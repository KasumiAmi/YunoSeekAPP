package asia.ownbangdream.yunoseek.ui.components

import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AnnouncementBannerTest {

    @Test
    fun `display title prefers title then content`() {
        val titled = AnnouncementDto("a1", "Release", "Details", "2026-08-01")
        val untitled = AnnouncementDto("a2", "", "Details", "2026-08-01")

        assertThat(announcementDisplayTitle(titled, "公告")).isEqualTo("Release")
        assertThat(announcementDisplayTitle(untitled, "公告")).isEqualTo("Details")
    }

    @Test
    fun `display title falls back when announcement has no readable text`() {
        val empty = AnnouncementDto("a1", "  ", "  ", "2026-08-01")

        assertThat(announcementDisplayTitle(empty, "公告")).isEqualTo("公告")
    }
}
