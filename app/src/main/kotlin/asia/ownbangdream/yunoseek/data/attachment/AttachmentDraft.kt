package asia.ownbangdream.yunoseek.data.attachment

import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import java.util.UUID

data class AttachmentDraft(
    val id: String = UUID.randomUUID().toString(),
    val type: AttachmentType,
    val base64String: String,
    val fileName: String?,
    val mimeType: String,
    val sizeBytes: Long
) {
    fun dataUri(): String {
        val payload = base64String.substringAfter("base64,", base64String)
        return "data:$mimeType;base64,$payload"
    }

    fun toEntity(messageId: String): AttachmentEntity = AttachmentEntity(
        id = id,
        messageId = messageId,
        type = type,
        base64String = base64String.substringAfter("base64,", base64String),
        fileName = fileName,
        mimeType = mimeType,
        sizeBytes = sizeBytes
    )
}
