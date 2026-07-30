package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.i18n.t
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun ConversationSidebar(
    conversations: List<ConversationEntity>,
    selectedConversationId: String?,
    searchQuery: String,
    onSearch: (String) -> Unit,
    onSelect: (String) -> Unit,
    onNewChat: () -> Unit,
    onPin: (String, Boolean) -> Unit,
    onArchive: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(modifier = Modifier.padding(12.dp)) {
        TextButton(onClick = onNewChat, modifier = Modifier.fillMaxWidth()) {
            Text("+ ${t("newChat")}")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearch,
            placeholder = { Text(t("searchConversationPlaceholder"), style = MaterialTheme.typography.bodySmall) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        Spacer(Modifier.height(8.dp))

        val grouped = groupByTime(conversations)
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            grouped.forEach { (label, items) ->
                item(key = "header-$label") {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(items, key = { it.id }) { conv ->
                    ConversationRow(
                        conversation = conv,
                        isSelected = conv.id == selectedConversationId,
                        onClick = { onSelect(conv.id) },
                        onPin = { onPin(conv.id, !conv.pinned) },
                        onArchive = { onArchive(conv.id) },
                        onDelete = { onDelete(conv.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: ConversationEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                conversation.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            conversation.lastMessagePreview?.let { preview ->
                Text(
                    preview,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = onPin) {
            Icon(
                if (conversation.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (conversation.pinned) t("unpin") else t("pin"),
                modifier = Modifier
            )
        }
        IconButton(onClick = onArchive) {
            Icon(Icons.Filled.Archive, contentDescription = t("archiveShort"))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = t("delete"))
        }
    }
}

@Composable
private fun groupByTime(conversations: List<ConversationEntity>): List<Pair<String, List<ConversationEntity>>> {
    val now = LocalDate.now(ZoneId.systemDefault())
    val today = mutableListOf<ConversationEntity>()
    val week = mutableListOf<ConversationEntity>()
    val month = mutableListOf<ConversationEntity>()
    val older = mutableListOf<ConversationEntity>()

    val sorted = conversations.sortedWith(
        compareByDescending<ConversationEntity> { it.pinned }
            .thenByDescending { it.updatedAt }
    )

    for (conv in sorted) {
        val date = conv.updatedAt.atZone(ZoneId.systemDefault()).toLocalDate()
        val days = ChronoUnit.DAYS.between(date, now)
        when {
            days == 0L -> today
            days <= 7 -> week
            days <= 30 -> month
            else -> older
        }.add(conv)
    }

    return listOf(
        t("groupToday") to today,
        t("groupWeek") to week,
        t("groupMonth") to month,
        t("groupOlder") to older
    ).filter { it.second.isNotEmpty() }
}
