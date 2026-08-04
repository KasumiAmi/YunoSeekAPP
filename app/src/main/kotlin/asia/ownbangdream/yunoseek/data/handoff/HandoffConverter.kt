// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffConverter.kt
package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import java.time.Instant

/**
 * Entity ↔ HandoffPayload 双向转换（spec 5.4）。
 *
 * - [toPayload]：导出 Room 数据为可序列化负载（推送）
 * - [toEntities]：从负载还原 Room 实体（拉取）
 */
object HandoffConverter {

    /**
     * 将 Room 实体转换为 [HandoffPayload]。
     *
     * @param conversations 所有要导出的会话
     * @param messages key=conversationId, value=该会话的消息列表
     * @param attachments key=messageId, value=该消息的附件列表
     */
    fun toPayload(
        conversations: List<ConversationEntity>,
        messages: Map<String, List<MessageEntity>>,
        attachments: Map<String, List<AttachmentEntity>>,
        versions: Map<String, List<MessageVersionEntity>> = emptyMap()
    ): HandoffPayload {
        val handoffConvs = conversations.map { conv ->
            val convMessages = (messages[conv.id] ?: emptyList()).map { msg ->
                HandoffMessage(
                    id = msg.id,
                    // The Web client stores the role in JSON-compatible lower case.
                    role = msg.role.name.lowercase(),
                    content = msg.content,
                    reasoning = msg.reasoning,
                    createdAt = msg.createdAt.toEpochMilli(),
                    isStreaming = msg.isStreaming,
                    searchResults = msg.searchResults,
                    currentVersion = msg.currentVersion,
                    versionCount = msg.versionCount,
                    versions = (versions[msg.id] ?: emptyList()).map { version ->
                        HandoffMessageVersion(
                            versionIndex = version.versionIndex,
                            content = version.content,
                            reasoning = version.reasoning,
                            searchResults = version.searchResults
                        )
                    },
                    attachments = (attachments[msg.id] ?: emptyList()).map { att ->
                            HandoffAttachment(
                                id = att.id,
                            type = att.type.name.lowercase(),
                            base64String = att.base64String,
                            fileName = att.fileName,
                            mimeType = att.mimeType,
                            sizeBytes = att.sizeBytes
                        )
                    }
                )
            }
            HandoffConversation(
                id = conv.id,
                title = conv.title,
                profileKey = conv.profileKey,
                createdAt = conv.createdAt.toEpochMilli(),
                updatedAt = conv.updatedAt.toEpochMilli(),
                pinned = conv.pinned,
                archivedAt = conv.archivedAt?.toEpochMilli(),
                lastMessagePreview = conv.lastMessagePreview,
                tokenCount = conv.tokenCount,
                messages = convMessages
            )
        }
        return HandoffPayload(conversations = handoffConvs)
    }

    /**
     * 将 [HandoffPayload] 还原为 Room 实体三元组。
     *
     * @return Triple<conversations, messages, attachments>
     */
    data class HandoffEntities(
        val conversations: List<ConversationEntity>,
        val messages: List<MessageEntity>,
        val attachments: List<AttachmentEntity>,
        val versions: List<MessageVersionEntity>
    )

