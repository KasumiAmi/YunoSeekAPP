// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/splash/SplashTimelineTest.kt
package asia.ownbangdream.yunoseek.ui.splash

import asia.ownbangdream.yunoseek.ui.screens.SPLASH_LOGO_CONTAINER_SIZE_DP
import asia.ownbangdream.yunoseek.ui.screens.SPLASH_LOGO_CONTENT_INSET_DP
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SplashTimelineTest {

    @Test
    fun `logo uses the enlarged transparent asset bounds`() {
        assertThat(SPLASH_LOGO_CONTAINER_SIZE_DP).isEqualTo(112)
        assertThat(SPLASH_LOGO_CONTENT_INSET_DP).isEqualTo(8)
        assertThat(SPLASH_LOGO_CONTAINER_SIZE_DP - SPLASH_LOGO_CONTENT_INSET_DP * 2)
            .isEqualTo(96)
    }

    @Test
    fun `phase at 0 is LOGO`() {
        assertThat(SplashTimeline.phaseAt(0L)).isEqualTo(SplashPhase.LOGO)
    }

    @Test
    fun `phase at 199 is LOGO`() {
        assertThat(SplashTimeline.phaseAt(199L)).isEqualTo(SplashPhase.LOGO)
    }

    @Test
    fun `phase at 200 is CHARACTER`() {
        assertThat(SplashTimeline.phaseAt(200L)).isEqualTo(SplashPhase.CHARACTER)
    }

    @Test
    fun `phase at 599 is CHARACTER`() {
        assertThat(SplashTimeline.phaseAt(599L)).isEqualTo(SplashPhase.CHARACTER)
    }

    @Test
    fun `phase at 600 is TEXT`() {
        assertThat(SplashTimeline.phaseAt(600L)).isEqualTo(SplashPhase.TEXT)
    }

    @Test
    fun `phase at 999 is TEXT`() {
        assertThat(SplashTimeline.phaseAt(999L)).isEqualTo(SplashPhase.TEXT)
    }

    @Test
    fun `phase at 1000 is VERSION`() {
        assertThat(SplashTimeline.phaseAt(1000L)).isEqualTo(SplashPhase.VERSION)
    }

    @Test
    fun `phase at 1799 is VERSION`() {
        assertThat(SplashTimeline.phaseAt(1799L)).isEqualTo(SplashPhase.VERSION)
    }

    @Test
    fun `phase at 1800 is FADE_OUT`() {
        assertThat(SplashTimeline.phaseAt(1800L)).isEqualTo(SplashPhase.FADE_OUT)
    }

    @Test
    fun `phase at 2439 is FADE_OUT`() {
        assertThat(SplashTimeline.phaseAt(2439L)).isEqualTo(SplashPhase.FADE_OUT)
    }

    @Test
    fun `phase at 2440 is DONE`() {
        assertThat(SplashTimeline.phaseAt(2440L)).isEqualTo(SplashPhase.DONE)
    }

    @Test
    fun `phase at large value is DONE`() {
        assertThat(SplashTimeline.phaseAt(99999L)).isEqualTo(SplashPhase.DONE)
    }

    @Test
    fun `total duration is 2440ms`() {
        assertThat(SplashTimeline.TOTAL).isEqualTo(2440L)
    }
}
