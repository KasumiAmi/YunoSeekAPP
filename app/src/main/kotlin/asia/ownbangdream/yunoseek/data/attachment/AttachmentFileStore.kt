package asia.ownbangdream.yunoseek.data.attachment

import android.content.Context
import android.util.Base64
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Persists attachment binaries under `filesDir/attachments/` instead of SQLite BLOBs/Base64.
 */
@Singleton
class AttachmentFileStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val rootDir: File by lazy {
        File(context.filesDir, "attachments").apply { mkdirs() }
    }

    fun resolveFile(localPath: String?): File? {
        val trimmed = localPath?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val candidate = File(trimmed)
        val canonicalRoot = runCatching { rootDir.canonicalPath }.getOrNull() ?: return null
        val canonicalFile = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        if (!canonicalFile.startsWith(canonicalRoot + File.separator)) return null
        return candidate
    }

    suspend fun saveBytes(id: String, bytes: ByteArray, mimeType: String): String = withContext(Dispatchers.IO) {
        val safeId = sanitizeId(id)
        val ext = extensionForMime(mimeType)
        val target = File(rootDir, "$safeId.$ext")
        val tmp = File(rootDir, "$safeId.$ext.tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }
        target.absolutePath
    }

    suspend fun saveBase64(id: String, base64String: String, mimeType: String): String? =
        withContext(Dispatchers.IO) {
            val payload = base64String.substringAfter("base64,", base64String).trim()
            if (payload.isEmpty()) return@withContext null
            val bytes = runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull()
                ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null
            saveBytes(id, bytes, mimeType)
        }

    suspend fun readBase64(localPath: String?): String? = withContext(Dispatchers.IO) {
        val file = resolveFile(localPath)?.takeIf { it.exists() && it.isFile } ?: return@withContext null
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return@withContext null
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    suspend fun deleteFile(localPath: String?) = withContext(Dispatchers.IO) {
        resolveFile(localPath)?.let { file ->
            if (file.exists()) file.delete()
        }
    }

    suspend fun deleteFiles(paths: Iterable<String?>) = withContext(Dispatchers.IO) {
        paths.forEach { path ->
            resolveFile(path)?.let { file ->
                if (file.exists()) file.delete()
            }
        }
    }

    suspend fun deleteOrphans(referencedPaths: Set<String>) = withContext(Dispatchers.IO) {
        val files = rootDir.listFiles() ?: return@withContext
        val normalizedRefs = referencedPaths.mapNotNull { resolveFile(it)?.absolutePath }.toSet()
        for (file in files) {
            if (file.isFile && file.absolutePath !in normalizedRefs) {
                file.delete()
            }
        }
    }

    private fun sanitizeId(id: String): String =
        id.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { UUID.randomUUID().toString() }

    private fun extensionForMime(mimeType: String): String = when (mimeType.trim().lowercase()) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        else -> "jpg"
    }
}
