package asia.ownbangdream.yunoseek.data.auth

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthSessionRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: AuthSessionRepository
    private lateinit var storeName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        storeName = "auth_session_test_${System.nanoTime()}"
        repository = AuthSessionRepository(context, storeName)
    }

    @After
    fun tearDown() {
        context.deleteSharedPreferences(storeName)
    }

    @Test
    fun `saving then reading session preserves server session and account metadata`() = runTest {
        repository.save(
            AuthSession(
                accountId = "account-1",
                displayName = "Kasumi",
                provider = "github",
                accessToken = "server-session-token",
                expiresAt = 9_999L
            )
        )

        val stored = repository.session.first()

        assertThat(stored).isNotNull
        assertThat(stored?.accountId).isEqualTo("account-1")
        assertThat(stored?.displayName).isEqualTo("Kasumi")
        assertThat(stored?.provider).isEqualTo("github")
        assertThat(stored?.accessToken).isEqualTo("server-session-token")
        assertThat(stored?.expiresAt).isEqualTo(9_999L)
    }

    @Test
    fun `clear removes the persisted session`() = runTest {
        repository.save(AuthSession("account-1", "Kasumi", "github", "server-token", 100L))

        repository.clear()

        assertThat(repository.session.first()).isNull()
    }
}
