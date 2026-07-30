// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/theme/ThemeResolver.kt
package asia.ownbangdream.yunoseek.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.Profiles

/**
 * 主题模式（spec 5.3 DataStore 设置）。
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * 主题解析器（spec 8.2）。
 *
 * 从角色品牌色 HSL 衍生完整 Material3 ColorScheme（light/dark 双模式）。
 */
object ThemeResolver {

    // User bubble backgrounds (from RN theme.ts)
    val userBubbleDark = Color(0xFF2D3A2E)
    val userBubbleLight = Color(0xFFE8F5E9)
    // Assistant bubble backgrounds (from RN theme.ts)
    val assistantBubbleDark = Color(0x0FFFFFFF)  // rgba(255,255,255,0.06)
    val assistantBubbleLight = Color(0x0A000000)  // rgba(0,0,0,0.04)

    /**
     * 解析 ColorScheme。
     *
     * @param themeMode 主题模式（SYSTEM/LIGHT/DARK）
     * @param profileKey 角色标识（miyako/yuno/ritsu/arale/nonoka）
     * @param systemDark 系统是否暗色模式（仅 themeMode=SYSTEM 时使用）
     */
    fun resolve(themeMode: ThemeMode, profileKey: String, systemDark: Boolean): ColorScheme {
        val profile = Profiles.getByKey(profileKey) ?: Profiles.MIYAKO
        val isDark = when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> systemDark
        }
        return resolveScheme(profile, isDark)
    }

    private fun resolveScheme(profile: Profile, isDark: Boolean): ColorScheme {
        val brand = Color(profile.themeColor)
        val hsl = rgbToHsl(brand)

        if (isDark) {
            return darkColorScheme(
                primary = hslToColor(hsl.copy(second = (hsl.second + 0.1f).coerceAtMost(1f))),
                onPrimary = Color.White,
                primaryContainer = hslToColor(hsl.copy(second = 0.3f, third = 0.4f)),
                onPrimaryContainer = Color.White,
                secondary = hslToColor(hsl.copy(first = (hsl.first + 30f) % 360f, second = 0.4f)),
                tertiary = hslToColor(hsl.copy(first = (hsl.first + 60f) % 360f, second = 0.4f)),
                background = Color(0xFF1D1F24),
                surface = Color(0xFF1D1F24),
                surfaceVariant = Color(0xFF1E2128),
                onBackground = Color(0xFFE8EAED),
                onSurface = Color(0xFFE8EAED),
                onSurfaceVariant = Color(0xFF9AA0A6),
                error = Color(0xFFEF4444)
            )
        } else {
            return lightColorScheme(
                primary = brand,
                onPrimary = Color.White,
                primaryContainer = hslToColor(hsl.copy(second = 0.85f, third = 0.9f)),
                onPrimaryContainer = hslToColor(hsl.copy(second = 0.2f, third = 0.25f)),
                secondary = hslToColor(hsl.copy(first = (hsl.first + 30f) % 360f, second = 0.6f)),
                tertiary = hslToColor(hsl.copy(first = (hsl.first + 60f) % 360f, second = 0.6f)),
                background = Color(0xFFF5F6F8),
                surface = Color(0xFFF5F6F8),
                surfaceVariant = Color(0xFFEBEBED),
                onBackground = Color(0xFF1A1A2E),
                onSurface = Color(0xFF1A1A2E),
                onSurfaceVariant = Color(0xFF6B7280),
                error = Color(0xFFEF4444)
            )
        }
    }

    private fun rgbToHsl(color: Color): Triple<Float, Float, Float> {
        val r = color.red
        val g = color.green
        val b = color.blue

        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min

        val l = (max + min) / 2f

        if (delta == 0f) return Triple(0f, 0f, l)

        val s = if (l > 0.5f) delta / (2f - max - min) else delta / (max + min)

        val h = when (max) {
            r -> ((g - b) / delta) % 6f
            g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        }
        val hue = (h * 60f).let { if (it < 0) it + 360f else it }

        return Triple(hue, s, l)
    }

    private fun hslToColor(hsl: Triple<Float, Float, Float>): Color {
        val (h, s, l) = hsl
        val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f

        val (r, g, b) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        return Color(r + m, g + m, b + m)
    }
}
