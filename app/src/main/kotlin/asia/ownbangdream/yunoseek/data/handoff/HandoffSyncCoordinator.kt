package asia.ownbangdream.yunoseek.data.handoff

import android.util.Log
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex

@Singleton
class HandoffSyncCoordinator @Inject constructor(
    private val syncRepository: SyncRepository
) {
    private val mutex = Mutex()

    suspend fun syncIfReady(token: String?) {
        val normalized = token?.trim().orEmpty()
        if (normalized.isBlank() || !mutex.tryLock()) return
        try {
            syncRepository.syncHandoff(normalized)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Foreground handoff sync failed; will retry later", error)
        } finally {
            mutex.unlock()
        }
    }

    private companion object {
        const val TAG = "HandoffSync"
    }
}
