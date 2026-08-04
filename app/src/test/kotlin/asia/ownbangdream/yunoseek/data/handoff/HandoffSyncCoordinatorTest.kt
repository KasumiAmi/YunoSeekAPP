package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

class HandoffSyncCoordinatorTest {

    @Test
    fun `blank token does not start a sync`() = runTest {
        val repository: ChatRepository = mock()

        HandoffSyncCoordinator(repository).syncIfReady(" ")

        verify(repository, never()).syncHandoff(any())
    }

    @Test
    fun `valid token syncs the current native snapshot`() = runTest {
        val repository: ChatRepository = mock()

        HandoffSyncCoordinator(repository).syncIfReady("SAJ49-MT2XN")

        verify(repository).syncHandoff("SAJ49-MT2XN")
        assertThat(true).isTrue()
    }
}
