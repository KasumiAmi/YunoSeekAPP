package asia.ownbangdream.yunoseek.ui.profile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private const val MIN_READABLE_CONTRAST = 4.0f

internal fun profileAccentContentColor(
    profile: Profile?,
    isDark: Boolean,
    surface: Color,
    fallback: Color
): Color {
    profile ?: return fallback
    val candidate = if (isDark) Color(profile.themeContrast) else Color(profile.themeReadable)
    return if (colorContrastRatio(candidate, surface) >= MIN_READABLE_CONTRAST) {
        candidate
    } else {
        fallback
    }
}

internal fun colorContrastRatio(first: Color, second: Color): Float {
    val firstLuminance = first.luminance()
    val secondLuminance = second.luminance()
    val brightest = maxOf(firstLuminance, secondLuminance)
    val darkest = minOf(firstLuminance, secondLuminance)
    return (brightest + 0.05f) / (darkest + 0.05f)
}
