package asia.ownbangdream.yunoseek.ui.markdown

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Markdown rendering style configuration.
 * Derived from MaterialTheme colors, aligned with RN ConversationView CSS.
 */
data class MarkdownStyle(
    val textColor: Color,
    val mutedColor: Color,
    val brandColor: Color,
    val codeBackground: Color,
    val codeBlockBackground: Color,
    val codeBlockTextColor: Color,
    val quoteBorderColor: Color,
    val quoteBackground: Color,
    val linkColor: Color,
    val tableBorderColor: Color,
    val tableHeaderBackground: Color,
    val fontSize: TextUnit = 15.sp,
    val lineHeight: TextUnit = 23.sp,
    val codeFontSize: TextUnit = 13.sp,
    val h1Size: TextUnit = 22.sp,
    val h2Size: TextUnit = 19.sp,
    val h3Size: TextUnit = 17.sp,
    val h4Size: TextUnit = 15.sp,
)

@Composable
@ReadOnlyComposable
fun rememberMarkdownStyle(): MarkdownStyle {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    return MarkdownStyle(
        textColor = scheme.onSurface,
        mutedColor = scheme.onSurfaceVariant,
        brandColor = scheme.primary,
        codeBackground = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.12f),
        codeBlockBackground = Color(0xFF1E1E2E),
        codeBlockTextColor = Color(0xFFCDD6F4),
        quoteBorderColor = Color.Gray.copy(alpha = 0.2f),
        quoteBackground = Color.Gray.copy(alpha = 0.05f),
        linkColor = scheme.primary,
        tableBorderColor = scheme.outline,
        tableHeaderBackground = Color.Gray.copy(alpha = 0.06f),
    )
}

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

/** Test-only default style. */
fun defaultTestStyle(): MarkdownStyle = MarkdownStyle(
    textColor = Color.Black,
    mutedColor = Color.Gray,
    brandColor = Color.Blue,
    codeBackground = Color.LightGray,
    codeBlockBackground = Color.DarkGray,
    codeBlockTextColor = Color.White,
    quoteBorderColor = Color.Gray,
    quoteBackground = Color.LightGray,
    linkColor = Color.Blue,
    tableBorderColor = Color.Gray,
    tableHeaderBackground = Color.LightGray,
)
