package asia.ownbangdream.yunoseek.data.auth

import asia.ownbangdream.yunoseek.data.remote.dto.AuthConfigDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthProviderDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class AuthSessionPresentationTest {

    @Test
    fun `provider ids are rendered as user facing channel names`() {
        val value = session(providers = listOf("github", "microsoft", "qq"))

        assertThat(value.providerDisplayLabel()).isEqualTo("GitHub、Microsoft、QQ")
    }

    @Test
    fun `provider ids are normalized and deduplicated`() {
        val value = session(providers = listOf(" GitHub ", "github", "unknown"))

        assertThat(value.providerDisplayLabel()).isEqualTo("GitHub、unknown")
    }

    @Test
    fun `empty providers fall back to anonymous channel`() {
        assertThat(session(provider = "", providers = emptyList()).providerDisplayLabel())
            .isEqualTo("未登录")
    }

    @Test
    fun `disabled auth config exposes no providers`() {
        assertThat(AuthConfigDto(enabled = false, providers = listOf(AuthProviderDto("github", "GitHub")))
            .availableProviders())
            .isEmpty()
    }

    @Test
    fun `auth config keeps only supported normalized providers`() {
        val providers = AuthConfigDto(
            enabled = true,
            providers = listOf(
                AuthProviderDto(" GitHub ", "GitHub"),
                AuthProviderDto("github", "Duplicate"),
                AuthProviderDto("microsoft", "Microsoft"),
                AuthProviderDto("unsupported", "Unsupported")
            )
        ).availableProviders()

        assertThat(providers.map { it.id }).containsExactly("github", "microsoft")
    }

    private fun session(
        displayName: String = "User",
        provider: String = "github",
        providers: List<String> = listOf(provider)
    ): AuthSession = AuthSession(
        accountId = "account-1",
        displayName = displayName,
        provider = provider,
        accessToken = "token",
        expiresAt = Long.MAX_VALUE,
        providers = providers
    )
}
