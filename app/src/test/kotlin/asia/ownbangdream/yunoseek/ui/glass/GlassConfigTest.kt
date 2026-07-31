package asia.ownbangdream.yunoseek.ui.glass

import asia.ownbangdream.yunoseek.data.datastore.PerformanceMode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class GlassConfigTest {

    @Test
    fun `isRuntimeShaderSupported returns true when SDK at least 33`() {
        assertThat(isAgslEnabled(sdkInt = 33, performanceMode = PerformanceMode.GLASS)).isTrue()
        assertThat(isAgslEnabled(sdkInt = 34, performanceMode = PerformanceMode.GLASS)).isTrue()
    }

    @Test
    fun `isRuntimeShaderSupported returns false when SDK below 33`() {
        assertThat(isAgslEnabled(sdkInt = 29, performanceMode = PerformanceMode.GLASS)).isFalse()
        assertThat(isAgslEnabled(sdkInt = 32, performanceMode = PerformanceMode.GLASS)).isFalse()
    }

    @Test
    fun `LITE mode always disables AGSL regardless of SDK`() {
        assertThat(isAgslEnabled(sdkInt = 33, performanceMode = PerformanceMode.LITE)).isFalse()
        assertThat(isAgslEnabled(sdkInt = 29, performanceMode = PerformanceMode.LITE)).isFalse()
    }

    @Test
    fun `GLASS mode enables AGSL only on API 33+`() {
        assertThat(isAgslEnabled(sdkInt = 33, performanceMode = PerformanceMode.GLASS)).isTrue()
        assertThat(isAgslEnabled(sdkInt = 32, performanceMode = PerformanceMode.GLASS)).isFalse()
    }

    @Test
    fun `AUTO mode on API 33+ treated as GLASS (enables AGSL)`() {
        assertThat(isAgslEnabled(sdkInt = 33, performanceMode = PerformanceMode.AUTO)).isTrue()
    }

    @Test
    fun `AUTO mode on API below 33 treated as LITE (disables AGSL)`() {
        assertThat(isAgslEnabled(sdkInt = 29, performanceMode = PerformanceMode.AUTO)).isFalse()
    }

    @Test
    fun `LiquidGlassConfig has sensible defaults`() {
        val config = LiquidGlassConfig()
        assertThat(config.distortion).isEqualTo(0.15f)
        assertThat(config.chromaticAberration).isEqualTo(0.5f)
        assertThat(config.specularStrength).isEqualTo(0.3f)
        assertThat(config.tintColor).isNull()
    }
}
