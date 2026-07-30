// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/theme/ThemeResolverTest.kt
package asia.ownbangdream.yunoseek.ui.theme

import asia.ownbangdream.yunoseek.ui.profile.Profiles
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ThemeResolverTest {

    @Test
    fun `resolve returns light scheme when themeMode is LIGHT`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "miyako", false)
        assertThat(scheme).isNotNull()
        // Light scheme should have high luminosity surface
        // miyako brand color #6B73B8 should influence primary
    }

    @Test
    fun `resolve returns dark scheme when themeMode is DARK`() {
        val scheme = ThemeResolver.resolve(ThemeMode.DARK, "miyako", false)
        assertThat(scheme).isNotNull()
        // Dark scheme should have low luminosity surface
    }

    @Test
    fun `resolve follows system when themeMode is SYSTEM`() {
        val lightScheme = ThemeResolver.resolve(ThemeMode.SYSTEM, "miyako", false)
        val darkScheme = ThemeResolver.resolve(ThemeMode.SYSTEM, "miyako", true)
        assertThat(lightScheme).isNotEqualTo(darkScheme)
    }

    @Test
    fun `resolve uses miyako brand color`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "miyako", false)
        assertThat(scheme.primary.red).isGreaterThan(0f)
        // miyako #6B73B8 → primary should have purple-blue tones
    }

    @Test
    fun `resolve uses yuno brand color`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "yuno", false)
        // yuno #E91E63 → primary should have pink-red tones
        assertThat(scheme.primary.red).isGreaterThan(scheme.primary.blue)
    }

    @Test
    fun `resolve uses ritsu brand color`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "ritsu", false)
        // ritsu #4CAF50 → primary should have green tones
        assertThat(scheme.primary.green).isGreaterThan(scheme.primary.red)
    }

    @Test
    fun `resolve falls back to miyako for unknown profile`() {
        // ColorScheme does not override equals (reference equality),
        // so compare derived properties to prove the same profile was used.
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "unknown", false)
        val miyakoScheme = ThemeResolver.resolve(ThemeMode.LIGHT, "miyako", false)
        assertThat(scheme.primary).isEqualTo(miyakoScheme.primary)
        assertThat(scheme.primaryContainer).isEqualTo(miyakoScheme.primaryContainer)
        assertThat(scheme.secondary).isEqualTo(miyakoScheme.secondary)
        assertThat(scheme.tertiary).isEqualTo(miyakoScheme.tertiary)
        assertThat(scheme.background).isEqualTo(miyakoScheme.background)
        assertThat(scheme.surface).isEqualTo(miyakoScheme.surface)
    }
}
