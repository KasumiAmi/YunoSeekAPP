package asia.ownbangdream.yunoseek.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * Conversation DAO（spec 5.2）。
 */
@Dao
interface ConversationDao {

    @Query(
        """
        SELECT * FROM conversations
        WHERE archived_at IS NULL
        ORDER BY pinned DESC, updated_at DESC
        """
    )
    fun observeActive(): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE archived_at IS NOT NULL
        ORDER BY archived_at DESC
        """
    )
    fun observeArchived(): Flow<List<ConversationEntity>>

    @Query(
        """
        SELECT * FROM conversations
        WHERE title LIKE :query
        ORDER BY updated_at DESC
        """
    )
    fun search(query: String): Flow<List<ConversationEntity>>

    @Query("UPDATE conversations SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE conversations SET archived_at = :archivedAt WHERE id = :id")
    suspend fun setArchived(id: String, archivedAt: Instant?)

    @Upsert
    suspend fun upsert(entity: ConversationEntity)

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getById(id: String): ConversationEntity?

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE conversations SET title = :title, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, updatedAt: Instant)

    @Query("UPDATE conversations SET last_message_preview = :preview, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateLastMessagePreview(id: String, preview: String, updatedAt: Instant)

    @Query("UPDATE conversations SET updated_at = :updatedAt WHERE id = :id")
    suspend fun touchUpdatedAt(id: String, updatedAt: Instant)
}
