package asia.ownbangdream.yunoseek.ui.markdown

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.util.ArrayDeque
import kotlin.math.roundToInt

private const val ASSET_BASE_URL = "file:///android_asset/"
private const val MAX_POOLED_WEBVIEWS = 8

internal data class MathRenderPayload(
    val signature: String,
    val bodyHtml: String,
    val formulasJson: String,
    val textColorCss: String,
    val linkColorCss: String,
    val codeBgCss: String,
    val fontSizePx: Float,
    val lineHeightPx: Float
)

/**
 * Bounded pool of pre-warmed software KaTeX WebViews to avoid per-bubble WebView initialization
 * overhead and leaks when scrolling long math-heavy conversations.
 */
object MathWebViewPool {
    private val pool = ArrayDeque<PooledMathWebView>()

    @Synchronized
    internal fun acquire(context: Context): PooledMathWebView {
        val reused = if (pool.isNotEmpty()) pool.removeFirst() else null
        return reused ?: createWebView(context.applicationContext)
    }

    @Synchronized
    internal fun release(view: PooledMathWebView) {
        view.onLinkClick = null
        (view.parent as? ViewGroup)?.removeView(view)
        view.clearRender()
        if (pool.size < MAX_POOLED_WEBVIEWS) {
            pool.addLast(view)
        } else {
            view.destroy()
        }
    }

