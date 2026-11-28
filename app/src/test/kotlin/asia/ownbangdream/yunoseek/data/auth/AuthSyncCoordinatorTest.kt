package asia.ownbangdream.yunoseek.data.auth

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.wheneverBlocking
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthSyncCoordinatorTest {

    private lateinit var repository: AuthSessionRepository
    private lateinit var storeName: String

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        storeName = "auth_sync_test_${System.nanoTime()}"
        repository = AuthSessionRepository(context, storeName)
    }

    @After
    fun tearDown() {
        ApplicationProvider.getApplicationContext<Context>().deleteSharedPreferences(storeName)
    }

    @Test
    fun `account sync failure keeps the local server session for a retry`() = runTest {
        repository.save(AuthSession("account-1", "Kasumi", "github", "server-token", 999L))
        val api: AuthApi = mock()
        val syncRepository: SyncRepository = mock()
        wheneverBlocking { syncRepository.syncAccountSnapshot(api) }
            .thenThrow(IllegalStateException("offline"))

        AuthSyncCoordinator(repository, syncRepository, api).syncIfReady()

        verify(syncRepository).syncAccountSnapshot(api)
        assertThat(repository.session.first()?.accessToken).isEqualTo("server-token")
    }

    @Test
    fun `account sync 401 clears the local server session`() = runTest {
        repository.save(AuthSession("account-1", "Kasumi", "github", "server-token", 999L))
        val api: AuthApi = mock()
        val syncRepository: SyncRepository = mock()
        wheneverBlocking { syncRepository.syncAccountSnapshot(api) }
            .thenThrow(HttpException(Response.error<Any>(401, "unauthorized".toResponseBody(null))))

        AuthSyncCoordinator(repository, syncRepository, api).syncIfReady()

        verify(syncRepository).syncAccountSnapshot(api)
        assertThat(repository.session.first()).isNull()
    }
}
