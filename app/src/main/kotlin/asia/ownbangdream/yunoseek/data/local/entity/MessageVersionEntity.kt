package asia.ownbangdream.yunoseek.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "message_versions",
    foreignKeys = [
        ForeignKey(
            entity = MessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["message_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["message_id", "version_index"], unique = true)]
)
data class MessageVersionEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "message_id")
    val messageId: String,
    @ColumnInfo(name = "version_index")
    val versionIndex: Int,
    val content: String,
    val reasoning: String?,
    @ColumnInfo(name = "search_results")
    val searchResults: String?,
    @ColumnInfo(name = "usage_json")
    val usageJson: String? = null
)
