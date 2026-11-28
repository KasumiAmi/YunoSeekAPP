// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt
package asia.ownbangdream.yunoseek.data.repository

import androidx.room.withTransaction
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.attachment.AttachmentFileStore
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.data.remote.RetryPolicy
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.SummarizeRequestDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.remote.sse.SseParser
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/**
 * Focused chat & persistence repository:
 * - Conversations / Messages / Versions / Attachments CRUD
 * - Streaming SSE chat and title summarization
 */
@Singleton
class ChatRepository @Inject constructor(
    private val database: YunoSeekDatabase,
    private val settings: SettingsRepository,
    private val api: YunoSeekApi,
    private val fileStore: AttachmentFileStore? = null
) {

    private val conversationDao get() = database.conversationDao()
    private val messageDao get() = database.messageDao()
    private val attachmentDao get() = database.attachmentDao()

    // ===== Conversation operations =====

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
        val paths = attachmentDao.getLocalPathsByConversation(id)
        settings.markHandoffConversationDeleted(id)
        conversationDao.deleteById(id)
        if (paths.isNotEmpty()) {
            fileStore?.deleteFiles(paths)
        }
    }

    suspend fun getConversationProfileKey(id: String): String? =
        conversationDao.getById(id)?.profileKey

    // ===== Message operations =====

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
        for (draft in drafts) {
            val entity = if (draft.localPath == null && draft.base64String.isNotBlank() && fileStore != null) {
                val savedPath = fileStore.saveBase64(draft.id, draft.base64String, draft.mimeType)
                if (savedPath != null) {
                    draft.copy(localPath = savedPath, base64String = "").toEntity(messageId)
                } else {
                    draft.toEntity(messageId)
                }
            } else {
                draft.toEntity(messageId)
            }
            attachmentDao.insert(entity)
        }
    }

    suspend fun encodeAttachmentDataUri(attachment: AttachmentEntity): String? =
        withContext(Dispatchers.IO) {
            val inlinePayload = attachment.base64String.substringAfter("base64,", attachment.base64String).trim()
            val base64 = inlinePayload.ifBlank {
                fileStore?.readBase64(attachment.localPath).orEmpty()
            }
            if (base64.isBlank()) null else "data:${attachment.mimeType};base64,$base64"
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

    suspend fun updateMessageUsageJson(id: String, usageJson: String?) {
        messageDao.updateUsageJson(id, usageJson)
    }

    suspend fun finalizeMessage(
        id: String,
        content: String,
        reasoning: String?,
        searchResults: String?,
        usageJson: String?,
        isStreaming: Boolean = false
    ) {
        messageDao.finalizeMessage(id, content, reasoning, searchResults, usageJson, isStreaming)
    }

    suspend fun updateConversationTitle(id: String, title: String) {
        conversationDao.updateTitle(id, title, Instant.now())
    }

    suspend fun updateConversationPreview(id: String, preview: String) {
        conversationDao.updateLastMessagePreview(id, preview, Instant.now())
    }

    suspend fun getMessages(conversationId: String): List<MessageEntity> =
        messageDao.getByConversation(conversationId)

    suspend fun getMessagesWithAttachments(
        conversationId: String
    ): List<MessageWithAttachments> =
        messageDao.getByConversationWithAttachments(conversationId)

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
                searchResults = current.searchResults,
                usageJson = current.usageJson
            )
        )
        messageDao.upsert(
            current.copy(
                content = "",
                reasoning = null,
                searchResults = null,
                usageJson = null,
                isStreaming = true,
                currentVersion = nextVersion,
                versionCount = nextVersion + 1
            )
        )
        nextVersion
    }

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
                    searchResults = current.searchResults,
                    usageJson = current.usageJson
                )
            )
            messageDao.upsert(
                current.copy(
                    content = target.content,
                    reasoning = target.reasoning,
                    searchResults = target.searchResults,
                    usageJson = target.usageJson,
                    isStreaming = false,
                    currentVersion = targetVersion,
                    versionCount = versionCount
                )
            )
            true
        }

    suspend fun deleteFromMessage(conversationId: String, messageId: String) {
        val deletedIds = mutableListOf<String>()
        val pathsToDelete = mutableListOf<String>()
        database.withTransaction {
            val messages = messageDao.getByConversation(conversationId)
                .sortedBy { it.createdAt }
            val selectedIndex = messages.indexOfFirst { it.id == messageId }
            if (selectedIndex >= 0) {
                val dropped = messages.drop(selectedIndex)
                for (msg in dropped) {
                    deletedIds += msg.id
                    attachmentDao.getByMessage(msg.id).mapNotNullTo(pathsToDelete) { it.localPath }
                    messageDao.delete(msg)
                }
                conversationDao.touchUpdatedAt(conversationId, Instant.now())
            }
        }
        if (deletedIds.isNotEmpty()) {
            settings.markHandoffMessagesDeleted(deletedIds)
        }
        if (pathsToDelete.isNotEmpty()) {
            fileStore?.deleteFiles(pathsToDelete)
        }
    }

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

    fun chatStream(request: ChatRequestDto): Flow<SseEvent> = flow {
        val response = RetryPolicy.execute(maxAttempts = 2) {
            api.chatStream(request)
        }
        val parser = SseParser()
        try {
            val source = response.source()
            while (true) {
                val line = source.readUtf8Line() ?: break
                val events = parser.parse("$line\n")
                for (event in events) {
                    emit(event)
                }
            }
            val finalEvents = parser.parse("\n\n")
            for (event in finalEvents) {
                emit(event)
            }
        } finally {
            response.close()
        }
    }.flowOn(Dispatchers.IO)

    suspend fun summarizeConversation(firstMessage: String, locale: String): String? {
        val text = firstMessage.trim()
        if (text.isEmpty()) return null

        return RetryPolicy.execute(maxAttempts = 2) {
            api.summarize(
                SummarizeRequestDto(
                    messages = listOf(ChatMessageDto(role = "user", content = text)),
                    locale = locale
                )
            )
        }.title.trim().takeIf { it.isNotEmpty() }
    }
}
