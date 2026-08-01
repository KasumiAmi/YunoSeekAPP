package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.text.HtmlCompat
import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.screens.chat.AnnouncementUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val htmlTagPattern = Regex("<[^>]*>")

internal fun announcementDisplayTitle(
    announcement: AnnouncementDto,
    fallback: String
): String {
    val title = announcement.title.trim()
    if (title.isNotEmpty()) return title
    val content = announcement.content
        .replace(htmlTagPattern, " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    return content.takeIf { it.isNotEmpty() } ?: fallback
}

internal fun announcementDisplayDate(announcement: AnnouncementDto): String {
    announcement.date.trim().takeIf { it.isNotEmpty() }?.let { return it }
    return announcement.updatedAt?.let {
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("Asia/Shanghai"))
            .format(Instant.ofEpochMilli(it))
    }.orEmpty()
}

internal fun AnnouncementUiState.announcementsForDisplay(): List<AnnouncementDto> =
    history.ifEmpty { listOfNotNull(announcement) }

@Composable
fun AnnouncementBanner(
    state: AnnouncementUiState,
    onOpenDetails: () -> Unit,
    onCloseDetails: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = state.announcement ?: return
    if (state.bannerDismissed) return
    val history = state.announcementsForDisplay()

    val title = announcementDisplayTitle(item, t("announcement"))
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .heightIn(min = 40.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenDetails),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = t("announcement"),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (state.unread) {
                Surface(
                    modifier = Modifier.size(7.dp),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {}
                Spacer(Modifier.width(6.dp))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = t("close"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (state.detailVisible) {
        AlertDialog(
            onDismissRequest = onCloseDetails,
            title = { Text(t("announcement")) },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = history,
                        key = { index, entry ->
                            "$index:${announcementIdentity(entry) ?: "announcement"}"
                        }
                    ) { index, entry ->
                        Column {
                            Text(
                                text = announcementDisplayTitle(entry, t("announcement")),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            announcementDisplayDate(entry).takeIf { it.isNotEmpty() }?.let { date ->
                                Text(
                                    text = t("announcementUpdated", mapOf("time" to date)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            val body = HtmlCompat.fromHtml(
                                entry.content,
                                HtmlCompat.FROM_HTML_MODE_COMPACT
                            ).toString().replace("**", "").trim()
                            if (body.isNotEmpty()) {
                                Text(
                                    text = body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                            if (index < history.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 12.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onCloseDetails) { Text(t("close")) }
            }
        )
    }
}
