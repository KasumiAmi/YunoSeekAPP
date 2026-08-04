package asia.ownbangdream.yunoseek.data.auth

import android.net.Uri
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthCallbackTest {

    @Test
    fun `accepts only the native callback scheme host path and ticket`() {
        val callback = parseAuthCallback(Uri.parse("yunoseek://auth/callback?ticket=ticket-123"))

        assertThat(callback).isEqualTo(AuthCallback("ticket-123"))
    }

    @Test
    fun `rejects web callback and near miss paths`() {
        assertThat(parseAuthCallback(Uri.parse("https://yunoseek.ownbangdream.asia/auth/callback?ticket=x"))).isNull()
        assertThat(parseAuthCallback(Uri.parse("yunoseek://evil/callback?ticket=x"))).isNull()
        assertThat(parseAuthCallback(Uri.parse("yunoseek://auth/callback/extra?ticket=x"))).isNull()
        assertThat(parseAuthCallback(Uri.parse("yunoseek://auth/callback?ticket="))).isNull()
    }

    @Test
    fun `builds an encoded same-server provider start url for allowed providers only`() {
        val url = AuthProviderLaunch.buildLoginUrl(
            AuthProviderLaunch.DEFAULT_BASE_URL,
            "GitHub"
        )

        assertThat(url).isEqualTo(
            "https://yunoseek.ownbangdream.asia/auth/github/start?client=android&returnTo=yunoseek%3A%2F%2Fauth%2Fcallback"
        )
        assertThat(AuthProviderLaunch.buildLoginUrl(AuthProviderLaunch.DEFAULT_BASE_URL, "google"))
            .isNull()
    }
}
