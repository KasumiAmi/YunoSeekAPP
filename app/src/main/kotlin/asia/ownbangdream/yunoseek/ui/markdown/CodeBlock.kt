package asia.ownbangdream.yunoseek.ui.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import asia.ownbangdream.yunoseek.i18n.t
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun codeBlockClipData(language: String?, code: String): ClipData {
    val label = language?.trim().takeUnless { it.isNullOrEmpty() } ?: "code"
    return ClipData.newPlainText(label, code)
}

@Composable
fun CodeBlock(
    code: String,
    language: String?,
    style: MarkdownStyle,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copiedText = t("copied")
    val cached = MarkdownCache.getCachedHighlight(code, language)
    val highlighted by produceState(
        initialValue = cached ?: AnnotatedString(code),
        key1 = code,
        key2 = language
    ) {
        if (cached == null) {
            value = withContext(Dispatchers.Default) {
                MarkdownCache.getOrHighlight(code, language)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(style.codeBlockBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language ?: "text",
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = style.codeBlockTextColor.copy(alpha = 0.6f)
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(codeBlockClipData(language, code))
                    Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "Copy",
                    tint = style.codeBlockTextColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            Text(
                text = highlighted,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = style.codeFontSize,
                    lineHeight = (style.codeFontSize.value * 1.5f).sp,
                    color = style.codeBlockTextColor
                )
            )
        }
    }
}
