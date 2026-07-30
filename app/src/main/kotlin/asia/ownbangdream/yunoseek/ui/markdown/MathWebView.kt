package asia.ownbangdream.yunoseek.ui.markdown

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext

/**
 * KaTeX 数学公式 WebView。
 * 使用 CDN 加载 KaTeX 渲染 LaTeX 公式。
 *
 * @param latex LaTeX 公式文本
 * @param inline true=行内公式($...$)，false=块级公式($$...$$)
 */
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

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.allowFileAccess = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webViewClient = WebViewClient()
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                loadDataWithBaseURL(
                    "file:///android_asset/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(
                "file:///android_asset/",
                html,
                "text/html",
                "UTF-8",
                null
            )
        }
    )
}

private fun buildMathHtml(latex: String, inline: Boolean): String {
    // Escape for JS string
    val escapedLatex = latex
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "")

    val displayMode = !inline

    return """
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/katex.min.css">
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        html, body {
            background: transparent;
            display: inline-block;
            width: auto;
            max-width: 100%;
            overflow: hidden;
        }
        body {
            font-size: 15px;
            padding: 2px 0;
        }
        .katex {
            font-size: 1em !important;
        }
        .katex-display {
            margin: 0 !important;
            padding: 4px 0 !important;
        }
    </style>
</head>
<body>
    <span id="math"></span>
    <script src="https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/katex.min.js"></script>
    <script>
        try {
            katex.render("$escapedLatex", document.getElementById('math'), {
                displayMode: $displayMode,
                throwOnError: false,
                output: 'html',
                strict: false
            });
        } catch(e) {
            document.getElementById('math').textContent = e.message;
        }
    </script>
</body>
</html>
    """.trimIndent()
}
