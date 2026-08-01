package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AnnouncementHistoryTest {

    @Test
    fun `history keeps all entries and removes duplicated envelope current item`() {
        val latest = AnnouncementDto("announcement-1", "最新", "正文1", updatedAt = 30L)
        val older = AnnouncementDto("announcement-2", "较旧", "正文2", updatedAt = 20L)
        val envelope = AnnouncementDto(
            title = latest.title,
            content = latest.content,
            updatedAt = latest.updatedAt,
            announcements = listOf(latest, older)
        )

        assertThat(envelope.toAnnouncementHistory()).containsExactly(latest, older)
    }

    @Test
    fun `history falls back to envelope current item when array is empty`() {
        val current = AnnouncementDto("current", "当前", "正文")

        assertThat(current.toAnnouncementHistory()).containsExactly(current)
    }
}
