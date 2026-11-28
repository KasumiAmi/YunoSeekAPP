// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/datastore/SettingsRepository.kt
package asia.ownbangdream.yunoseek.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val locale: Locale = Locale.ZH_CN,
    val currentProfileKey: String = "yuno",
    val reasoningEnabled: Boolean = false,
    val webSearchEnabled: Boolean = false,
    val reasoningEffort: String = "medium",
    val dynamicColorEnabled: Boolean = false,
    val handoffToken: String? = null,
    val handoffDeletedConversations: Map<String, Long> = emptyMap(),
    val handoffMessageTombstones: Map<String, Long> = emptyMap(),
    val handoffCardFavoritesJson: String? = null,
    val handoffCardFavoritesUpdatedAt: Long? = null,
    val announcementSeen: String? = null,
    val firstLaunch: Boolean = true,
    val notificationPermissionPromptShown: Boolean = false,
    val skippedApkVersionCode: Int? = null
)

open class SettingsRepository(
    private val context: Context,
    private val name: String = "settings"
) {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = name)
    private val store get() = context.dataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LOCALE = stringPreferencesKey("locale")
        val CURRENT_PROFILE_KEY = stringPreferencesKey("current_profile_key")
        val REASONING_ENABLED = booleanPreferencesKey("reasoning_enabled")
        val WEB_SEARCH_ENABLED = booleanPreferencesKey("web_search_enabled")
        val REASONING_EFFORT = stringPreferencesKey("reasoning_effort")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val HANDOFF_TOKEN = stringPreferencesKey("handoff_token")
        val HANDOFF_DELETED_CONVERSATIONS = stringPreferencesKey("handoff_deleted_conversations")
        val HANDOFF_MESSAGE_TOMBSTONES = stringPreferencesKey("handoff_message_tombstones")
        val HANDOFF_CARD_FAVORITES_JSON = stringPreferencesKey("handoff_card_favorites_json")
        val HANDOFF_CARD_FAVORITES_UPDATED_AT = longPreferencesKey("handoff_card_favorites_updated_at")
        val ANNOUNCEMENT_SEEN = stringPreferencesKey("announcement_seen")
        val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
        val NOTIFICATION_PERMISSION_PROMPT_SHOWN =
            booleanPreferencesKey("notification_permission_prompt_shown")
        val SKIPPED_APK_VERSION_CODE = intPreferencesKey("skipped_apk_version_code")
    }

    private val tombstoneJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun decodeTombstones(raw: String?): Map<String, Long> =
        raw?.takeIf { it.isNotBlank() }?.let {
            runCatching { tombstoneJson.decodeFromString<Map<String, Long>>(it) }
                .getOrDefault(emptyMap())
        } ?: emptyMap()

    private fun encodeTombstones(value: Map<String, Long>): String =
        tombstoneJson.encodeToString(value)

    open val settingsFlow: Flow<Settings> = store.data.map { prefs ->
        Settings(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
            } ?: ThemeMode.SYSTEM,
            locale = prefs[Keys.LOCALE]?.let {
                runCatching { Locale.valueOf(it) }.getOrDefault(Locale.ZH_CN)
            } ?: Locale.ZH_CN,
            currentProfileKey = prefs[Keys.CURRENT_PROFILE_KEY] ?: "yuno",
            reasoningEnabled = prefs[Keys.REASONING_ENABLED] ?: false,
            webSearchEnabled = prefs[Keys.WEB_SEARCH_ENABLED] ?: false,
            reasoningEffort = prefs[Keys.REASONING_EFFORT] ?: "medium",
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
            handoffToken = prefs[Keys.HANDOFF_TOKEN],
            handoffDeletedConversations = decodeTombstones(prefs[Keys.HANDOFF_DELETED_CONVERSATIONS]),
            handoffMessageTombstones = decodeTombstones(prefs[Keys.HANDOFF_MESSAGE_TOMBSTONES]),
            handoffCardFavoritesJson = prefs[Keys.HANDOFF_CARD_FAVORITES_JSON],
            handoffCardFavoritesUpdatedAt = prefs[Keys.HANDOFF_CARD_FAVORITES_UPDATED_AT],
            announcementSeen = prefs[Keys.ANNOUNCEMENT_SEEN],
            firstLaunch = prefs[Keys.FIRST_LAUNCH] ?: true,
            notificationPermissionPromptShown =
                prefs[Keys.NOTIFICATION_PERMISSION_PROMPT_SHOWN] ?: false,
            skippedApkVersionCode = prefs[Keys.SKIPPED_APK_VERSION_CODE]
        )
    }

    open suspend fun setThemeMode(value: ThemeMode) {
        store.edit { it[Keys.THEME_MODE] = value.name }
    }

    open suspend fun setLocale(value: Locale) {
        store.edit { it[Keys.LOCALE] = value.name }
    }

    open suspend fun setCurrentProfileKey(value: String) {
        store.edit { it[Keys.CURRENT_PROFILE_KEY] = value }
    }

    open suspend fun setReasoningEnabled(value: Boolean) {
        store.edit { it[Keys.REASONING_ENABLED] = value }
    }

    open suspend fun setWebSearchEnabled(value: Boolean) {
        store.edit { it[Keys.WEB_SEARCH_ENABLED] = value }
    }

    open suspend fun setReasoningEffort(value: String) {
        store.edit { it[Keys.REASONING_EFFORT] = value }
    }

    open suspend fun setDynamicColorEnabled(value: Boolean) {
        store.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = value }
    }

    open suspend fun setHandoffToken(value: String?) {
        store.edit {
            if (value == null) it.remove(Keys.HANDOFF_TOKEN)
            else it[Keys.HANDOFF_TOKEN] = value
        }
    }

    open suspend fun markHandoffConversationDeleted(
        id: String,
        deletedAt: Long = System.currentTimeMillis()
    ) {
        val normalizedId = id.trim()
        if (normalizedId.isBlank()) return
        store.edit { preferences ->
            val current = decodeTombstones(preferences[Keys.HANDOFF_DELETED_CONVERSATIONS]).toMutableMap()
            current[normalizedId] = maxOf(current[normalizedId] ?: Long.MIN_VALUE, deletedAt)
            preferences[Keys.HANDOFF_DELETED_CONVERSATIONS] = encodeTombstones(
                current.entries
                    .sortedByDescending { it.value }
                    .take(MAX_HANDOFF_DELETIONS)
                    .associate { it.key to it.value }
            )
        }
    }

    open suspend fun clearHandoffConversationDeleted(id: String) {
        val normalizedId = id.trim()
        if (normalizedId.isBlank()) return
        store.edit { preferences ->
            val current = decodeTombstones(preferences[Keys.HANDOFF_DELETED_CONVERSATIONS]).toMutableMap()
            if (current.remove(normalizedId) != null) {
                preferences[Keys.HANDOFF_DELETED_CONVERSATIONS] = encodeTombstones(current)
            }
        }
    }

    open suspend fun markHandoffMessagesDeleted(
        ids: Iterable<String>,
        deletedAt: Long = System.currentTimeMillis()
    ) {
        val validIds = ids.map { it.trim() }.filter { it.isNotBlank() }
        if (validIds.isEmpty()) return
        store.edit { preferences ->
            val current = decodeTombstones(preferences[Keys.HANDOFF_MESSAGE_TOMBSTONES]).toMutableMap()
            for (id in validIds) {
                current[id] = maxOf(current[id] ?: Long.MIN_VALUE, deletedAt)
            }
            preferences[Keys.HANDOFF_MESSAGE_TOMBSTONES] = encodeTombstones(
                current.entries
                    .sortedByDescending { it.value }
                    .take(MAX_MESSAGE_TOMBSTONES)
                    .associate { it.key to it.value }
            )
        }
    }

    open suspend fun clearHandoffMessagesDeleted(ids: Iterable<String>) {
        val validIds = ids.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        if (validIds.isEmpty()) return
        store.edit { preferences ->
            val current = decodeTombstones(preferences[Keys.HANDOFF_MESSAGE_TOMBSTONES]).toMutableMap()
            var changed = false
            for (id in validIds) {
                if (current.remove(id) != null) changed = true
            }
            if (changed) {
                preferences[Keys.HANDOFF_MESSAGE_TOMBSTONES] = encodeTombstones(current)
            }
        }
    }

    open suspend fun updateHandoffCardFavorites(json: String?, updatedAt: Long?) {
        store.edit { preferences ->
            if (json == null) preferences.remove(Keys.HANDOFF_CARD_FAVORITES_JSON)
            else preferences[Keys.HANDOFF_CARD_FAVORITES_JSON] = json
            if (updatedAt == null) preferences.remove(Keys.HANDOFF_CARD_FAVORITES_UPDATED_AT)
            else preferences[Keys.HANDOFF_CARD_FAVORITES_UPDATED_AT] = updatedAt
        }
    }

    open suspend fun setAnnouncementSeen(value: String?) {
        store.edit {
            if (value == null) it.remove(Keys.ANNOUNCEMENT_SEEN)
            else it[Keys.ANNOUNCEMENT_SEEN] = value
        }
    }

    open suspend fun setFirstLaunch(value: Boolean) {
        store.edit { it[Keys.FIRST_LAUNCH] = value }
    }

    open suspend fun setNotificationPermissionPromptShown(value: Boolean) {
        store.edit { it[Keys.NOTIFICATION_PERMISSION_PROMPT_SHOWN] = value }
    }

    open suspend fun setSkippedApkVersionCode(value: Int?) {
        store.edit {
            if (value == null) it.remove(Keys.SKIPPED_APK_VERSION_CODE)
            else it[Keys.SKIPPED_APK_VERSION_CODE] = value
        }
    }

    private companion object {
        const val MAX_HANDOFF_DELETIONS = 256
        const val MAX_MESSAGE_TOMBSTONES = 500
    }
}
