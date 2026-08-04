package asia.ownbangdream.yunoseek.ui.markdown

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt

private const val ASSET_BASE_URL = "file:///android_asset/"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MathWebView(
    latex: String,
    inline: Boolean,
    modifier: Modifier = Modifier
) {
    val html = remember(latex, inline) {
        buildMathHtml(latex, inline)
    }
    KaTeXWebView(html = html, modifier = modifier)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun InlineMathWebView(
    inlines: List<MdInline>,
    style: MarkdownStyle,
    modifier: Modifier = Modifier,
    bold: Boolean = false
) {
    val html = remember(inlines, style, bold) {
        buildInlineMathHtml(inlines, style, bold)
    }
    val uriHandler = LocalUriHandler.current
    KaTeXWebView(
        html = html,
        modifier = modifier,
        onLinkClick = uriHandler::openUri
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun KaTeXWebView(
    html: String,
    modifier: Modifier,
    onLinkClick: ((String) -> Unit)? = null
) {
    AndroidView(
        modifier = modifier.heightIn(min = 24.dp),
        factory = { context ->
            LocalMathWebView(context).apply {
                settings.javaScriptEnabled = true
                settings.allowFileAccess = true
                settings.loadWithOverviewMode = false
                settings.useWideViewPort = false
                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        if (request.isForMainFrame) {
                            onLinkClick?.invoke(request.url.toString())
                            return onLinkClick != null
                        }
                        return false
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        view.post {
                            // Software-layer WebView may finish laying out KaTeX without
                            // invalidating the Android view. Request both passes so the
                            // rendered glyphs are composited into the message bubble.
                            view.requestLayout()
                            view.invalidate()
                            view.postInvalidateOnAnimation()
                            view.postDelayed({
                                if (!view.isAttachedToWindow) return@postDelayed

                                // A transparent WebView can still keep the software
                                // compositor's first frame stale on Android 16. This
                                // harmless style/layout pass wakes that compositor.
                                view.evaluateJavascript(
                                    "document.body.style.backgroundColor = 'rgba(255,255,255,0.01)'; document.body.offsetHeight;",
                                    null
                                )
                                view.invalidate()
                                view.postInvalidateOnAnimation()
                            }, 250L)
                        }
                    }
                }
                loadMathHtml(html)
            }
        },
        update = { webView ->
            // AndroidView.update runs for unrelated Compose recompositions. Reloading a
            // WebView on every pass can race Chromium's IO thread and crash on Android 16.
            if (webView.tag != html) {
                webView.loadMathHtml(html)
            }
        }
    )
}

private fun WebView.loadMathHtml(html: String) {
    tag = html
    loadDataWithBaseURL(
        ASSET_BASE_URL,
        html,
        "text/html",
        "UTF-8",
        null
    )
}

private class LocalMathWebView(context: Context) : WebView(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)

        val contentHeightPx = (contentHeight * scale).roundToInt()
        if (contentHeightPx > 0) {
            val desiredHeight = contentHeightPx + paddingTop + paddingBottom
            setMeasuredDimension(
                measuredWidth,
                View.resolveSize(desiredHeight, heightMeasureSpec)
            )
        }
    }
}

private data class MathRenderSpec(
    val id: String,
    val latex: String,
    val displayMode: Boolean
)

internal fun buildMathHtml(latex: String, inline: Boolean): String {
    val container = if (inline) {
        "<span id=\"math\"></span>"
    } else {
        "<div id=\"math\" class=\"math-block\"></div>"
    }
    return buildKaTeXDocument(
        body = container,
        // Android 16's software WebView can rasterize KaTeX's display-mode
        // wrapper as a one-pixel mark. Keep the block layout in CSS while
        // rendering the stable inline KaTeX glyphs inside that block.
        formulas = listOf(MathRenderSpec("math", latex, displayMode = false)),
        inline = inline
    )
}

internal fun buildInlineMathHtml(
    inlines: List<MdInline>,
    style: MarkdownStyle = defaultTestStyle(),
    bold: Boolean = false
): String {
    val formulas = mutableListOf<MathRenderSpec>()
    val inlineBody = buildString {
        inlines.forEach { appendInlineHtml(it, formulas, this) }
    }
    val body = if (bold) "<strong>$inlineBody</strong>" else inlineBody
    return buildKaTeXDocument(
        body = body,
        formulas = formulas,
        inline = true,
        style = style
    )
}

