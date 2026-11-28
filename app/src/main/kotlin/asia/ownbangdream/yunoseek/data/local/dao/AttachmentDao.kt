package asia.ownbangdream.yunoseek.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttachmentDao {

    @Query("SELECT * FROM attachments WHERE message_id = :mid")
    fun observeByMessage(mid: String): Flow<List<AttachmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE message_id = :mid")
    suspend fun deleteByMessage(mid: String)

    @Query("SELECT * FROM attachments WHERE message_id = :mid")
    suspend fun getByMessage(mid: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments WHERE local_path IS NULL AND base64_string != '' LIMIT :limit")
    suspend fun getUnmigrated(limit: Int = 10): List<AttachmentEntity>

    @Query("UPDATE attachments SET local_path = :localPath, base64_string = '' WHERE id = :id")
    suspend fun markMigrated(id: String, localPath: String)

    @Query("SELECT local_path FROM attachments WHERE local_path IS NOT NULL")
    suspend fun getAllLocalPaths(): List<String>

    @Query(
        """
        SELECT local_path FROM attachments
        WHERE message_id IN (SELECT id FROM messages WHERE conversation_id = :cid)
        AND local_path IS NOT NULL
        """
    )
    suspend fun getLocalPathsByConversation(cid: String): List<String>
}
