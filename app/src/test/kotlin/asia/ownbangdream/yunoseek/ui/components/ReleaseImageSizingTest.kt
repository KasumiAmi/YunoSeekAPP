package asia.ownbangdream.yunoseek.ui.components

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReleaseImageSizingTest {

    @Test
    fun `fits a landscape image to content width without changing its ratio`() {
        assertThat(
            fitReleaseImageSize(
                sourceWidthPx = 1200,
                sourceHeightPx = 675,
                maxWidthPx = 360,
                maxHeightPx = 240
            )
        ).isEqualTo(ReleaseImageDisplaySize(widthPx = 360, heightPx = 203))
    }

    @Test
    fun `caps a portrait image by the dialog height`() {
        assertThat(
            fitReleaseImageSize(
                sourceWidthPx = 400,
                sourceHeightPx = 1200,
                maxWidthPx = 360,
                maxHeightPx = 240
            )
        ).isEqualTo(ReleaseImageDisplaySize(widthPx = 80, heightPx = 240))
    }
}
