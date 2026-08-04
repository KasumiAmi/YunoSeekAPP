package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.auth.AuthSession
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class SidebarAuthEntryTest {

    @Test
    fun `anonymous sidebar entry keeps login label`() {
        val entry = sidebarAuthEntry(null)

        assertThat(entry.title).isEqualTo("登录与同步")
        assertThat(entry.supporting).contains("匿名")
    }

    @Test
    fun `authenticated sidebar entry uses account and provider`() {
        val entry = sidebarAuthEntry(
            AuthSession(
                accountId = "account-1",
                displayName = "Kasumi",
                provider = "github",
                accessToken = "token",
                expiresAt = Long.MAX_VALUE,
                providers = listOf("github")
            )
        )

        assertThat(entry.title).isEqualTo("Kasumi")
        assertThat(entry.supporting).contains("GitHub")
    }
}
