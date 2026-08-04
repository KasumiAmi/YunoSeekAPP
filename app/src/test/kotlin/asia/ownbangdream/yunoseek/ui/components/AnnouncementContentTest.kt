package asia.ownbangdream.yunoseek.ui.components

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AnnouncementContentTest {

    @Test
    fun `parses text image and trailing text blocks`() {
        val blocks = parseAnnouncementContent(
            "before<br><img src=\"https://example.com/a.png\" width=\"50%\">after"
        )

        assertThat(blocks).containsExactly(
            AnnouncementContentBlock.Text("before"),
            AnnouncementContentBlock.Image("https://example.com/a.png", 0.5f),
            AnnouncementContentBlock.Text("after")
        )
    }

    @Test
    fun `ignores unsafe image sources without dropping surrounding text`() {
        val blocks = parseAnnouncementContent(
            "<p>before</p><img src=\"javascript:alert(1)\">after"
        )

        assertThat(blocks).containsExactly(
            AnnouncementContentBlock.Text("before"),
            AnnouncementContentBlock.Text("after")
        )
    }

    @Test
    fun `ignores local and link local image sources`() {
        val blocks = parseAnnouncementContent(
            "before<img src=\"http://127.0.0.1/a.png\"><img src=\"http://169.254.169.254/latest\">after"
        )

        assertThat(blocks).containsExactly(
            AnnouncementContentBlock.Text("before"),
            AnnouncementContentBlock.Text("after")
        )
    }
}
