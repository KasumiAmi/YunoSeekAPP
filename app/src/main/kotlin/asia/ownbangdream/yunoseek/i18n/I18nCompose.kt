// app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/I18nCompose.kt
package asia.ownbangdream.yunoseek.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Compose 集成：观察 locale 变化，自动 recompose（spec 8.1）。
 */
@Composable
fun rememberLocale(): Locale {
    var locale by remember { mutableStateOf(I18n.getLocale()) }
    DisposableEffect(Unit) {
        val listener = { locale = I18n.getLocale() }
        I18n.addLocaleChangeListener(listener)
        onDispose { I18n.removeLocaleChangeListener(listener) }
    }
    return locale
}

/**
 * Composable t()：翻译 + 插值，观察 locale 变化（spec 8.1）。
 */
@Composable
fun t(key: String, params: Map<String, String> = emptyMap()): String {
    rememberLocale() // 观察 locale 变化触发 recompose
    return I18n.t(key, params, I18n.getLocale())
}
