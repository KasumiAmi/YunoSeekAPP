// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffConverter.kt
package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.attachment.AttachmentFileStore
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffAttachmentDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffConversationDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffDeletionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageVersionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import java.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Direct bidirectional conversion between Room entities and [HandoffPayloadDto].
 */
object HandoffConverter {

    private val usageJsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    data class HandoffEntities(
        val conversations: List<ConversationEntity>,
        val messages: List<MessageEntity>,
        val attachments: List<AttachmentEntity>,
        val versions: List<MessageVersionEntity>
    )

    suspend fun toPayload(
        conversations: List<ConversationEntity>,
        messages: Map<String, List<MessageEntity>>,
        attachments: Map<String, List<AttachmentEntity>>,
        versions: Map<String, List<MessageVersionEntity>> = emptyMap(),
        deletedConversations: List<HandoffDeletionDto> = emptyList(),
        messageTombstones: List<HandoffDeletionDto> = emptyList(),
        cardFavorites: JsonElement? = null,
        cardFavoritesUpdatedAt: Long? = null,
        fileStore: AttachmentFileStore? = null
    ): HandoffPayloadDto {
        val handoffConvs = conversations.map { conv ->
            val convMessages = (messages[conv.id] ?: emptyList()).map { msg ->
                HandoffMessageDto(
                    id = msg.id,
                    role = msg.role.name.lowercase(),
                    content = msg.content,
                    reasoning = msg.reasoning,
                    createdAt = msg.createdAt.toEpochMilli(),
                    isStreaming = msg.isStreaming,
                    searchResults = msg.searchResults,
                    currentVersion = msg.currentVersion,
                    versionCount = msg.versionCount,
                    versions = (versions[msg.id] ?: emptyList()).map { version ->
                        HandoffMessageVersionDto(
                            versionIndex = version.versionIndex,
                            content = version.content,
                            reasoning = version.reasoning,
                            searchResults = version.searchResults,
                            usage = decodeUsageElement(version.usageJson)
                        )
                    },
                    attachments = (attachments[msg.id] ?: emptyList()).map { att ->
                        val encoded = att.base64String.trim().ifBlank {
                            fileStore?.readBase64(att.localPath).orEmpty()
                        }
                        val isImage = att.type == AttachmentType.IMAGE ||
                            att.mimeType.startsWith("image/", ignoreCase = true)
                        HandoffAttachmentDto(
                            id = att.id,
                            type = att.mimeType.ifBlank { att.type.name.lowercase() },
                            // Image previews travel in data URI url to match Web without duplicating payload bytes.
                            base64String = if (isImage) "" else encoded,
                            fileName = att.fileName,
                            mimeType = att.mimeType,
                            sizeBytes = att.sizeBytes,
                            name = att.fileName,
                            url = if (isImage && encoded.isNotBlank()) {
                                "data:${att.mimeType.ifBlank { "image/jpeg" }};base64,$encoded"
                            } else {
                                null
                            },
                            size = att.sizeBytes
                        )
                    },
                    usage = decodeUsageElement(msg.usageJson)
                )
            }
            HandoffConversationDto(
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
        return HandoffPayloadDto(
            conversations = handoffConvs,
            deletedConversations = deletedConversations,
            messageTombstones = messageTombstones,
            cardFavorites = cardFavorites,
            cardFavoritesUpdatedAt = cardFavoritesUpdatedAt
        )
    }

    suspend fun toEntities(
        payload: HandoffPayloadDto,
        fileStore: AttachmentFileStore? = null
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
                        versionCount = normalizedVersionCount(hm),
                        usageJson = hm.usage?.toString()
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
                            searchResults = hv.searchResults,
                            usageJson = hv.usage?.toString()
                        )
                    )
                }

                for ((attachmentIndex, ha) in hm.attachments.withIndex()) {
                    val base64 = attachmentBase64(ha)
                    if (base64.isBlank()) continue
                    val type = normalizeAttachmentType(ha.type, ha.mimeType) ?: continue
                    val mimeType = normalizedMimeType(ha.mimeType, ha.type, type)
                    val attId = ha.id.ifBlank { "${hm.id}-attachment-$attachmentIndex" }
                    val localPath = fileStore?.saveBase64(attId, base64, mimeType)
                    attachments.add(
                        AttachmentEntity(
                            id = attId,
                            messageId = hm.id,
                            type = type,
                            base64String = if (localPath == null) base64 else "",
                            fileName = ha.fileName ?: ha.name,
                            mimeType = mimeType,
                            sizeBytes = ha.sizeBytes.takeIf { it > 0L } ?: ha.size ?: 0L,
                            localPath = localPath
                        )
                    )
                }
            }
        }

        return HandoffEntities(conversations, messages, attachments, versions)
    }

    private fun decodeUsageElement(raw: String?): JsonElement? =
        raw?.takeIf { it.isNotBlank() }?.let {
            runCatching { usageJsonCodec.parseToJsonElement(it) }.getOrNull()
        }

    private fun normalizedVersionCount(message: HandoffMessageDto): Int {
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

    private fun attachmentBase64(attachment: HandoffAttachmentDto): String {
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
