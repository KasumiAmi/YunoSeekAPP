package asia.ownbangdream.yunoseek.data.remote

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthApiTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: AuthSessionRepository
    private lateinit var api: AuthApi
    private lateinit var storeName: String

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val context: Context = ApplicationProvider.getApplicationContext()
        storeName = "auth_api_test_${System.nanoTime()}"
        repository = AuthSessionRepository(context, storeName)
        api = NetworkClient.createJsonApiClient(
            baseUrl = server.url("/").toString(),
            service = AuthApi::class.java,
            client = OkHttpClient.Builder().build(),
            authSessionRepository = repository
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `anonymous auth request has no authorization header`() = runTest {
        server.enqueue(MockResponse().setBody("{\"enabled\":false,\"providers\":[]}"))

        api.getConfig()

        assertThat(server.takeRequest().getHeader("Authorization")).isNull()
    }

    @Test
    fun `saved session adds bearer authorization header`() = runTest {
        repository.save(AuthSession("account-1", "Kasumi", "github", "server-token", 999L))
        server.enqueue(MockResponse().setBody("{\"account\":{\"id\":\"account-1\",\"displayName\":\"Kasumi\",\"providers\":[\"github\"]}}"))

        api.getMe()

        assertThat(server.takeRequest().getHeader("Authorization")).isEqualTo("Bearer server-token")
    }

    @Test
    fun `401 does not clear the persisted session`() = runTest {
        repository.save(AuthSession("account-1", "Kasumi", "github", "server-token", 999L))
        server.enqueue(MockResponse().setResponseCode(401).setBody("{\"error\":\"Authentication required.\"}"))

        runCatching { api.getMe() }

        assertThat(repository.session.first()?.accessToken).isEqualTo("server-token")
    }

    @Test
    fun `mobile exchange uses ticket endpoint and maps server session`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {"accountId":"account-1","account":{"id":"account-1","displayName":"Kasumi","providers":["github"]},"sessionToken":"server-token","expiresAt":999}
                """.trimIndent()
            )
        )

        val response = api.exchangeMobileTicket("one-use-ticket")
        val request = server.takeRequest()

        assertThat(request.path).isEqualTo("/api/auth/mobile/exchange")
        assertThat(request.body.readUtf8()).contains("one-use-ticket")
        assertThat(response.sessionToken).isEqualTo("server-token")
        assertThat(response.account?.displayName).isEqualTo("Kasumi")
    }
}
