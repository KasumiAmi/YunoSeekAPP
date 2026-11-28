package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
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
        val syncRepository: SyncRepository = mock()

        HandoffBootstrap(settings, syncRepository).ensureToken()

        verify(syncRepository, never()).createHandoffToken()
    }

    @Test
    fun missingTokenIsCreatedAndPersisted() = runTest {
        val settings: SettingsRepository = mock()
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))
        val syncRepository: SyncRepository = mock()
        whenever(syncRepository.createHandoffToken()).thenReturn("new-token")

        HandoffBootstrap(settings, syncRepository).ensureToken()

        verify(syncRepository).setHandoffToken("new-token")
        verify(settings).setHandoffToken("new-token")
    }

    @Test
    fun creationFailureDoesNotEscapeBootstrap() = runTest {
        val settings: SettingsRepository = mock()
        whenever(settings.settingsFlow).thenReturn(MutableStateFlow(Settings()))
        val syncRepository: SyncRepository = mock()
        whenever(syncRepository.createHandoffToken()).thenThrow(IllegalStateException("offline"))

        HandoffBootstrap(settings, syncRepository).ensureToken()

        verify(settings, never()).setHandoffToken(org.mockito.kotlin.any())
    }
}
