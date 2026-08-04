package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.ui.unit.dp
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class OverlayScaffoldTest {

    @Test
    fun `overlay content reaches the status bar while reserving navigation inset`() {
        val result = overlayContentInsets(topBar = 0.dp, tappableElement = 24.dp)

        assertThat(result.top).isEqualTo(0.dp)
        assertThat(result.bottom).isEqualTo(24.dp)
    }

    @Test
    fun `three button navigation inset is reserved at the content boundary`() {
        val result = overlayContentInsets(topBar = 0.dp, tappableElement = 48.dp)

        assertThat(result.bottom).isEqualTo(48.dp)
    }

    @Test
    fun `gesture navigation leaves content under the gesture handle`() {
        val result = overlayContentInsets(topBar = 82.dp, tappableElement = 0.dp)

        assertThat(result.top).isEqualTo(82.dp)
        assertThat(result.bottom).isEqualTo(0.dp)
    }

    @Test
    fun `three button navigation reserves the tappable navigation bar`() {
        val result = overlayContentInsets(topBar = 82.dp, tappableElement = 48.dp)

        assertThat(result.top).isEqualTo(82.dp)
        assertThat(result.bottom).isEqualTo(48.dp)
    }

    @Test
    fun `top bar stays transparent before content reaches it`() {
        assertThat(overlayTopBarScrimAlpha(scrolled = false)).isEqualTo(0f)
    }

    @Test
    fun `top bar becomes opaque enough to cover scrolled content`() {
        assertThat(overlayTopBarScrimAlpha(scrolled = true)).isEqualTo(0.96f)
    }
}
