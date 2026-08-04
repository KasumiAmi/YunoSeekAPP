package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.net.URI

internal sealed interface AnnouncementContentBlock {
    data class Text(val value: String) : AnnouncementContentBlock
    data class Image(val url: String, val widthFraction: Float) : AnnouncementContentBlock
}

private val imageTagPattern = Regex("(?is)<img\\b([^>]*)>")
private val attributePattern = Regex(
    "(?is)([a-zA-Z_:][-a-zA-Z0-9_:.]*)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))"
)

internal fun parseAnnouncementContent(content: String): List<AnnouncementContentBlock> {
    if (content.isBlank()) return emptyList()

    val blocks = mutableListOf<AnnouncementContentBlock>()
    var cursor = 0

    fun appendText(fragment: String) {
        val text = htmlToPlainText(fragment)
        if (text.isNotEmpty()) blocks += AnnouncementContentBlock.Text(text)
    }

    imageTagPattern.findAll(content).forEach { match ->
        appendText(content.substring(cursor, match.range.first))
        val attributes = attributePattern.findAll(match.groupValues[1]).associate { attribute ->
            attribute.groupValues[1].lowercase() to listOf(
                attribute.groupValues[2],
                attribute.groupValues[3],
                attribute.groupValues[4]
            ).firstOrNull(String::isNotEmpty).orEmpty()
        }
        val url = attributes["src"].orEmpty()
        if (isSafeAnnouncementImageUrl(url)) {
            blocks += AnnouncementContentBlock.Image(
                url = url,
                widthFraction = parseImageWidth(attributes["width"])
            )
        }
        cursor = match.range.last + 1
    }
    appendText(content.substring(cursor))
    return blocks
}

private fun htmlToPlainText(value: String): String = value
    .replace(Regex("(?is)<br\\s*/?>"), "\n")
    .replace(Regex("(?is)</(p|div|li|h[1-6])\\s*>"), "\n")
    .replace(Regex("(?is)<[^>]+>"), "")
    .replace("&nbsp;", " ")
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace(Regex("[ \\t]+\\n"), "\n")
    .replace(Regex("\\n[ \\t]+"), "\n")
    .replace("**", "")
    .trim()

private fun isSafeAnnouncementImageUrl(url: String): Boolean = runCatching {
    val uri = URI(url)
    val scheme = uri.scheme?.lowercase()
    val host = uri.host?.trim('.')?.lowercase()
    if (scheme !in setOf("http", "https") || host.isNullOrBlank()) return@runCatching false
    if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) {
        return@runCatching false
    }

    // Do not resolve arbitrary hostnames on the UI thread. Reject literal
    // private/link-local/reserved addresses and IPv6 literals; public DNS
    // names remain supported without making a blocking DNS request.
    if (host.contains(':')) return@runCatching false
    if (host.all { it.isDigit() || it == '.' }) {
        val parts = host.split('.')
        if (parts.size != 4 || parts.any { it.toIntOrNull() !in 0..255 }) {
            return@runCatching false
        }
        val (a, b) = parts.map(String::toInt)
        val privateOrReserved = a == 0 || a == 10 || a == 127 ||
            (a == 100 && b in 64..127) ||
            (a == 169 && b == 254) ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168) ||
            (a == 198 && b in 18..19) ||
            a >= 224
        if (privateOrReserved) return@runCatching false
    }
    true
}.getOrDefault(false)

private fun parseImageWidth(raw: String?): Float {
    val value = raw?.trim().orEmpty()
    if (value.endsWith('%')) {
        return (value.dropLast(1).toFloatOrNull()?.div(100f) ?: 1f)
            .coerceIn(0.2f, 1f)
    }
    return 1f
}

@Composable
internal fun AnnouncementContent(
    content: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(content) { parseAnnouncementContent(content) }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is AnnouncementContentBlock.Text -> {
                    Text(
                        text = block.value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 4.dp)
                    )
                }

                is AnnouncementContentBlock.Image -> {
                    AsyncImage(
                        model = block.url,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(block.widthFraction)
                            .heightIn(min = 48.dp, max = 360.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }
    }
}
