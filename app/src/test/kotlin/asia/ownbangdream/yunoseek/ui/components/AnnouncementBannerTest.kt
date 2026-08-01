package asia.ownbangdream.yunoseek.ui.components

import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import asia.ownbangdream.yunoseek.ui.screens.chat.AnnouncementUiState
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

    @Test
    fun `display date falls back to updated timestamp when date is absent`() {
        val item = AnnouncementDto(
            id = "a1",
            title = "Title",
            content = "Body",
            date = "",
            updatedAt = 1785173948105L
        )

        assertThat(announcementDisplayDate(item)).isEqualTo("2026-07-28 01:39")
    }

    @Test
    fun `display title supports older history entries`() {
        val older = AnnouncementDto(content = "<p>Older <b>body</b></p>")

        assertThat(announcementDisplayTitle(older, "公告")).isEqualTo("Older body")
    }

    @Test
    fun `display history falls back to current announcement when history is absent`() {
        val current = AnnouncementDto("a1", "Current", "Body")

        assertThat(AnnouncementUiState(announcement = current).announcementsForDisplay())
            .containsExactly(current)
    }
}
