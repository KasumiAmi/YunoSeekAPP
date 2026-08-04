package asia.ownbangdream.yunoseek.data.handoff

import android.util.Log
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Coordinates best-effort foreground handoff synchronization. */
@Singleton
class HandoffSyncCoordinator @Inject constructor(
    private val chatRepository: ChatRepository
) {
    private val mutex = Mutex()

    suspend fun syncIfReady(token: String?) {
        val normalized = token?.trim().orEmpty()
        if (normalized.isBlank() || !mutex.tryLock()) return
        try {
            chatRepository.syncHandoff(normalized)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // Handoff is opportunistic. A transient network failure must not
            // interrupt the chat UI or prevent the next scheduled attempt.
            Log.w(TAG, "Foreground handoff sync failed; will retry later", error)
        } finally {
            mutex.unlock()
        }
    }

    private companion object {
        const val TAG = "HandoffSync"
    }
}
