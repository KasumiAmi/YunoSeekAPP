package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DrawerMotionTest {

    @Test
    fun `settings action keeps an accessible target inside the drawer`() {
        assertThat(sidebarSettingsTouchTargetDp >= 48).isTrue()
        assertThat(sidebarSettingsEndInsetDp > 0).isTrue()
    }
}
