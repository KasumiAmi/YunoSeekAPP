package asia.ownbangdream.yunoseek.ui.markdown

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Markdown rendering style configuration derived from Material 3 theme color and typography roles.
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
    val fontSize: TextUnit = 16.sp,
    val lineHeight: TextUnit = 24.sp,
    val codeFontSize: TextUnit = 13.sp,
    val h1Size: TextUnit = 24.sp,
    val h2Size: TextUnit = 20.sp,
    val h3Size: TextUnit = 18.sp,
    val h4Size: TextUnit = 16.sp,
)

@Composable
@ReadOnlyComposable
fun rememberMarkdownStyle(): MarkdownStyle {
    val scheme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    return MarkdownStyle(
        textColor = scheme.onSurface,
        mutedColor = scheme.onSurfaceVariant,
        brandColor = scheme.primary,
        codeBackground = scheme.surfaceContainerHighest,
        codeBlockBackground = Color(0xFF1E1E2E),
        codeBlockTextColor = Color(0xFFCDD6F4),
        quoteBorderColor = scheme.primary.copy(alpha = 0.45f),
        quoteBackground = scheme.surfaceContainerLow,
        linkColor = scheme.primary,
        tableBorderColor = scheme.outlineVariant,
        tableHeaderBackground = scheme.surfaceContainerHigh,
        fontSize = typography.bodyLarge.fontSize,
        lineHeight = typography.bodyLarge.lineHeight,
        codeFontSize = 13.sp,
        h1Size = typography.headlineSmall.fontSize,
        h2Size = typography.titleLarge.fontSize,
        h3Size = typography.titleMedium.fontSize,
        h4Size = typography.titleSmall.fontSize,
    )
}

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