    fun toEntities(
        payload: HandoffPayload
    ): HandoffEntities {
        val conversations = mutableListOf<ConversationEntity>()
        val messages = mutableListOf<MessageEntity>()
        val attachments = mutableListOf<AttachmentEntity>()
        val versions = mutableListOf<MessageVersionEntity>()

        for (hc in payload.conversations) {
            conversations.add(
                ConversationEntity(
                    id = hc.id,
                    title = hc.title,
                    profileKey = hc.profileKey,
                    createdAt = Instant.ofEpochMilli(hc.createdAt),
                    updatedAt = Instant.ofEpochMilli(hc.updatedAt),
                    pinned = hc.pinned,
                    archivedAt = hc.archivedAt?.let { Instant.ofEpochMilli(it) },
                    lastMessagePreview = hc.lastMessagePreview,
                    tokenCount = hc.tokenCount
                )
            )

            for (hm in hc.messages) {
                val role = normalizeMessageRole(hm.role) ?: continue
                messages.add(
                    MessageEntity(
                        id = hm.id,
                        conversationId = hc.id,
                        role = role,
                        content = hm.content,
                        reasoning = hm.reasoning,
                        createdAt = Instant.ofEpochMilli(hm.createdAt),
                        isStreaming = hm.isStreaming,
                        searchResults = hm.searchResults,
                        currentVersion = hm.currentVersion,
                        versionCount = normalizedVersionCount(hm)
                    )
                )

                for (hv in hm.versions) {
                    versions.add(
                        MessageVersionEntity(
                            id = versionId(hm.id, hv.versionIndex),
                            messageId = hm.id,
                            versionIndex = hv.versionIndex,
                            content = hv.content,
                            reasoning = hv.reasoning,
                            searchResults = hv.searchResults
                        )
                    )
                }

                for ((attachmentIndex, ha) in hm.attachments.withIndex()) {
                    val base64 = attachmentBase64(ha)
                    if (base64.isBlank()) continue
                    val type = normalizeAttachmentType(ha.type, ha.mimeType) ?: continue
                    val mimeType = normalizedMimeType(ha.mimeType, ha.type, type)
                    attachments.add(
                        AttachmentEntity(
                            id = ha.id.ifBlank { "${hm.id}-attachment-$attachmentIndex" },
                            messageId = hm.id,
                            type = type,
                            base64String = base64,
                            fileName = ha.fileName ?: ha.name,
                            mimeType = mimeType,
                            sizeBytes = ha.sizeBytes.takeIf { it > 0L } ?: ha.size ?: 0L
                        )
                    )
                }
            }
        }

        return HandoffEntities(conversations, messages, attachments, versions)
    }

    private fun normalizedVersionCount(message: HandoffMessage): Int {
        val highestPersistedVersion = message.versions.maxOfOrNull { it.versionIndex + 1 } ?: 1
        return maxOf(1, message.versionCount, message.currentVersion + 1, highestPersistedVersion)
    }

    private fun versionId(messageId: String, versionIndex: Int): String =
        "$messageId-v$versionIndex"

    private fun normalizeMessageRole(raw: String): MessageRole? = when (raw.trim().lowercase()) {
        "user" -> MessageRole.USER
        "assistant" -> MessageRole.ASSISTANT
        "system" -> MessageRole.SYSTEM
        else -> null
    }

    private fun normalizeAttachmentType(rawType: String, mimeType: String): AttachmentType? {
        val raw = rawType.trim().lowercase()
        val mime = mimeType.trim().lowercase()
        return when {
            raw == "image" || raw == "image/*" || raw.startsWith("image/") || mime.startsWith("image/") -> AttachmentType.IMAGE
            raw == "file" || raw == "file/*" || raw.isBlank() || mime.isNotBlank() -> AttachmentType.FILE
            else -> runCatching { AttachmentType.valueOf(raw.uppercase()) }.getOrNull()
        }
    }

    private fun inferredMimeType(rawType: String, type: AttachmentType): String =
        if (type == AttachmentType.IMAGE || rawType.trim().lowercase().startsWith("image/")) {
            "image/*"
        } else {
            "application/octet-stream"
        }

    private fun normalizedMimeType(
        rawMimeType: String,
        rawType: String,
        type: AttachmentType
    ): String {
        val mime = rawMimeType.trim()
        val raw = rawType.trim()
        return if (
            raw.startsWith("image/", ignoreCase = true) &&
            (mime.isBlank() || mime.equals("application/octet-stream", ignoreCase = true))
        ) {
            raw
        } else {
            mime.ifBlank { inferredMimeType(raw, type) }
        }
    }

    private fun attachmentBase64(attachment: HandoffAttachment): String {
        val direct = attachment.base64String.trim()
        if (direct.isNotBlank()) return direct
        val url = attachment.url?.trim().orEmpty()
        val marker = ";base64,"
        val markerIndex = url.indexOf(marker, ignoreCase = true)
        return if (url.startsWith("data:", ignoreCase = true) && markerIndex >= 0) {
            url.substring(markerIndex + marker.length).trim()
        } else {
            ""
        }
    }
}