private fun buildKaTeXDocument(
    body: String,
    formulas: List<MathRenderSpec>,
    inline: Boolean,
    style: MarkdownStyle = defaultTestStyle()
): String {
    val formulaScript = formulas.joinToString(",\n") { formula ->
        "[${jsString(formula.id)}, ${jsString(formula.latex)}, ${formula.displayMode}]"
    }
    // WebView measurement is unreliable for an auto-sized inline-block body on Android.
    // A full-width block gives both display math and mixed inline content a stable layout box.
    val bodyDisplay = "block"
    val width = "100%"

    return """
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
    <link rel="stylesheet" href="file:///android_asset/katex/katex.min.css">
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        html, body {
            background: transparent;
            width: $width;
            max-width: 100%;
            overflow: hidden;
        }
        body {
            display: $bodyDisplay;
            color: ${style.textColor.toCssRgba()};
            font-family: sans-serif;
            font-size: ${style.fontSize.value}px;
            line-height: ${style.lineHeight.value}px;
            overflow-wrap: anywhere;
            padding: 2px 0;
        }
        a {
            color: ${style.linkColor.toCssRgba()};
            text-decoration: underline;
        }
        code {
            background: ${style.codeBackground.toCssRgba()};
            font-family: monospace;
            padding: 0 2px;
        }
        .katex {
            font-size: 1em !important;
        }
        .math-block {
            display: block;
            width: 100%;
            text-align: center;
            padding: 4px 0;
        }
        .katex-display {
            margin: 0 !important;
            padding: 4px 0 !important;
        }
    </style>
</head>
<body>
$body
<script src="file:///android_asset/katex/katex.min.js"></script>
<script>
    (function() {
        const formulas = [
$formulaScript
        ];
        formulas.forEach(function(formula) {
            const element = document.getElementById(formula[0]);
            if (!element) return;
            try {
                katex.render(formula[1], element, {
                    displayMode: formula[2],
                    throwOnError: false,
                    output: 'html',
                    strict: false
                });
            } catch (error) {
                element.textContent = formula[1];
            }
        });
    })();
</script>
</body>
</html>
    """.trimIndent()
}

private fun appendInlineHtml(
    inline: MdInline,
    formulas: MutableList<MathRenderSpec>,
    builder: StringBuilder
) {
    when (inline) {
        is MdInline.Text -> builder.append(escapeHtml(inline.text))
        is MdInline.Emphasis -> {
            builder.append("<em>")
            inline.inlines.forEach { appendInlineHtml(it, formulas, builder) }
            builder.append("</em>")
        }
        is MdInline.Strong -> {
            builder.append("<strong>")
            inline.inlines.forEach { appendInlineHtml(it, formulas, builder) }
            builder.append("</strong>")
        }
        is MdInline.Code -> {
            builder.append("<code>")
                .append(escapeHtml(inline.code))
                .append("</code>")
        }
        is MdInline.Link -> {
            builder.append("<a href=\"")
                .append(escapeHtml(inline.url))
                .append("\">")
            inline.inlines.forEach { appendInlineHtml(it, formulas, builder) }
            builder.append("</a>")
        }
        is MdInline.Image -> {
            builder.append("<span>")
                .append(escapeHtml("[${inline.alt}]"))
                .append("</span>")
        }
        is MdInline.LineBreak -> {
            builder.append(if (inline.hard) "<br>" else " ")
        }
        is MdInline.MathInline -> {
            val id = "math-${formulas.size}"
            formulas += MathRenderSpec(id, inline.latex, displayMode = false)
            builder.append("<span id=\"")
                .append(id)
                .append("\"></span>")
        }
        is MdInline.HtmlInline -> builder.append(escapeHtml(inline.html))
    }
}

private fun escapeHtml(value: String): String = value
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&#39;")

private fun jsString(value: String): String = buildString {
    append('"')
    value.forEach { character ->
        when (character) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\u2028' -> append("\\u2028")
            '\u2029' -> append("\\u2029")
            '<' -> append("\\u003C")
            '>' -> append("\\u003E")
            '&' -> append("\\u0026")
            else -> append(character)
        }
    }
    append('"')
}

private fun Color.toCssRgba(): String {
    fun channel(value: Float): Int = (value.coerceIn(0f, 1f) * 255f).roundToInt()
    return "rgba(${channel(red)}, ${channel(green)}, ${channel(blue)}, $alpha)"
}
