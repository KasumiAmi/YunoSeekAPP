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
                    role = msg.role.name,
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
                            type = att.type.name,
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
                messages.add(
                    MessageEntity(
                        id = hm.id,
                        conversationId = hc.id,
                        role = MessageRole.valueOf(hm.role),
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

                for (ha in hm.attachments) {
                    attachments.add(
                        AttachmentEntity(
                            id = ha.id,
                            messageId = hm.id,
                            type = AttachmentType.valueOf(ha.type),
                            base64String = ha.base64String,
                            fileName = ha.fileName,
                            mimeType = ha.mimeType,
                            sizeBytes = ha.sizeBytes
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
}
