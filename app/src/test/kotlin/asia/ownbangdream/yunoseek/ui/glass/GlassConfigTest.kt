package asia.ownbangdream.yunoseek.ui.glass

import androidx.compose.ui.unit.dp
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class GlassConfigTest {

    @Test
    fun `isAgslEnabled returns true when SDK at least 33 and liquidGlassEnabled`() {
        assertThat(isAgslEnabled(sdk = 33, liquidGlassEnabled = true)).isTrue()
        assertThat(isAgslEnabled(sdk = 34, liquidGlassEnabled = true)).isTrue()
    }

    @Test
    fun `isAgslEnabled returns false when SDK below 33`() {
        assertThat(isAgslEnabled(sdk = 29, liquidGlassEnabled = true)).isFalse()
        assertThat(isAgslEnabled(sdk = 32, liquidGlassEnabled = true)).isFalse()
    }

    @Test
    fun `isAgslEnabled returns false when SDK is 33+ but liquidGlassEnabled false`() {
        assertThat(isAgslEnabled(sdk = 33, liquidGlassEnabled = false)).isFalse()
        assertThat(isAgslEnabled(sdk = 34, liquidGlassEnabled = false)).isFalse()
    }

    @Test
    fun `isAgslEnabled returns false when both SDK below 33 and liquidGlassEnabled false`() {
        assertThat(isAgslEnabled(sdk = 29, liquidGlassEnabled = false)).isFalse()
    }

    @Test
    fun `LiquidGlassConfig has sensible defaults`() {
        val config = LiquidGlassConfig()
        assertThat(config.refractionHeight).isEqualTo(24.dp)
        assertThat(config.refractionAmount).isEqualTo(24.dp)
        assertThat(config.blurRadius).isEqualTo(4.dp)
        assertThat(config.depthEffect).isTrue()
        assertThat(config.chromaticAberration).isEqualTo(0.15f)
    }
}
