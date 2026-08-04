package asia.ownbangdream.yunoseek.data.repository

import asia.ownbangdream.yunoseek.data.remote.dto.ChatQuotaDto
import asia.ownbangdream.yunoseek.data.remote.dto.ModelHealthDto
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.kotlin.wheneverBlocking

@OptIn(ExperimentalCoroutinesApi::class)
class ModelUsageRepositoryTest {

    @Test
    fun successfulRefreshExposesServerQuota() = runTest {
        val chatRepository: ChatRepository = mock()
        whenever(chatRepository.getModelHealth()).thenReturn(
            ModelHealthDto(chatQuota = ChatQuotaDto(totalTokens = 1_234, updatedAt = 10))
        )
        val repository = ModelUsageRepository(chatRepository)

        repository.refresh()

        assertThat(repository.state.value.totalTokens).isEqualTo(1_234)
        assertThat(repository.state.value.updatedAt).isEqualTo(10)
        assertThat(repository.state.value.error).isFalse()
    }

    @Test
    fun successfulRefreshExposesCurrentChatRoute() = runTest {
        val chatRepository: ChatRepository = mock()
        whenever(chatRepository.getModelHealth()).thenReturn(
            ModelHealthDto(
                chatRoute = buildJsonObject { put("state", "fallback") }
            )
        )
        val repository = ModelUsageRepository(chatRepository)

        repository.refresh()

        assertThat(repository.state.value.route).isEqualTo(ServiceRoute.FALLBACK)
    }

    @Test
    fun failedRefreshKeepsLastSuccessfulQuotaAndMarksError() = runTest {
        val chatRepository: ChatRepository = mock()
        whenever(chatRepository.getModelHealth())
            .thenReturn(ModelHealthDto(chatQuota = ChatQuotaDto(totalTokens = 1_234)))
            .thenThrow(IllegalStateException("offline"))
        val repository = ModelUsageRepository(chatRepository)

        repository.refresh()
        repository.refresh()

        assertThat(repository.state.value.totalTokens).isEqualTo(1_234)
        assertThat(repository.state.value.error).isTrue()
    }

    @Test
    fun concurrentRefreshesOnlyCallTheServerOnce() = runTest {
        val chatRepository: ChatRepository = mock()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        wheneverBlocking { chatRepository.getModelHealth() }.doSuspendableAnswer {
            entered.complete(Unit)
            release.await()
            ModelHealthDto()
        }
        val repository = ModelUsageRepository(chatRepository)

        val first = launch { repository.refresh() }
        entered.await()
        val second = async { repository.refresh() }
        release.complete(Unit)
        first.join()
        second.await()

        verify(chatRepository, times(1)).getModelHealth()
    }
}
