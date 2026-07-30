package asia.ownbangdream.yunoseek.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * conversations 表 Entity（spec 5.1）。
 */
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    @ColumnInfo(name = "profile_key")
    val profileKey: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant,
    val pinned: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Instant?,
    @ColumnInfo(name = "last_message_preview")
    val lastMessagePreview: String?,
    @ColumnInfo(name = "token_count")
    val tokenCount: Long
)
