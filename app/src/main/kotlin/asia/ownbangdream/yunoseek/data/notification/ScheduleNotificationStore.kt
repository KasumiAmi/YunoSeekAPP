package asia.ownbangdream.yunoseek.data.notification

import android.content.Context
import asia.ownbangdream.yunoseek.i18n.Locale

class ScheduleNotificationStore(
    context: Context,
    name: String = DEFAULT_PREFERENCES_NAME
) {
    private val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun save(plan: ScheduleNotificationPlan) {
        preferences.edit()
            .putLong(KEY_TARGET_AT_MS, plan.targetAtMs)
            .putInt(KEY_EPISODE_NUMBER, plan.episodeNumber)
            .putString(KEY_EPISODE_TITLE_ZH, plan.episodeTitleZh)
            .putString(KEY_EPISODE_TITLE_JA, plan.episodeTitleJa)
            .putString(KEY_PROFILE_KEY, plan.profileKey)
            .putString(KEY_LOCALE, plan.locale.name)
            .apply()
    }

    fun load(): ScheduleNotificationPlan? {
        val targetAtMs = preferences.getLong(KEY_TARGET_AT_MS, 0L)
        val episodeNumber = preferences.getInt(KEY_EPISODE_NUMBER, 0)
        val profileKey = preferences.getString(KEY_PROFILE_KEY, null).orEmpty()
        val locale = preferences.getString(KEY_LOCALE, null)
            ?.let { runCatching { Locale.valueOf(it) }.getOrNull() }
        if (targetAtMs <= 0L || episodeNumber <= 0 || profileKey.isBlank() || locale == null) {
            return null
        }
        return ScheduleNotificationPlan(
            targetAtMs = targetAtMs,
            episodeNumber = episodeNumber,
            episodeTitleZh = preferences.getString(KEY_EPISODE_TITLE_ZH, null),
            episodeTitleJa = preferences.getString(KEY_EPISODE_TITLE_JA, null),
            profileKey = profileKey,
            locale = locale
        )
    }

    fun clear() {
        preferences.edit().clear().apply()
    }

    fun markNotified(targetAtMs: Long) {
        preferences.edit().putLong(KEY_NOTIFIED_TARGET_AT_MS, targetAtMs).apply()
    }

    fun wasNotified(targetAtMs: Long): Boolean =
        preferences.getLong(KEY_NOTIFIED_TARGET_AT_MS, 0L) == targetAtMs

    private companion object {
        const val DEFAULT_PREFERENCES_NAME = "schedule_notification"
        const val KEY_TARGET_AT_MS = "target_at_ms"
        const val KEY_EPISODE_NUMBER = "episode_number"
        const val KEY_EPISODE_TITLE_ZH = "episode_title_zh"
        const val KEY_EPISODE_TITLE_JA = "episode_title_ja"
        const val KEY_PROFILE_KEY = "profile_key"
        const val KEY_LOCALE = "locale"
        const val KEY_NOTIFIED_TARGET_AT_MS = "notified_target_at_ms"
    }
}
