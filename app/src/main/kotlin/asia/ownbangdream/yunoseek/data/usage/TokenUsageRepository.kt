package asia.ownbangdream.yunoseek.data.usage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class TokenUsageRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "token_usage")
    private val store get() = context.dataStore

    private object Keys {
        val BUCKETS = stringPreferencesKey("buckets")
    }

    private val buckets: Flow<Map<String, TokenUsageSnapshot>> = store.data
        .map { TokenUsageCodec.decode(it[Keys.BUCKETS]) }
        .distinctUntilChanged()

    fun observe(token: String?): Flow<TokenUsageSnapshot> =
        buckets.map { values -> values[token] ?: TokenUsageSnapshot() }

    suspend fun add(token: String, delta: Long) {
        if (token.isBlank() || delta <= 0) return
        store.edit { preferences ->
            val values = TokenUsageCodec.decode(preferences[Keys.BUCKETS]).toMutableMap()
            val previous = values[token] ?: TokenUsageSnapshot()
            values[token] = previous.copy(
                totalTokens = (previous.totalTokens + delta).coerceAtLeast(previous.totalTokens),
                updatedAt = System.currentTimeMillis()
            )
            preferences[Keys.BUCKETS] = TokenUsageCodec.encode(values)
        }
    }
}
