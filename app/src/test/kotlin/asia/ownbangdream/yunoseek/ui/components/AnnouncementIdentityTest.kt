package asia.ownbangdream.yunoseek.ui.components

import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AnnouncementIdentityTest {

    @Test
    fun `identity includes id date title and content`() {
        val item = AnnouncementDto("a1", "Title", "Body", "2026-08-01")

        assertThat(announcementIdentity(item)).isEqualTo("a1|2026-08-01|Title|Body")
    }

    @Test
    fun `changed content creates a different identity`() {
        val first = AnnouncementDto("a1", "Title", "Body", "2026-08-01")
        val second = first.copy(content = "Changed")

        assertThat(announcementIdentity(first)).isNotEqualTo(announcementIdentity(second))
    }

    @Test
    fun `changed update timestamp creates a different identity`() {
        val first = AnnouncementDto("a1", "Title", "Body", "", updatedAt = 1L)
        val second = first.copy(updatedAt = 2L)

        assertThat(announcementIdentity(first)).isNotEqualTo(announcementIdentity(second))
    }

    @Test
    fun `null announcement has no identity`() {
        assertThat(announcementIdentity(null)).isNull()
    }
}
