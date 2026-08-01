// app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/I18n.kt
package asia.ownbangdream.yunoseek.i18n

/**
 * 支持的语言（spec 8.1）。
 */
enum class Locale(val code: String, val label: String) {
    ZH_CN("zh-CN", "简体中文"),
    ZH_HK("zh-HK", "繁體中文（港）"),
    ZH_TW("zh-TW", "繁體中文（台）"),
    JA_JP("ja-JP", "日本語");

    companion object {
        val ALL: List<Locale> = listOf(ZH_CN, ZH_HK, ZH_TW, JA_JP)

        fun fromCode(code: String): Locale? = ALL.firstOrNull { it.code == code }
    }
}

/**
 * i18n 引擎（spec 8.1）。
 *
 * - t(key, params)：翻译 + {name} 插值，缺失 key 回退到 ZH_CN
 * - setLocale(locale)：切换语言，触发 listener
 * - 线程安全：使用 volatile + synchronized
 */
object I18n {

    @Volatile
    private var currentLocale: Locale = Locale.ZH_CN

    private val listeners = mutableSetOf<() -> Unit>()

    fun setLocale(locale: Locale) {
        if (currentLocale != locale) {
            currentLocale = locale
            notifyListeners()
        }
    }

    fun getLocale(): Locale = currentLocale

    fun t(
        key: String,
        params: Map<String, String> = emptyMap(),
        locale: Locale = currentLocale
    ): String {
        val translations = Translations.dict[key] ?: return key

        val template = translations[locale] ?: translations[Locale.ZH_CN] ?: return key
        return if (params.isEmpty()) template else interpolate(template, params)
    }

    private fun interpolate(template: String, params: Map<String, String>): String {
        var result = template
        for ((name, value) in params) {
            result = result.replace("{$name}", value)
        }
        return result
    }

    fun addLocaleChangeListener(listener: () -> Unit) {
        synchronized(listeners) { listeners.add(listener) }
    }

    fun removeLocaleChangeListener(listener: () -> Unit) {
        synchronized(listeners) { listeners.remove(listener) }
    }

    private fun notifyListeners() {
        val snapshot = synchronized(listeners) { listeners.toList() }
        snapshot.forEach { it() }
    }
}
