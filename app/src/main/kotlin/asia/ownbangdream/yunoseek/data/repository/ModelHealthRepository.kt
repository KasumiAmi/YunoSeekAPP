package asia.ownbangdream.yunoseek.data.repository

import android.os.SystemClock
import asia.ownbangdream.yunoseek.data.remote.RetryPolicy
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.BillingCreditsWindowsDto
import asia.ownbangdream.yunoseek.data.remote.dto.ServerConfigDto
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ModelUsageState(
    val totalTokens: Long? = null,
    val totalCostCny: Double? = null,
    val hasLegacyEstimate: Boolean = false,
    val updatedAt: Long? = null,
    val route: ServiceRoute = ServiceRoute.UNKNOWN,
    val windows: BillingCreditsWindowsDto? = null,
    val rttMs: Long? = null,
    val measuringRtt: Boolean = false,
    val rttError: Boolean = false,
    val loading: Boolean = false,
    val error: Boolean = false
)

@Singleton
class ModelHealthRepository @Inject constructor(
    private val api: YunoSeekApi
) {

    private val _state = MutableStateFlow(ModelUsageState())
    private val refreshing = AtomicBoolean(false)
    private val pinging = AtomicBoolean(false)

    val state: StateFlow<ModelUsageState> = _state.asStateFlow()

    suspend fun refresh() {
        if (!refreshing.compareAndSet(false, true)) return
        _state.value = _state.value.copy(loading = true)
        try {
            val health = RetryPolicy.execute(maxAttempts = 2) { api.getModelHealth() }
            val quota = health.chatQuota
            _state.value = _state.value.copy(
                totalTokens = quota?.totalTokens,
                totalCostCny = quota?.totalCostCny,
                hasLegacyEstimate = quota?.hasLegacyEstimate ?: false,
                updatedAt = quota?.updatedAt,
                route = ServiceRoute.fromJson(health.chatRoute),
                windows = quota?.windows,
                loading = false,
                error = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            _state.value = _state.value.copy(loading = false, error = true)
        } finally {
            refreshing.set(false)
        }
    }

    /** Measure true client-to-node round-trip latency against `/api/connection-ping`. */
    suspend fun measureRttMs(): Long? {
        if (!pinging.compareAndSet(false, true)) return _state.value.rttMs
        _state.value = _state.value.copy(measuringRtt = true, rttError = false)
        return try {
            val startedNs = SystemClock.elapsedRealtimeNanos()
            val response = api.connectionPing()
            val elapsedMs = ((SystemClock.elapsedRealtimeNanos() - startedNs) / 1_000_000L)
                .coerceAtLeast(1L)
            if (response.isSuccessful) {
                _state.value = _state.value.copy(
                    rttMs = elapsedMs,
                    measuringRtt = false,
                    rttError = false
                )
                elapsedMs
            } else {
                _state.value = _state.value.copy(measuringRtt = false, rttError = true)
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            _state.value = _state.value.copy(measuringRtt = false, rttError = true)
            null
        } finally {
            pinging.set(false)
        }
    }

    suspend fun getServerConfig(): ServerConfigDto =
        RetryPolicy.execute(maxAttempts = 2) { api.getConfig() }
}
