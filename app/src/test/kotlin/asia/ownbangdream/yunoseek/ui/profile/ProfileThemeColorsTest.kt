package asia.ownbangdream.yunoseek.ui.profile

import androidx.compose.ui.graphics.Color
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class ProfileThemeColorsTest {
    private val lightSurface = Color(0xFFF5F6F8)
    private val darkSurface = Color(0xFF1D1F24)
    private val fallback = Color(0xFF1A1A2E)

    @Test
    fun `light profile uses readable brand color`() {
        val color = profileAccentContentColor(
            profile = Profiles.NONOKA,
            isDark = false,
            surface = lightSurface,
            fallback = fallback
        )
        assertThat(color).isEqualTo(Color(Profiles.NONOKA.themeReadable))
    }

    @Test
    fun `light nonoka falls back when content is placed on its bright accent`() {
        val color = profileAccentContentColor(
            profile = Profiles.NONOKA,
            isDark = false,
            surface = Profiles.NONOKA.themeColorCompose,
            fallback = fallback
        )
        assertThat(color).isEqualTo(fallback)
    }

    @Test
    fun `light arale keeps its dark readable color on its bright accent`() {
        val color = profileAccentContentColor(
            profile = Profiles.ARALE,
            isDark = false,
            surface = Profiles.ARALE.themeColorCompose,
            fallback = fallback
        )
        assertThat(color).isEqualTo(Color(Profiles.ARALE.themeReadable))
    }

    @Test
    fun `dark profile uses contrast color when it is readable`() {
        val color = profileAccentContentColor(
            profile = Profiles.MIYAKO,
            isDark = true,
            surface = darkSurface,
            fallback = fallback
        )
        assertThat(color).isEqualTo(Color(Profiles.MIYAKO.themeContrast))
    }

    @Test
    fun `dark light-theme profile falls back to surface foreground`() {
        val color = profileAccentContentColor(
            profile = Profiles.NONOKA,
            isDark = true,
            surface = darkSurface,
            fallback = fallback
        )
        assertThat(color).isEqualTo(fallback)
    }

    @Test
    fun `missing profile returns fallback`() {
        assertThat(
            profileAccentContentColor(null, false, lightSurface, fallback)
        ).isEqualTo(fallback)
    }
}
