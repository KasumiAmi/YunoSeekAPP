package asia.ownbangdream.yunoseek.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Query(
        """
        SELECT * FROM messages
        WHERE conversation_id = :cid
        ORDER BY created_at ASC
        """
    )
    fun observeByConversation(cid: String): Flow<List<MessageEntity>>

    @Transaction
    @Query(
        """
        SELECT * FROM messages
        WHERE conversation_id = :cid
        ORDER BY created_at ASC
        """
    )
    fun observeByConversationWithAttachments(cid: String): Flow<List<MessageWithAttachments>>

    @Query("UPDATE messages SET is_streaming = :isStreaming WHERE id = :id")
    suspend fun updateStreaming(id: String, isStreaming: Boolean)

    @Upsert
    suspend fun upsert(entity: MessageEntity)

    @Delete
    suspend fun delete(entity: MessageEntity)

    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun getById(id: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE conversation_id = :cid")
    suspend fun getByConversation(cid: String): List<MessageEntity>

    @Transaction
    @Query(
        """
        SELECT * FROM messages
        WHERE conversation_id = :cid
        ORDER BY created_at ASC
        """
    )
    suspend fun getByConversationWithAttachments(cid: String): List<MessageWithAttachments>

    @Query("UPDATE messages SET content = :content WHERE id = :id")
    suspend fun setContent(id: String, content: String)

    @Query("UPDATE messages SET content = content || :delta WHERE id = :id")
    suspend fun appendContent(id: String, delta: String)

    @Query("UPDATE messages SET reasoning = COALESCE(reasoning, '') || :delta WHERE id = :id")
    suspend fun appendReasoning(id: String, delta: String)

    @Query("UPDATE messages SET reasoning = :reasoning WHERE id = :id")
    suspend fun setReasoning(id: String, reasoning: String)

    @Query("UPDATE messages SET search_results = :json WHERE id = :id")
    suspend fun updateSearchResults(id: String, json: String)

    @Query("UPDATE messages SET usage_json = :usageJson WHERE id = :id")
    suspend fun updateUsageJson(id: String, usageJson: String?)

    @Query(
        """
        UPDATE messages
        SET content = :content,
            reasoning = :reasoning,
            search_results = :searchResults,
            usage_json = :usageJson,
            is_streaming = :isStreaming
        WHERE id = :id
        """
    )
    suspend fun finalizeMessage(
        id: String,
        content: String,
        reasoning: String?,
        searchResults: String?,
        usageJson: String?,
        isStreaming: Boolean
    )

    @Query(
        """
        SELECT * FROM message_versions
        WHERE message_id = :messageId
        ORDER BY version_index ASC
        """
    )
    fun observeVersions(messageId: String): Flow<List<MessageVersionEntity>>

    @Query(
        """
        SELECT * FROM message_versions
        WHERE message_id = :messageId AND version_index = :versionIndex
        LIMIT 1
        """
    )
    suspend fun getVersion(messageId: String, versionIndex: Int): MessageVersionEntity?

    @Upsert
    suspend fun upsertVersion(entity: MessageVersionEntity)

    @Query("DELETE FROM message_versions WHERE message_id = :messageId")
    suspend fun deleteVersions(messageId: String)
}
