// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt
package asia.ownbangdream.yunoseek.data.repository

import androidx.room.withTransaction
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.handoff.HandoffConverter
import asia.ownbangdream.yunoseek.data.handoff.HandoffPayload
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffAttachmentDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffConversationDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageVersionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPullRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPushRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.ModelHealthDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.remote.sse.SseParser
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient

/**
 * 聊天整合层 Repository（spec 5.2 + 6.1）。
 *
 * 职责：
 * - 会话 CRUD（委托 DAO）
 * - 消息 CRUD（委托 DAO）
 * - chatStream：调用 API + SSE 解析 + Flow 发射
 * - 引继码推送/拉取：Entity ↔ DTO 转换 + API 调用
 *
 * @param database Room 数据库
 * @param settings DataStore 设置仓库
 * @param api Retrofit API
 * @param sseClient SSE 专用 OkHttpClient（用于读取 ResponseBody）
 */
class ChatRepository(
    private val database: YunoSeekDatabase,
    private val settings: SettingsRepository,
    private val api: YunoSeekApi,
    private val sseClient: OkHttpClient
) {

    private val conversationDao get() = database.conversationDao()
    private val messageDao get() = database.messageDao()
    private val attachmentDao get() = database.attachmentDao()

    // ===== Conversation 操作 =====

    fun observeActiveConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeActive()

    fun observeArchivedConversations(): Flow<List<ConversationEntity>> =
        conversationDao.observeArchived()

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        conversationDao.search("%$query%")

    suspend fun createConversation(profileKey: String): String {
        val id = UUID.randomUUID().toString()
        val now = Instant.now()
        conversationDao.upsert(
            ConversationEntity(
                id = id,
                title = "New Conversation",
                profileKey = profileKey,
                createdAt = now,
                updatedAt = now,
                pinned = false,
                archivedAt = null,
                lastMessagePreview = null,
                tokenCount = 0L
            )
        )
        return id
    }

    suspend fun pinConversation(id: String, pinned: Boolean) {
        conversationDao.setPinned(id, pinned)
    }

    suspend fun archiveConversation(id: String) {
        conversationDao.setArchived(id, Instant.now())
    }

    suspend fun unarchiveConversation(id: String) {
        conversationDao.setArchived(id, null)
    }

    suspend fun deleteConversation(id: String) {
        conversationDao.deleteById(id)
    }

    /**
     * 读取会话绑定的角色 key（创建时固定，切换角色不改写，对齐 RN store.ts）。
     * 用于点击会话时把全局 currentProfileKey 同步到该会话绑定的角色。
     */
    suspend fun getConversationProfileKey(id: String): String? =
        conversationDao.getById(id)?.profileKey

    // ===== Message 操作 =====

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        messageDao.observeByConversation(conversationId)

    fun observeMessagesWithAttachments(conversationId: String): Flow<List<MessageWithAttachments>> =
        messageDao.observeByConversationWithAttachments(conversationId)

    suspend fun createMessage(
        conversationId: String,
        role: MessageRole,
        content: String
    ): String {
        val id = UUID.randomUUID().toString()
        messageDao.upsert(
            MessageEntity(
                id = id,
                conversationId = conversationId,
                role = role,
                content = content,
                reasoning = null,
                createdAt = Instant.now(),
                isStreaming = false,
                searchResults = null
            )
        )
        return id
    }

    suspend fun insertAttachments(messageId: String, drafts: List<AttachmentDraft>) {
        drafts.forEach { draft -> attachmentDao.insert(draft.toEntity(messageId)) }
    }

    suspend fun updateMessageStreaming(id: String, isStreaming: Boolean) {
        messageDao.updateStreaming(id, isStreaming)
    }

    suspend fun appendMessageContent(id: String, delta: String) {
        messageDao.appendContent(id, delta)
    }

    suspend fun setMessageContent(id: String, content: String) {
        messageDao.setContent(id, content)
    }

    suspend fun appendMessageReasoning(id: String, delta: String) {
        messageDao.appendReasoning(id, delta)
    }

    suspend fun setMessageReasoning(id: String, reasoning: String) {
        messageDao.setReasoning(id, reasoning)
    }

    suspend fun setMessageSearchResults(id: String, json: String) {
        messageDao.updateSearchResults(id, json)
    }

    suspend fun updateConversationTitle(id: String, title: String) {
        conversationDao.updateTitle(id, title, Instant.now())
    }

    suspend fun updateConversationPreview(id: String, preview: String) {
        conversationDao.updateLastMessagePreview(id, preview, Instant.now())
    }

    suspend fun getMessages(conversationId: String): List<MessageEntity> {
        return messageDao.getByConversation(conversationId)
    }

    suspend fun getMessagesWithAttachments(
        conversationId: String
    ): List<MessageWithAttachments> {
        return messageDao.getByConversationWithAttachments(conversationId)
    }

    /**
     * Save the visible assistant answer as a stable snapshot and prepare a new
     * empty answer slot for streaming. The whole operation is atomic so a
     * failed retry cannot leave the message pointing at a missing version.
     */
    suspend fun startNewMessageVersion(messageId: String): Int? = database.withTransaction {
        val current = messageDao.getById(messageId)
            ?.takeIf { it.role == MessageRole.ASSISTANT }
            ?: return@withTransaction null

        val existingCount = maxOf(1, current.versionCount, current.currentVersion + 1)
        val nextVersion = existingCount
        messageDao.upsertVersion(
            MessageVersionEntity(
                id = versionId(messageId, current.currentVersion),
                messageId = messageId,
                versionIndex = current.currentVersion,
                content = current.content,
                reasoning = current.reasoning,
                searchResults = current.searchResults
            )
        )
        messageDao.upsert(
            current.copy(
                content = "",
                reasoning = null,
                searchResults = null,
                isStreaming = true,
                currentVersion = nextVersion,
                versionCount = nextVersion + 1
            )
        )
        nextVersion
    }

    /** Switch an assistant message to a previously persisted answer version. */
    suspend fun switchMessageVersion(messageId: String, targetVersion: Int): Boolean =
        database.withTransaction {
            val current = messageDao.getById(messageId)
                ?.takeIf { it.role == MessageRole.ASSISTANT }
                ?: return@withTransaction false
            val versionCount = maxOf(1, current.versionCount, current.currentVersion + 1)
            if (targetVersion !in 0 until versionCount) return@withTransaction false
            if (targetVersion == current.currentVersion) return@withTransaction true

            val target = messageDao.getVersion(messageId, targetVersion)
                ?: return@withTransaction false
            messageDao.upsertVersion(
                MessageVersionEntity(
                    id = versionId(messageId, current.currentVersion),
                    messageId = messageId,
                    versionIndex = current.currentVersion,
                    content = current.content,
                    reasoning = current.reasoning,
                    searchResults = current.searchResults
                )
            )
            messageDao.upsert(
                current.copy(
                    content = target.content,
                    reasoning = target.reasoning,
                    searchResults = target.searchResults,
                    isStreaming = false,
                    currentVersion = targetVersion,
                    versionCount = versionCount
                )
            )
            true
        }

    /** Delete the selected message and every later message in the same chat. */
    suspend fun deleteFromMessage(conversationId: String, messageId: String) {
        database.withTransaction {
            val messages = messageDao.getByConversation(conversationId)
                .sortedBy { it.createdAt }
            val selectedIndex = messages.indexOfFirst { it.id == messageId }
            if (selectedIndex >= 0) {
                messages.drop(selectedIndex).forEach { messageDao.delete(it) }
            }
        }
    }

    /** Return the request history for retry without including its target answer. */
    suspend fun getMessagesForRetry(
        conversationId: String,
        assistantMessageId: String
    ): List<MessageWithAttachments> {
        return messageDao.getByConversationWithAttachments(conversationId)
            .sortedBy { it.message.createdAt }
            .filterNot { it.message.id == assistantMessageId }
    }

    private fun versionId(messageId: String, versionIndex: Int): String =
        "$messageId-v$versionIndex"

    // ===== Chat / SSE =====

    /**
     * 流式聊天：调用 [YunoSeekApi.chatStream]，读取 ResponseBody，
     * 通过 [SseParser] 解析为 [SseEvent] 流。
     *
     * 在 Flow 取消时自动关闭 ResponseBody。
     */
    fun chatStream(request: ChatRequestDto): Flow<SseEvent> = flow {
        val response = api.chatStream(request)
        val parser = SseParser()
        try {
            // 按块读取，每块累积后交给 parser
            val source = response.source()
            while (!source.exhausted()) {
                val chunk = source.readUtf8()
                val events = parser.parse(chunk)
                for (event in events) {
                    emit(event)
                }
            }
            // flush 末尾未发出的事件（若 buffer 仍有内容）
            val finalEvents = parser.parse("\n\n")
            for (event in finalEvents) {
                emit(event)
            }
        } finally {
            response.close()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Fetches the current single announcement without coupling it to chat
     * message state.
     */
    suspend fun getAnnouncement() = api.getAnnouncement()

    suspend fun getModelHealth(): ModelHealthDto = api.getModelHealth()

    // ===== Handoff =====

    suspend fun setHandoffToken(token: String?) {
        settings.setHandoffToken(token)
    }

    suspend fun createHandoffToken(): String {
        return api.createHandoff().token
    }

    /**
     * 推送引继码：收集所有会话+消息+附件 → HandoffConverter → API。
     */
    suspend fun pushHandoff(token: String) {
        val convList = conversationDao.search("%%").first()

        val messagesMap = mutableMapOf<String, List<MessageEntity>>()
        val attachmentsMap = mutableMapOf<String, List<AttachmentEntity>>()
        val versionsMap = mutableMapOf<String, List<MessageVersionEntity>>()
        for (conv in convList) {
            val msgs = messageDao.getByConversation(conv.id)
            messagesMap[conv.id] = msgs
            for (msg in msgs) {
                attachmentsMap[msg.id] = attachmentDao.getByMessage(msg.id)
                versionsMap[msg.id] = messageDao.observeVersions(msg.id).first()
            }
        }

        val payload = HandoffConverter.toPayload(
            conversations = convList,
            messages = messagesMap,
            attachments = attachmentsMap,
            versions = versionsMap
        )
        val dto = payloadToDto(payload)
        api.pushHandoff(HandoffPushRequestDto(token = token, snapshot = dto))
    }

    /**
     * 拉取引继码：API → DTO → HandoffConverter → 插入数据库。
     */
    suspend fun pullHandoff(token: String) {
        val dto = api.pullHandoff(HandoffPullRequestDto(token = token))
        val payload = dtoToPayload(dto)
        val (conversations, messages, attachments, versions) = HandoffConverter.toEntities(payload)

        for (conv in conversations) {
            conversationDao.upsert(conv)
        }
        for (msg in messages) {
            messageDao.upsert(msg)
        }
        for (version in versions) {
            messageDao.upsertVersion(version)
        }
        for (att in attachments) {
            attachmentDao.insert(att)
        }
    }

    // ===== 内部转换：HandoffPayload <-> HandoffPayloadDto =====

    private fun payloadToDto(payload: HandoffPayload): HandoffPayloadDto {
        return HandoffPayloadDto(
            conversations = payload.conversations.map { c ->
                HandoffConversationDto(
                    id = c.id,
                    title = c.title,
                    profileKey = c.profileKey,
                    createdAt = c.createdAt,
                    updatedAt = c.updatedAt,
                    pinned = c.pinned,
                    archivedAt = c.archivedAt,
                    lastMessagePreview = c.lastMessagePreview,
                    tokenCount = c.tokenCount,
                    messages = c.messages.map { m ->
                        HandoffMessageDto(
                            id = m.id,
                            role = m.role,
                            content = m.content,
                            reasoning = m.reasoning,
                            createdAt = m.createdAt,
                            isStreaming = m.isStreaming,
                            searchResults = m.searchResults,
                            currentVersion = m.currentVersion,
                            versionCount = m.versionCount,
                            versions = m.versions.map { version ->
                                HandoffMessageVersionDto(
                                    versionIndex = version.versionIndex,
                                    content = version.content,
                                    reasoning = version.reasoning,
                                    searchResults = version.searchResults
                                )
                            },
                            attachments = m.attachments.map { a ->
                                HandoffAttachmentDto(
                                    id = a.id,
                                    type = a.type,
                                    base64String = a.base64String,
                                    fileName = a.fileName,
                                    mimeType = a.mimeType,
                                    sizeBytes = a.sizeBytes
                                )
                            }
                        )
                    }
                )
            }
        )
    }

    private fun dtoToPayload(dto: HandoffPayloadDto): HandoffPayload {
        return HandoffPayload(
            conversations = dto.conversations.map { c ->
                asia.ownbangdream.yunoseek.data.handoff.HandoffConversation(
                    id = c.id,
                    title = c.title,
                    profileKey = c.profileKey,
                    createdAt = c.createdAt,
                    updatedAt = c.updatedAt,
                    pinned = c.pinned,
                    archivedAt = c.archivedAt,
                    lastMessagePreview = c.lastMessagePreview,
                    tokenCount = c.tokenCount,
                    messages = c.messages.map { m ->
                        asia.ownbangdream.yunoseek.data.handoff.HandoffMessage(
                            id = m.id,
                            role = m.role,
                            content = m.content,
                            reasoning = m.reasoning,
                            createdAt = m.createdAt,
                            isStreaming = m.isStreaming,
                            searchResults = m.searchResults,
                            currentVersion = m.currentVersion,
                            versionCount = m.versionCount,
                            versions = m.versions.map { version ->
                                asia.ownbangdream.yunoseek.data.handoff.HandoffMessageVersion(
                                    versionIndex = version.versionIndex,
                                    content = version.content,
                                    reasoning = version.reasoning,
                                    searchResults = version.searchResults
                                )
                            },
                            attachments = m.attachments.map { a ->
                                asia.ownbangdream.yunoseek.data.handoff.HandoffAttachment(
                                    id = a.id,
                                    type = a.type,
                                    base64String = a.base64String,
                                    fileName = a.fileName,
                                    mimeType = a.mimeType,
                                    sizeBytes = a.sizeBytes
                                )
                            }
                        )
                    }
                )
            }
        )
    }
}
