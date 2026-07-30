// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffConverter.kt
package asia.ownbangdream.yunoseek.data.handoff

import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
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
        attachments: Map<String, List<AttachmentEntity>>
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
    fun toEntities(
        payload: HandoffPayload
    ): Triple<List<ConversationEntity>, List<MessageEntity>, List<AttachmentEntity>> {
        val conversations = mutableListOf<ConversationEntity>()
        val messages = mutableListOf<MessageEntity>()
        val attachments = mutableListOf<AttachmentEntity>()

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
                        searchResults = hm.searchResults
                    )
                )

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

        return Triple(conversations, messages, attachments)
    }
}
