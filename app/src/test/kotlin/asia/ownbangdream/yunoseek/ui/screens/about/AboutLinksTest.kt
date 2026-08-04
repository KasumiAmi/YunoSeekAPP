package asia.ownbangdream.yunoseek.ui.screens.about

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AboutLinksTest {

    @Test
    fun `web version points to the public YunoSeek site`() {
        assertThat(WEB_VERSION_URL).isEqualTo("https://yunoseek.ownbangdream.asia/")
    }
}
