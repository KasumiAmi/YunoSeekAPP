package asia.ownbangdream.yunoseek.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import kotlinx.coroutines.flow.Flow

/**
 * Attachment DAO（spec 5.2）。
 */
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
}
