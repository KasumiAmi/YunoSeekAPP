package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DrawerMotionTest {

    @Test
    fun `settings action keeps an accessible target inside the drawer`() {
        assertThat(sidebarSettingsTouchTargetDp >= 48).isTrue()
        assertThat(sidebarSettingsEndInsetDp > 0).isTrue()
    }

    @Test
    fun `sidebar backdrop remains enabled while drawer animates`() {
        assertThat(shouldUseSidebarBackdrop(themeBlocked = false)).isTrue()
    }

    @Test
    fun `drawer progress maps closed and open endpoints`() {
        assertThat(drawerProgress(1f)).isEqualTo(0f)
        assertThat(drawerProgress(0f)).isEqualTo(1f)
        assertThat(drawerProgress(0.5f)).isEqualTo(0.5f)
    }

    @Test
    fun `sidebar starts fully offscreen and ends at zero offset`() {
        assertThat(drawerOffsetPx(1f, 300)).isEqualTo(-300)
        assertThat(drawerOffsetPx(0f, 300)).isEqualTo(0)
    }

    @Test
    fun `predictive back progress maps open drawer to closed drawer`() {
        assertThat(drawerSlideForBackProgress(0f)).isEqualTo(0f)
        assertThat(drawerSlideForBackProgress(0.5f)).isEqualTo(0.5f)
        assertThat(drawerSlideForBackProgress(1f)).isEqualTo(1f)
    }

    @Test
    fun `predictive back progress is clamped to valid animation range`() {
        assertThat(drawerSlideForBackProgress(-0.25f)).isEqualTo(0f)
        assertThat(drawerSlideForBackProgress(1.25f)).isEqualTo(1f)
    }
}
