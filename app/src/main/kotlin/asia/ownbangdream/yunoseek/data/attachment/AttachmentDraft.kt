package asia.ownbangdream.yunoseek.data.attachment

import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import java.io.File
import java.util.UUID

data class AttachmentDraft(
    val id: String = UUID.randomUUID().toString(),
    val type: AttachmentType,
    val base64String: String = "",
    val fileName: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val localPath: String? = null
) {
    fun dataUri(): String? {
        val payload = base64String.substringAfter("base64,", base64String).trim()
        if (payload.isNotEmpty()) {
            return "data:$mimeType;base64,$payload"
        }
        val file = localPath?.let(::File)?.takeIf { it.exists() && it.isFile } ?: return null
        val encoded = android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
        return "data:$mimeType;base64,$encoded"
    }

    fun toEntity(messageId: String): AttachmentEntity = AttachmentEntity(
        id = id,
        messageId = messageId,
        type = type,
        base64String = if (localPath.isNullOrBlank()) base64String.substringAfter("base64,", base64String) else "",
        fileName = fileName,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        localPath = localPath
    )
}
