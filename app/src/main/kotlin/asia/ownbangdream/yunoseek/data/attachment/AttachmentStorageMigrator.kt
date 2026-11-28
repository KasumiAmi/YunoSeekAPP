package asia.ownbangdream.yunoseek.data.attachment

import android.util.Log
import asia.ownbangdream.yunoseek.data.local.dao.AttachmentDao
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One-shot idempotent migrator moving legacy SQLite Base64 attachments into [AttachmentFileStore].
 */
@Singleton
class AttachmentStorageMigrator @Inject constructor(
    private val attachmentDao: AttachmentDao,
    private val fileStore: AttachmentFileStore
) {
    private val started = AtomicBoolean(false)

    suspend fun migrateIfNeeded() = withContext(Dispatchers.IO) {
        if (!started.compareAndSet(false, true)) return@withContext
        try {
            while (true) {
                val batch = attachmentDao.getUnmigrated(limit = 10)
                if (batch.isEmpty()) break
                for (att in batch) {
                    val path = fileStore.saveBase64(att.id, att.base64String, att.mimeType)
                    if (path != null) {
                        attachmentDao.markMigrated(att.id, path)
                    } else {
                        // Corrupt or empty legacy payload; clear to avoid infinite loop.
                        attachmentDao.markMigrated(att.id, "")
                    }
                }
            }
            val referenced = attachmentDao.getAllLocalPaths().toSet()
            fileStore.deleteOrphans(referenced)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            Log.w(TAG, "Legacy attachment migration failed", error)
        }
    }

    private companion object {
        const val TAG = "AttachmentMigrator"
    }
}
