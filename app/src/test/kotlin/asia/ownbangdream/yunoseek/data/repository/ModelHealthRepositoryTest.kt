package asia.ownbangdream.yunoseek.data.repository

import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.BillingCreditsWindowsDto
import asia.ownbangdream.yunoseek.data.remote.dto.BillingWindowDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatQuotaDto
import asia.ownbangdream.yunoseek.data.remote.dto.ModelHealthDto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.ResponseBody.Companion.toResponseBody
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.doSuspendableAnswer
import org.mockito.kotlin.mock
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.mockito.kotlin.wheneverBlocking
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModelHealthRepositoryTest {

    @Test
    fun successfulRefreshExposesServerQuotaAndWindows() = runTest {
        val api: YunoSeekApi = mock()
        whenever(api.getModelHealth()).thenReturn(
            ModelHealthDto(
                chatQuota = ChatQuotaDto(
                    totalTokens = 1_234_567L,
                    totalCostCny = 12.34,
                    updatedAt = 10L,
                    windows = BillingCreditsWindowsDto(
                        remainingPercent = 82.5,
                        fiveHour = BillingWindowDto(remainingPercent = 90.0, resetAt = 2000L),
                        weekly = BillingWindowDto(remainingPercent = 82.5, resetAt = 9000L)
                    )
                )
            )
        )
        val repository = ModelHealthRepository(api)

        repository.refresh()

        assertThat(repository.state.value.totalTokens).isEqualTo(1_234_567L)
        assertThat(repository.state.value.totalCostCny).isEqualTo(12.34)
        assertThat(repository.state.value.updatedAt).isEqualTo(10L)
        assertThat(repository.state.value.windows?.fiveHour?.remainingPercent).isEqualTo(90.0)
        assertThat(repository.state.value.windows?.weekly?.remainingPercent).isEqualTo(82.5)
        assertThat(repository.state.value.error).isFalse()
    }

    @Test
    fun successfulRefreshExposesCurrentChatRoute() = runTest {
        val api: YunoSeekApi = mock()
        whenever(api.getModelHealth()).thenReturn(
            ModelHealthDto(
                chatRoute = buildJsonObject { put("state", "fallback") }
            )
        )
        val repository = ModelHealthRepository(api)

        repository.refresh()

        assertThat(repository.state.value.route).isEqualTo(ServiceRoute.FALLBACK)
    }

    @Test
    fun failedRefreshKeepsLastSuccessfulQuotaAndMarksError() = runTest {
        val api: YunoSeekApi = mock()
        whenever(api.getModelHealth())
            .thenReturn(ModelHealthDto(chatQuota = ChatQuotaDto(totalTokens = 1_234L)))
            .thenThrow(IllegalStateException("offline"))
            .thenThrow(IllegalStateException("offline"))
        val repository = ModelHealthRepository(api)

        repository.refresh()
        repository.refresh()

        assertThat(repository.state.value.totalTokens).isEqualTo(1_234L)
        assertThat(repository.state.value.error).isTrue()
    }

    @Test
    fun concurrentRefreshesOnlyCallTheServerOnce() = runTest {
        val api: YunoSeekApi = mock()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        wheneverBlocking { api.getModelHealth() }.doSuspendableAnswer {
            entered.complete(Unit)
            release.await()
            ModelHealthDto()
        }
        val repository = ModelHealthRepository(api)

        val first = launch { repository.refresh() }
        entered.await()
        val second = async { repository.refresh() }
        release.complete(Unit)
        first.join()
        second.await()

        verify(api, times(1)).getModelHealth()
    }

    @Test
    fun measureRttMsRecordsPositiveLatencyOnSuccess() = runTest {
        val api: YunoSeekApi = mock()
        whenever(api.connectionPing()).thenReturn(Response.success(Unit))
        val repository = ModelHealthRepository(api)

        val rtt = repository.measureRttMs()

        assertThat(rtt).isNotNull().isGreaterThanOrEqualTo(1L)
        assertThat(repository.state.value.rttMs).isEqualTo(rtt)
        assertThat(repository.state.value.rttError).isFalse()
    }

    @Test
    fun measureRttMsSetsRttErrorOnHttpFailure() = runTest {
        val api: YunoSeekApi = mock()
        whenever(api.connectionPing()).thenReturn(
            Response.error(503, "unavailable".toResponseBody(null))
        )
        val repository = ModelHealthRepository(api)

        val rtt = repository.measureRttMs()

        assertThat(rtt).isNull()
        assertThat(repository.state.value.rttError).isTrue()
    }
}
