// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt
package asia.ownbangdream.yunoseek.data.repository

import androidx.room.withTransaction
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.dto.AuthSnapshotRequestDto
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
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffAttachmentDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffConversationDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffDeletionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageVersionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPullRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPushRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.ModelHealthDto
import asia.ownbangdream.yunoseek.data.remote.dto.SummarizeRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.remote.sse.SseParser
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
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
    private val handoffMutex = Mutex()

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
        settings.markHandoffConversationDeleted(id)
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
                conversationDao.touchUpdatedAt(conversationId, Instant.now())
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
            // 按行读取；SSE 的空行会完成一个事件，必须在响应结束前发射 delta。
            val source = response.source()
            while (true) {
                val line = source.readUtf8Line() ?: break
                val events = parser.parse("$line\n")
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

    /**
     * Ask the server-side title provider to summarize the first user message.
     * The server owns provider selection so the Android client only supplies
     * the message and UI locale.
     */
    suspend fun summarizeConversation(firstMessage: String, locale: String): String? {
        val text = firstMessage.trim()
        if (text.isEmpty()) return null

        return api.summarize(
            SummarizeRequestDto(
                messages = listOf(ChatMessageDto(role = "user", content = text)),
                locale = locale
            )
        ).title.trim().takeIf { it.isNotEmpty() }
    }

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
    suspend fun pushHandoff(token: String) = handoffMutex.withLock {
        val response = api.pushHandoff(
            HandoffPushRequestDto(
                token = token,
                snapshot = buildHandoffSnapshot()
            )
        )
        applyHandoffPayload(response.payload())
    }

    /**
     * Bidirectional foreground sync: send the local snapshot through the
     * server's merge-capable pull endpoint, then apply the merged response.
     */
    suspend fun syncHandoff(token: String) = handoffMutex.withLock {
        val merged = api.pullHandoff(
            HandoffPullRequestDto(
                token = token,
                snapshot = buildHandoffSnapshot()
            )
        )
        applyHandoffPayload(merged.payload())
    }

    /**
     * Synchronize the local Room snapshot with the authenticated account.
     * Account sync deliberately reuses the handoff conversion and merge
     * application path so a failed request never clears local conversations.
     */
    suspend fun syncAccountSnapshot(authApi: AuthApi) = handoffMutex.withLock {
        val snapshotJson = HANDOFF_JSON.encodeToJsonElement(buildHandoffSnapshot()).jsonObject
        val mergedJson = authApi.syncAccountSnapshot(AuthSnapshotRequestDto(snapshotJson)).snapshot
            ?: return@withLock
        val merged = runCatching {
            HANDOFF_JSON.decodeFromJsonElement<HandoffPayloadDto>(mergedJson)
        }.getOrNull() ?: return@withLock
        applyHandoffPayload(merged)
    }

    /**
     * 拉取引继码：API → DTO → HandoffConverter → 插入数据库。
     */
    suspend fun pullHandoff(token: String) = handoffMutex.withLock {
        val response = api.pullHandoff(HandoffPullRequestDto(token = token))
        applyHandoffPayload(response.payload())
    }

    private suspend fun buildHandoffSnapshot(): HandoffPayloadDto {
        val convList = conversationDao.search("%%").first()
        val currentSettings = settings.settingsFlow.first()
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

        return payloadToDto(
            HandoffConverter.toPayload(
                conversations = convList,
                messages = messagesMap,
                attachments = attachmentsMap,
                versions = versionsMap
            ),
            deletedConversations = currentSettings.handoffDeletedConversations
                .map { (id, deletedAt) -> HandoffDeletionDto(id = id, deletedAt = deletedAt) }
        )
    }

    private suspend fun applyHandoffPayload(dto: HandoffPayloadDto) {
        val payload = dtoToPayload(dto)
        val (conversations, messages, attachments, versions) = HandoffConverter.toEntities(payload)
        val deletions = dto.deletedConversations
            .filter { it.id.isNotBlank() && it.deletedAt > 0L }
            .associate { it.id to it.deletedAt }

        database.withTransaction {
            for ((id, deletedAt) in deletions) {
                val local = conversationDao.getById(id)
                if (local != null && deletedAt >= local.updatedAt.toEpochMilli()) {
                    conversationDao.deleteById(id)
                }
            }

            for (conv in conversations) {
                val deletedAt = deletions[conv.id]
                if (deletedAt != null && deletedAt >= conv.updatedAt.toEpochMilli()) continue

                // A merged snapshot is authoritative for this conversation. Replacing
                // the subtree prevents stale messages, versions, or attachments from
                // surviving after a message edit/delete on another device.
                conversationDao.deleteById(conv.id)
                conversationDao.upsert(conv)
                messages.filter { it.conversationId == conv.id }.forEach { messageDao.upsert(it) }
                val messageIds = messages.asSequence().filter { it.conversationId == conv.id }.map { it.id }.toSet()
                versions.filter { it.messageId in messageIds }.forEach { messageDao.upsertVersion(it) }
                attachments.filter { it.messageId in messageIds }.forEach { attachmentDao.insert(it) }
            }
        }

        // A newer recreation clears the local tombstone; an older/equal remote
        // conversation remains deleted and its tombstone is retained.
        for (conv in conversations) {
            val deletedAt = deletions[conv.id]
            if (deletedAt == null || conv.updatedAt.toEpochMilli() > deletedAt) {
                settings.clearHandoffConversationDeleted(conv.id)
            }
        }
    }

    // ===== 内部转换：HandoffPayload <-> HandoffPayloadDto =====

    private fun payloadToDto(
        payload: HandoffPayload,
        deletedConversations: List<HandoffDeletionDto> = emptyList()
    ): HandoffPayloadDto {
        return HandoffPayloadDto(
            deletedConversations = deletedConversations,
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
                                    type = a.mimeType.ifBlank { a.type },
                                    // Image previews travel in url so the same
                                    // base64 payload is not duplicated in the
                                    // 5 MB handoff request body.
                                    base64String = if (a.mimeType.startsWith("image/", ignoreCase = true)) {
                                        ""
                                    } else {
                                        a.base64String
                                    },
                                    fileName = a.fileName,
                                    mimeType = a.mimeType,
                                    sizeBytes = a.sizeBytes,
                                    name = a.fileName,
                                    url = attachmentPreviewUrl(a),
                                    size = a.sizeBytes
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
                                    sizeBytes = a.sizeBytes,
                                    name = a.name,
                                    url = a.url,
                                    size = a.size
                                )
                            }
                        )
                    }
                )
            }
        )
    }

    private fun attachmentPreviewUrl(
        attachment: asia.ownbangdream.yunoseek.data.handoff.HandoffAttachment
    ): String? {
        val mime = attachment.mimeType.trim()
        val base64 = attachment.base64String.trim()
        return if (mime.startsWith("image/", ignoreCase = true) && base64.isNotBlank()) {
            "data:$mime;base64,$base64"
        } else {
            attachment.url
        }
    }

    private companion object {
        val HANDOFF_JSON: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
