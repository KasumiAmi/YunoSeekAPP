package asia.ownbangdream.yunoseek.data.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import asia.ownbangdream.yunoseek.data.remote.dto.AuthAccountDto
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Private app-local persistence for the YunoSeek server session. */
open class AuthSessionRepository(
    private val context: Context,
    private val name: String = "auth_session"
) {

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = name)
    private val store get() = context.dataStore
    private val sessionKey = stringPreferencesKey("session")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val _lastError = MutableStateFlow<String?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cachedToken = AtomicReference<String?>(null)
    private val tokenHydrated = AtomicBoolean(false)

    init {
        scope.launch {
            val initial = runCatching { session.first() }.getOrNull()
            if (tokenHydrated.compareAndSet(false, true)) {
                cachedToken.set(initial?.accessToken?.trim()?.takeIf { it.isNotEmpty() })
            }
        }
    }

    open val session: Flow<AuthSession?> = store.data.map { preferences ->
        preferences[sessionKey]?.let { raw ->
            runCatching { json.decodeFromString<AuthSession>(raw) }.getOrNull()
        }
    }

    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    /**
     * Returns the cached server session token without blocking OkHttp threads.
     * Only performs a one-time cold-start DataStore read if background hydration has not finished yet.
     */
    open fun currentAccessToken(): String? {
        if (!tokenHydrated.get()) {
            val loaded = runCatching {
                runBlocking(Dispatchers.IO) { session.first() }
            }.getOrNull()
            if (tokenHydrated.compareAndSet(false, true)) {
                cachedToken.set(loaded?.accessToken?.trim()?.takeIf { it.isNotEmpty() })
            }
        }
        return cachedToken.get()
    }

    open suspend fun save(value: AuthSession) {
        cachedToken.set(value.accessToken.trim().takeIf { it.isNotEmpty() })
        tokenHydrated.set(true)
        store.edit { preferences ->
            preferences[sessionKey] = json.encodeToString(value)
        }
    }

    open suspend fun clear() {
        cachedToken.set(null)
        tokenHydrated.set(true)
        store.edit { preferences -> preferences.remove(sessionKey) }
    }

    open fun setError(message: String?) {
        _lastError.value = message?.trim()?.takeIf { it.isNotEmpty() }
    }

    open fun clearError() {
        _lastError.value = null
    }

    /** Keep the server token while refreshing public account metadata. */
    open suspend fun updateAccount(account: AuthAccountDto) {
        val current = session.first() ?: return
        save(
            current.copy(
                accountId = account.id.ifBlank { current.accountId },
                displayName = account.displayName,
                avatarUrl = account.avatarUrl,
                provider = account.providers.firstOrNull().orEmpty().ifBlank { current.provider },
                providers = account.providers
            )
        )
    }
}
