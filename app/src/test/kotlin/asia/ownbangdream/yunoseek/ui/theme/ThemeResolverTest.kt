// app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/theme/ThemeResolverTest.kt
package asia.ownbangdream.yunoseek.ui.theme

import asia.ownbangdream.yunoseek.ui.profile.Profiles
import asia.ownbangdream.yunoseek.ui.profile.colorContrastRatio
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ThemeResolverTest {

    @Test
    fun `resolve returns light scheme when themeMode is LIGHT`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "miyako", false)
        assertThat(scheme).isNotNull()
        assertThat(scheme.surface.red).isGreaterThan(0.9f)
    }

    @Test
    fun `resolve returns dark scheme when themeMode is DARK`() {
        val scheme = ThemeResolver.resolve(ThemeMode.DARK, "miyako", false)
        assertThat(scheme).isNotNull()
        assertThat(scheme.surface.red).isLessThan(0.2f)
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
    }

    @Test
    fun `resolve uses yuno brand color`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "yuno", false)
        assertThat(scheme.primary.red).isGreaterThan(scheme.primary.blue)
    }

    @Test
    fun `resolve uses ritsu brand color`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "ritsu", false)
        assertThat(scheme.primary.green).isGreaterThan(scheme.primary.red)
    }

    @Test
    fun `resolve falls back to miyako for unknown profile`() {
        val scheme = ThemeResolver.resolve(ThemeMode.LIGHT, "unknown", false)
        val miyakoScheme = ThemeResolver.resolve(ThemeMode.LIGHT, "miyako", false)
        assertThat(scheme.primary).isEqualTo(miyakoScheme.primary)
        assertThat(scheme.primaryContainer).isEqualTo(miyakoScheme.primaryContainer)
        assertThat(scheme.secondary).isEqualTo(miyakoScheme.secondary)
        assertThat(scheme.tertiary).isEqualTo(miyakoScheme.tertiary)
        assertThat(scheme.background).isEqualTo(miyakoScheme.background)
        assertThat(scheme.surface).isEqualTo(miyakoScheme.surface)
    }

    @Test
    fun `all character palettes satisfy WCAG AA contrast and distinct tonal containers`() {
        val keys = listOf(
            Profiles.MIYAKO.key,
            Profiles.YUNO.key,
            Profiles.RITSU.key,
            Profiles.ARALE.key,
            Profiles.NONOKA.key,
        )
        for (key in keys) {
            for (dark in listOf(false, true)) {
                val mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
                val s = ThemeResolver.resolve(mode, key, dark)
                assertThat(colorContrastRatio(s.primary, s.surface)).isGreaterThanOrEqualTo(4.5f)
                assertThat(colorContrastRatio(s.onPrimary, s.primary)).isGreaterThanOrEqualTo(4.5f)
                assertThat(colorContrastRatio(s.onPrimaryContainer, s.primaryContainer)).isGreaterThanOrEqualTo(4.5f)
                assertThat(colorContrastRatio(s.onSurface, s.surface)).isGreaterThanOrEqualTo(4.5f)
                assertThat(colorContrastRatio(s.onSurfaceVariant, s.surfaceContainer)).isGreaterThanOrEqualTo(4.5f)
                assertThat(s.surfaceContainerLowest).isNotEqualTo(s.surfaceContainerHighest)
            }
        }
    }
}
