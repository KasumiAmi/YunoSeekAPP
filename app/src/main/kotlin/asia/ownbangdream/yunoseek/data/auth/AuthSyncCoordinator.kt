package asia.ownbangdream.yunoseek.data.auth

import android.util.Log
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import retrofit2.HttpException

/** Best-effort foreground account snapshot synchronization. */
@Singleton
class AuthSyncCoordinator @Inject constructor(
    private val sessionRepository: AuthSessionRepository,
    private val chatRepository: ChatRepository,
    private val authApi: AuthApi
) {
    private val mutex = Mutex()

    suspend fun syncIfReady() {
        if (!mutex.tryLock()) return
        try {
            if (sessionRepository.session.first() == null) return
            chatRepository.syncAccountSnapshot(authApi)
        } catch (error: CancellationException) {
            throw error
        } catch (error: HttpException) {
            if (error.code() == 401) {
                sessionRepository.clear()
                return
            }
            Log.w(TAG, "Foreground account sync failed; will retry later", error)
        } catch (error: Exception) {
            // Keep Room authoritative when the account endpoint is unavailable;
            // the next foreground interval retries the same snapshot.
            Log.w(TAG, "Foreground account sync failed; will retry later", error)
        } finally {
            mutex.unlock()
        }
    }

    private companion object {
        const val TAG = "AuthSync"
    }
}
