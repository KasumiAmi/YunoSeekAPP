package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

@Singleton
class HandoffBootstrap @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val syncRepository: SyncRepository
) {

    suspend fun ensureToken() {
        val current = settingsRepository.settingsFlow.first().handoffToken
        if (!current.isNullOrBlank()) return

        try {
            val token = syncRepository.createHandoffToken()
            syncRepository.setHandoffToken(token)
            settingsRepository.setHandoffToken(token)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Bootstrap is best-effort; the next app start or Handoff screen can retry it.
        }
    }
}
