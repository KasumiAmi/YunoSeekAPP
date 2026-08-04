package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

@Singleton
class HandoffBootstrap @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val chatRepository: ChatRepository
) {

    suspend fun ensureToken() {
        val current = settingsRepository.settingsFlow.first().handoffToken
        if (!current.isNullOrBlank()) return

        try {
            val token = chatRepository.createHandoffToken()
            chatRepository.setHandoffToken(token)
            settingsRepository.setHandoffToken(token)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // Bootstrap is best-effort; the next app start or Handoff screen can retry it.
        }
    }
}
