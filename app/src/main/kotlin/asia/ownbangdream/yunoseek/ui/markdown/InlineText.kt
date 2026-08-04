package asia.ownbangdream.yunoseek.ui.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle

/**
 * Converts a list of [MdInline] nodes into an [AnnotatedString] using the
 * provided [style]. Pure function — no Composable dependency.
 *
 * Conversion rules:
 * - [MdInline.Text]        → append text directly.
 * - [MdInline.Emphasis]    → italic SpanStyle, recurse children.
 * - [MdInline.Strong]      → bold SpanStyle, recurse children.
 * - [MdInline.Code]        → monospace + [MarkdownStyle.codeBackground] SpanStyle.
 * - [MdInline.Link]        → push "URL" annotation, [MarkdownStyle.linkColor]
 *                            + underline SpanStyle, recurse children, pop.
 * - [MdInline.Image]       → italic muted text showing "[alt]".
 * - [MdInline.LineBreak]   → "\n" if hard, " " if soft.
 * - [MdInline.MathInline]  → legacy monospace fallback; math-bearing blocks are
 *                            routed to the local KaTeX WebView by MarkdownRenderer.
 * - [MdInline.HtmlInline]  → append raw html.
 */
fun inlineToAnnotatedString(
    inlines: List<MdInline>,
    style: MarkdownStyle = defaultTestStyle()
): AnnotatedString = buildAnnotatedString {
    inlines.forEach { appendInline(it, style) }
}

internal fun containsMath(inlines: List<MdInline>): Boolean = inlines.any { inline ->
    when (inline) {
        is MdInline.MathInline -> true
        is MdInline.Emphasis -> containsMath(inline.inlines)
        is MdInline.Strong -> containsMath(inline.inlines)
        is MdInline.Link -> containsMath(inline.inlines)
        else -> false
    }
}

private fun AnnotatedString.Builder.appendInline(
    inline: MdInline,
    style: MarkdownStyle
) {
    when (inline) {
        is MdInline.Text -> append(inline.text)

        is MdInline.Emphasis -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
            inline.inlines.forEach { appendInline(it, style) }
        }

        is MdInline.Strong -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            inline.inlines.forEach { appendInline(it, style) }
        }

        is MdInline.Code -> withStyle(
            SpanStyle(
                fontFamily = FontFamily.Monospace,
                background = style.codeBackground
            )
        ) {
            append(inline.code)
        }

        is MdInline.Link -> {
            pushStringAnnotation("URL", inline.url)
            withStyle(
                SpanStyle(
                    color = style.linkColor,
                    textDecoration = TextDecoration.Underline
                )
            ) {
                inline.inlines.forEach { appendInline(it, style) }
            }
            pop()
        }

        is MdInline.Image -> withStyle(
            SpanStyle(
                fontStyle = FontStyle.Italic,
                color = style.mutedColor
            )
        ) {
            append("[${inline.alt}]")
        }

        is MdInline.LineBreak -> append(if (inline.hard) "\n" else " ")

        is MdInline.MathInline -> withStyle(
            SpanStyle(
                fontFamily = FontFamily.Monospace,
                color = style.brandColor
            )
        ) {
            append(inline.latex)
        }

        is MdInline.HtmlInline -> append(inline.html)
    }
}
