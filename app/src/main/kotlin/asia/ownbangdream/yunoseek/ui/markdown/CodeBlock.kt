package asia.ownbangdream.yunoseek.ui.markdown

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(style.codeBlockBackground)
    ) {
        // Header: language label + copy button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language ?: "text",
                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                    color = style.codeBlockTextColor.copy(alpha = 0.6f)),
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
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy",
                    tint = style.codeBlockTextColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp))
            }
        }
        // Code content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        ) {
            val highlighted = remember(code, language) {
                Prism4jHighlighter.highlight(code, language)
            }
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