    @Synchronized
    fun clear() {
        while (pool.isNotEmpty()) {
            pool.removeFirst().destroy()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(appContext: Context): PooledMathWebView =
        PooledMathWebView(appContext)
}

internal class MathHeightBridge(
    private val onHeightPx: (Int) -> Unit
) {
    @JavascriptInterface
    fun reportHeight(cssHeightPx: Double) {
        if (cssHeightPx > 0.0) {
            onHeightPx(cssHeightPx.roundToInt())
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
internal class PooledMathWebView(context: Context) : WebView(context) {
    var onLinkClick: ((String) -> Unit)? = null
    var shellLoaded: Boolean = false
    var pendingPayload: MathRenderPayload? = null
    var renderedSignature: String? = null
    private var reportedCssHeightPx: Int = 0

    init {
        settings.javaScriptEnabled = true
        settings.allowFileAccess = true
        settings.loadWithOverviewMode = false
        settings.useWideViewPort = false
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        addJavascriptInterface(
            MathHeightBridge { height ->
                post {
                    if (reportedCssHeightPx != height) {
                        reportedCssHeightPx = height
                        requestLayout()
                        invalidate()
                        postInvalidateOnAnimation()
                    }
                }
            },
            "YunoMathBridge"
        )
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
                shellLoaded = true
                pendingPayload?.let { applyPayload(it) }
            }
        }
        loadDataWithBaseURL(
            ASSET_BASE_URL,
            buildKaTeXShellHtml(),
            "text/html",
            "UTF-8",
            null
        )
    }

    fun render(payload: MathRenderPayload) {
        if (renderedSignature == payload.signature) return
        pendingPayload = payload
        if (shellLoaded) {
            applyPayload(payload)
        }
    }

    fun clearRender() {
        pendingPayload = null
        renderedSignature = null
        reportedCssHeightPx = 0
        if (shellLoaded) {
            evaluateJavascript("if (window.clearYunoMath) window.clearYunoMath();", null)
        }
    }

    private fun applyPayload(payload: MathRenderPayload) {
        renderedSignature = payload.signature
        val script = "window.renderYunoMath && window.renderYunoMath(" +
            "${jsString(payload.bodyHtml)}, " +
            "${payload.formulasJson}, " +
            "${jsString(payload.textColorCss)}, " +
            "${jsString(payload.linkColorCss)}, " +
            "${jsString(payload.codeBgCss)}, " +
            "${payload.fontSizePx}, " +
            "${payload.lineHeightPx});"
        evaluateJavascript(script, null)
        post {
            requestLayout()
            invalidate()
            postInvalidateOnAnimation()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val density = resources.displayMetrics.density
        val bridgePx = (reportedCssHeightPx * density).roundToInt()
        val fallbackPx = (contentHeight * density).roundToInt()
        val desiredContentPx = maxOf(bridgePx, fallbackPx)
        if (desiredContentPx > 0) {
            val desiredHeight = desiredContentPx + paddingTop + paddingBottom
            setMeasuredDimension(
                measuredWidth,
                View.resolveSize(desiredHeight, heightMeasureSpec)
            )
        }
    }
}

@Composable
fun MathWebView(
    latex: String,
    inline: Boolean,
    modifier: Modifier = Modifier
) {
    val style = rememberMarkdownStyle()
    val payload = remember(latex, inline, style) {
        val body = if (inline) {
            "<span id=\"math\"></span>"
        } else {
            "<div id=\"math\" class=\"math-block\"></div>"
        }
        val formulas = "[${"[${jsString("math")}, ${jsString(latex)}, false]"}]"
        MathRenderPayload(
            signature = "block:$inline:$latex:${style.textColor.value}",
            bodyHtml = body,
            formulasJson = formulas,
            textColorCss = style.textColor.toCssRgba(),
            linkColorCss = style.linkColor.toCssRgba(),
            codeBgCss = style.codeBackground.toCssRgba(),
            fontSizePx = style.fontSize.value,
            lineHeightPx = style.lineHeight.value
        )
    }
    PooledKaTeXHost(payload = payload, modifier = modifier)
}

@Composable
internal fun InlineMathWebView(
    inlines: List<MdInline>,
    style: MarkdownStyle,
    modifier: Modifier = Modifier,
    bold: Boolean = false
) {
    val payload = remember(inlines, style, bold) {
        val formulas = mutableListOf<MathRenderSpec>()
        val inlineBody = buildString {
            inlines.forEach { appendInlineHtml(it, formulas, this) }
        }
        val body = if (bold) "<strong>$inlineBody</strong>" else inlineBody
        val formulasJson = formulas.joinToString(prefix = "[", postfix = "]") { formula ->
            "[${jsString(formula.id)}, ${jsString(formula.latex)}, ${formula.displayMode}]"
        }
        MathRenderPayload(
            signature = "inline:$bold:$body:$formulasJson:${style.textColor.value}:${style.fontSize.value}",
            bodyHtml = body,
            formulasJson = formulasJson,
            textColorCss = style.textColor.toCssRgba(),
            linkColorCss = style.linkColor.toCssRgba(),
            codeBgCss = style.codeBackground.toCssRgba(),
            fontSizePx = style.fontSize.value,
            lineHeightPx = style.lineHeight.value
        )
    }
    val uriHandler = LocalUriHandler.current
    PooledKaTeXHost(
        payload = payload,
        modifier = modifier,
        onLinkClick = uriHandler::openUri
    )
}

@Composable
private fun PooledKaTeXHost(
    payload: MathRenderPayload,
    modifier: Modifier,
    onLinkClick: ((String) -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val webView = remember(context) { MathWebViewPool.acquire(context) }

    DisposableEffect(webView) {
        onDispose {
            MathWebViewPool.release(webView)
        }
    }

    AndroidView(
        modifier = modifier.heightIn(min = 24.dp),
        factory = {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.onLinkClick = onLinkClick
            webView.render(payload)
            webView
        },
        update = { view ->
            view.onLinkClick = onLinkClick
            view.render(payload)
        }
    )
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

internal fun buildKaTeXShellHtml(): String = """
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
            width: 100%;
            max-width: 100%;
            overflow: hidden;
        }
        body {
            display: block;
            font-family: sans-serif;
            overflow-wrap: anywhere;
            padding: 2px 0;
        }
        a { text-decoration: underline; }
        code { font-family: monospace; padding: 0 2px; }
        .katex { font-size: 1em !important; }
        .math-block {
            display: block;
            width: 100%;
            text-align: center;
            padding: 4px 0;
        }
        .katex-display { margin: 0 !important; padding: 4px 0 !important; }
    </style>
</head>
<body>
<div id="yuno-math-root"></div>
<script src="file:///android_asset/katex/katex.min.js"></script>
<script>
    window.clearYunoMath = function() {
        var root = document.getElementById('yuno-math-root');
        if (root) root.innerHTML = '';
    };
    window.renderYunoMath = function(bodyHtml, formulas, textColor, linkColor, codeBg, fontSizePx, lineHeightPx) {
        var root = document.getElementById('yuno-math-root');
        if (!root) return;
        document.body.style.color = textColor;
        document.body.style.fontSize = fontSizePx + 'px';
        document.body.style.lineHeight = lineHeightPx + 'px';
        root.innerHTML = bodyHtml;
        var links = root.querySelectorAll('a');
        for (var i = 0; i < links.length; i++) links[i].style.color = linkColor;
        var codes = root.querySelectorAll('code');
        for (var j = 0; j < codes.length; j++) codes[j].style.background = codeBg;
        if (Array.isArray(formulas)) {
            formulas.forEach(function(formula) {
                var element = document.getElementById(formula[0]);
                if (!element) return;
                try {
                    katex.render(formula[1], element, {
                        displayMode: Boolean(formula[2]),
                        throwOnError: false,
                        output: 'html',
                        strict: false
                    });
                } catch (e) {
                    element.textContent = formula[1];
                }
            });
        }
        document.body.style.backgroundColor = 'rgba(255,255,255,0.01)';
        var h = Math.max(document.body.scrollHeight, root.getBoundingClientRect().height);
        if (window.YunoMathBridge && h > 0) {
            window.YunoMathBridge.reportHeight(h);
        }
    };
</script>
</body>
</html>
""".trimIndent()

private fun buildKaTeXDocument(
    body: String,
    formulas: List<MathRenderSpec>,
    inline: Boolean,
    style: MarkdownStyle = defaultTestStyle()
): String {
    val formulaScript = formulas.joinToString(",\n") { formula ->
        "[${jsString(formula.id)}, ${jsString(formula.latex)}, ${formula.displayMode}]"
    }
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
