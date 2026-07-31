// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/datastore/SettingsRepository.kt
package asia.ownbangdream.yunoseek.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 性能模式（spec 5.3 / 4.4）。
 *
 * `ThemeMode` 与 `Locale` 的权威定义分别在
 * `asia.ownbangdream.yunoseek.ui.theme.ThemeMode` 与
 * `asia.ownbangdream.yunoseek.i18n.Locale`，此处复用，避免重复。
 */
enum class PerformanceMode { GLASS, LITE, AUTO }

/**
 * 设置聚合数据类（spec 5.3）。
 */
data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val locale: Locale = Locale.ZH_CN,
    val currentProfileKey: String = "yuno",
    val reasoningEnabled: Boolean = false,
    val webSearchEnabled: Boolean = false,
    val reasoningEffort: String = "medium",
    val performanceMode: PerformanceMode = PerformanceMode.GLASS,
    val handoffToken: String? = null,
    val announcementSeen: String? = null,
    val firstLaunch: Boolean = true
)

/**
 * DataStore 包装，提供 Flow<Settings> 与 10 个 setter（spec 5.3）。
 *
 * @param context Android Context
 * @param name DataStore 文件名（默认 "settings"，测试可注入唯一名）
 */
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
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val HANDOFF_TOKEN = stringPreferencesKey("handoff_token")
        val ANNOUNCEMENT_SEEN = stringPreferencesKey("announcement_seen")
        val FIRST_LAUNCH = booleanPreferencesKey("first_launch")
    }

    open val settingsFlow: Flow<Settings> = store.data.map { prefs ->
        Settings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM) } ?: ThemeMode.SYSTEM,
            locale = prefs[Keys.LOCALE]?.let { runCatching { Locale.valueOf(it) }.getOrDefault(Locale.ZH_CN) } ?: Locale.ZH_CN,
            currentProfileKey = prefs[Keys.CURRENT_PROFILE_KEY] ?: "yuno",
            reasoningEnabled = prefs[Keys.REASONING_ENABLED] ?: false,
            webSearchEnabled = prefs[Keys.WEB_SEARCH_ENABLED] ?: false,
            reasoningEffort = prefs[Keys.REASONING_EFFORT] ?: "medium",
            performanceMode = prefs[Keys.PERFORMANCE_MODE]?.let { runCatching { PerformanceMode.valueOf(it) }.getOrDefault(PerformanceMode.GLASS) }
                ?: PerformanceMode.GLASS,
            handoffToken = prefs[Keys.HANDOFF_TOKEN],
            announcementSeen = prefs[Keys.ANNOUNCEMENT_SEEN],
            firstLaunch = prefs[Keys.FIRST_LAUNCH] ?: true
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

    open suspend fun setPerformanceMode(value: PerformanceMode) {
        store.edit { it[Keys.PERFORMANCE_MODE] = value.name }
    }

    open suspend fun setHandoffToken(value: String?) {
        store.edit {
            if (value == null) it.remove(Keys.HANDOFF_TOKEN)
            else it[Keys.HANDOFF_TOKEN] = value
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
}
