package asia.ownbangdream.yunoseek.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * messages 表 Entity（spec 5.1）。
 * 外键 → conversations.id，ON DELETE CASCADE。
 */
@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversation_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversation_id")]
)
data class MessageEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "conversation_id")
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val reasoning: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "is_streaming")
    val isStreaming: Boolean,
    @ColumnInfo(name = "search_results")
    val searchResults: String?,
    @ColumnInfo(name = "current_version", defaultValue = "0")
    val currentVersion: Int = 0,
    @ColumnInfo(name = "version_count", defaultValue = "1")
    val versionCount: Int = 1
)
