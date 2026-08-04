package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class HandoffBootstrapTest {

    @Test
    fun existingTokenDoesNotCreateAnotherToken() = runTest {
        val settings: SettingsRepository = mock()
        whenever(settings.settingsFlow).thenReturn(
            MutableStateFlow(Settings(handoffToken = "existing"))
        )
        val chatRepository: ChatRepository = mock()

        HandoffBootstrap(settings, chatRepository).ensureToken()

        verify(chatRepository, never()).createHandoffToken()
    }

    @Test
    fun missingTokenIsCreatedAndPersisted() = runTest {
        val settings: SettingsRepository = mock()
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))
        val chatRepository: ChatRepository = mock()
        whenever(chatRepository.createHandoffToken()).thenReturn("new-token")

        HandoffBootstrap(settings, chatRepository).ensureToken()

        verify(chatRepository).setHandoffToken("new-token")
        verify(settings).setHandoffToken("new-token")
    }

    @Test
    fun creationFailureDoesNotEscapeBootstrap() = runTest {
        val settings: SettingsRepository = mock()
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))
        val chatRepository: ChatRepository = mock()
        whenever(chatRepository.createHandoffToken()).thenThrow(IllegalStateException("offline"))

        HandoffBootstrap(settings, chatRepository).ensureToken()

        verify(settings, never()).setHandoffToken(org.mockito.kotlin.any())
    }
}
