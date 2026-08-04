package asia.ownbangdream.yunoseek.data.ip

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import asia.ownbangdream.yunoseek.data.remote.api.IpInfoApi
import asia.ownbangdream.yunoseek.data.remote.dto.IpInfoDto
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicBoolean

data class IpInfoState(
    val attribution: IpAttribution? = null,
    val fetchedAt: Long? = null,
    val loading: Boolean = false,
    val error: Boolean = false
)

@Serializable
private data class IpInfoCache(
    val dto: IpInfoDto,
    val fetchedAt: Long
)

@Singleton
class IpInfoRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val api: IpInfoApi
) {

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ip_info")
    private val store get() = context.dataStore
    private val refreshing = AtomicBoolean(false)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _state = MutableStateFlow(IpInfoState())
    val state: StateFlow<IpInfoState> = _state.asStateFlow()

    private object Keys {
        val CACHE = stringPreferencesKey("cache")
    }

    suspend fun refresh() {
        if (!refreshing.compareAndSet(false, true)) return
        try {
            loadCacheIfNeeded()
            _state.value = _state.value.copy(loading = true, error = false)
            val dto = api.getIpInfo()
            val fetchedAt = System.currentTimeMillis()
            store.edit { preferences ->
                preferences[Keys.CACHE] = json.encodeToString(IpInfoCache(dto, fetchedAt))
            }
            _state.value = IpInfoState(
                attribution = IpInfoMapper.map(dto),
                fetchedAt = fetchedAt,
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

    private suspend fun loadCacheIfNeeded() {
        if (_state.value.attribution != null) return
        val raw = store.data.first()[Keys.CACHE] ?: return
        val cache = runCatching {
            json.decodeFromString<IpInfoCache>(raw)
        }.getOrNull() ?: return
        _state.value = IpInfoState(
            attribution = IpInfoMapper.map(cache.dto),
            fetchedAt = cache.fetchedAt
        )
    }
}
