package asia.ownbangdream.yunoseek.data.auth

import android.util.Log
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import retrofit2.HttpException

@Singleton
class AuthSyncCoordinator @Inject constructor(
    private val sessionRepository: AuthSessionRepository,
    private val syncRepository: SyncRepository,
    private val authApi: AuthApi
) {
    private val mutex = Mutex()

    suspend fun syncIfReady() {
        if (!mutex.tryLock()) return
        try {
            if (sessionRepository.session.first() == null) return
            syncRepository.syncAccountSnapshot(authApi)
        } catch (error: CancellationException) {
            throw error
        } catch (error: HttpException) {
            if (error.code() == 401) {
                sessionRepository.clear()
                return
            }
            Log.w(TAG, "Foreground account sync failed; will retry later", error)
        } catch (error: Exception) {
            Log.w(TAG, "Foreground account sync failed; will retry later", error)
        } finally {
            mutex.unlock()
        }
    }

    private companion object {
        const val TAG = "AuthSync"
    }
}
