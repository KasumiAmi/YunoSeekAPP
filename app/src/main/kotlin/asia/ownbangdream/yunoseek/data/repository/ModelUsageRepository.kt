package asia.ownbangdream.yunoseek.data.repository

import javax.inject.Singleton
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ModelUsageState(
    val totalTokens: Long? = null,
    val updatedAt: Long? = null,
    val route: ServiceRoute = ServiceRoute.UNKNOWN,
    val loading: Boolean = false,
    val error: Boolean = false
)

@Singleton
class ModelUsageRepository @Inject constructor(
    private val chatRepository: ChatRepository
) {

    private val _state = MutableStateFlow(ModelUsageState())
    private val refreshing = AtomicBoolean(false)

    val state: StateFlow<ModelUsageState> = _state.asStateFlow()

    suspend fun refresh() {
        if (!refreshing.compareAndSet(false, true)) return
        _state.value = _state.value.copy(loading = true)
        try {
            val health = chatRepository.getModelHealth()
            val quota = health.chatQuota
            _state.value = ModelUsageState(
                totalTokens = quota?.totalTokens,
                updatedAt = quota?.updatedAt,
                route = ServiceRoute.fromJson(health.chatRoute),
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
}
