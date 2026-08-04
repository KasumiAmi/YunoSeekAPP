package asia.ownbangdream.yunoseek.ui.theme

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SystemBarAppearanceTest {

    @Test
    fun `dark theme requests light system bar icons`() {
        assertThat(systemBarAppearanceFor(isDarkTheme = true)).isEqualTo(
            SystemBarAppearance(
                lightStatusBarIcons = false,
                lightNavigationBarIcons = false
            )
        )
    }

    @Test
    fun `light theme requests dark system bar icons`() {
        assertThat(systemBarAppearanceFor(isDarkTheme = false)).isEqualTo(
            SystemBarAppearance(
                lightStatusBarIcons = true,
                lightNavigationBarIcons = true
            )
        )
    }
}
