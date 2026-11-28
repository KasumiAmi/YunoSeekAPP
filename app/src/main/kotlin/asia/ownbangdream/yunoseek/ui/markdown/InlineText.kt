package asia.ownbangdream.yunoseek.ui.markdown

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle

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
            withLink(
                LinkAnnotation.Url(
                    url = inline.url,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = style.linkColor,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                )
            ) {
                inline.inlines.forEach { appendInline(it, style) }
            }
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
