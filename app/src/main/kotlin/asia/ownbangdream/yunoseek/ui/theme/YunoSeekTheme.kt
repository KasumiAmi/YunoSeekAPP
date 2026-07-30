// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/theme/YunoSeekTheme.kt
package asia.ownbangdream.yunoseek.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * YunoSeek 主题入口（spec 8.2）。
 *
 * @param themeMode 主题模式
 * @param profileKey 角色标识
 * @param content 应用主题的 Compose 内容
 */
@Composable
fun YunoSeekTheme(
    themeMode: ThemeMode,
    profileKey: String,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val colorScheme = ThemeResolver.resolve(themeMode, profileKey, systemDark)
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
