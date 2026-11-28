package asia.ownbangdream.yunoseek.data.repository

import androidx.room.withTransaction
import asia.ownbangdream.yunoseek.data.attachment.AttachmentFileStore
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.handoff.HandoffConverter
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import asia.ownbangdream.yunoseek.data.remote.RetryPolicy
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.AuthHandoffClaimRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthSnapshotRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffDeletionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPullRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPushRequestDto
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

@Singleton
class SyncRepository @Inject constructor(
    private val database: YunoSeekDatabase,
    private val settings: SettingsRepository,
    private val api: YunoSeekApi,
    private val fileStore: AttachmentFileStore? = null
) {
    private val conversationDao get() = database.conversationDao()
    private val messageDao get() = database.messageDao()
    private val attachmentDao get() = database.attachmentDao()
    private val syncMutex = Mutex()

    suspend fun setHandoffToken(token: String?) {
        settings.setHandoffToken(token)
    }

    suspend fun createHandoffToken(): String {
        return RetryPolicy.execute(maxAttempts = 2) {
            api.createHandoff().token
        }
    }

    suspend fun pushHandoff(token: String) = syncMutex.withLock {
        val snapshot = buildHandoffSnapshot()
        val response = RetryPolicy.execute(maxAttempts = 2) {
            api.pushHandoff(HandoffPushRequestDto(token = token, snapshot = snapshot))
        }
        applyHandoffPayload(response.payload())
    }

    suspend fun syncHandoff(token: String) = syncMutex.withLock {
        val snapshot = buildHandoffSnapshot()
        val merged = RetryPolicy.execute(maxAttempts = 2) {
            api.pullHandoff(HandoffPullRequestDto(token = token, snapshot = snapshot))
        }
        applyHandoffPayload(merged.payload())
    }

    suspend fun pullHandoff(token: String) = syncMutex.withLock {
        val response = RetryPolicy.execute(maxAttempts = 2) {
            api.pullHandoff(HandoffPullRequestDto(token = token))
        }
        applyHandoffPayload(response.payload())
    }

    suspend fun syncAccountSnapshot(authApi: AuthApi) = syncMutex.withLock {
        val snapshotJson = HANDOFF_JSON.encodeToJsonElement(buildHandoffSnapshot()).jsonObject
        val mergedJson = RetryPolicy.execute(maxAttempts = 2) {
            authApi.syncAccountSnapshot(AuthSnapshotRequestDto(snapshotJson)).snapshot
        } ?: return@withLock
        val merged = runCatching {
            HANDOFF_JSON.decodeFromJsonElement<HandoffPayloadDto>(mergedJson)
        }.getOrNull() ?: return@withLock
        applyHandoffPayload(merged)
    }

    /**
     * Claim a guest handoff token into the authenticated account and merge its snapshot locally.
     */
    suspend fun claimHandoff(authApi: AuthApi, token: String): String {
        val normalized = token.trim()
        require(normalized.isNotEmpty()) { "Handoff token must not be blank" }
        val claimed = syncMutex.withLock {
            val response = authApi.claimHandoff(AuthHandoffClaimRequestDto(normalized))
            val nextToken = response.token.trim().ifBlank { normalized }
            response.snapshot?.let { snapshotJson ->
                runCatching {
                    HANDOFF_JSON.decodeFromJsonElement<HandoffPayloadDto>(snapshotJson)
                }.getOrNull()?.let { applyHandoffPayload(it) }
            }
            settings.setHandoffToken(nextToken)
            nextToken
        }
        syncAccountSnapshot(authApi)
        return claimed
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

        val cardFavorites = currentSettings.handoffCardFavoritesJson
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { HANDOFF_JSON.parseToJsonElement(it) }.getOrNull() }

        return HandoffConverter.toPayload(
            conversations = convList,
            messages = messagesMap,
            attachments = attachmentsMap,
            versions = versionsMap,
            deletedConversations = currentSettings.handoffDeletedConversations
                .map { (id, deletedAt) -> HandoffDeletionDto(id = id, deletedAt = deletedAt) },
            messageTombstones = currentSettings.handoffMessageTombstones
                .map { (id, deletedAt) -> HandoffDeletionDto(id = id, deletedAt = deletedAt) },
            cardFavorites = cardFavorites,
            cardFavoritesUpdatedAt = currentSettings.handoffCardFavoritesUpdatedAt,
            fileStore = fileStore
        )
    }

    /**
     * Diff-based transactional merge: preserves unchanged local rows & attachment files,
     * propagates conversation/message tombstones, and retains Web passthrough fields.
     */
    internal suspend fun applyHandoffPayload(dto: HandoffPayloadDto) {
        val currentSettings = settings.settingsFlow.first()
        val remoteCardFavorites = dto.cardFavorites?.toString()
        val remoteFavUpdatedAt = dto.cardFavoritesUpdatedAt
        val localFavUpdatedAt = currentSettings.handoffCardFavoritesUpdatedAt ?: 0L
        if (remoteCardFavorites != null && (remoteFavUpdatedAt == null || remoteFavUpdatedAt >= localFavUpdatedAt)) {
            settings.updateHandoffCardFavorites(remoteCardFavorites, remoteFavUpdatedAt)
        }

        val entities = HandoffConverter.toEntities(dto, fileStore = fileStore)
        val deletions = dto.deletedConversations
            .filter { it.id.isNotBlank() && it.deletedAt > 0L }
            .associate { it.id to it.deletedAt }

        val mergedMessageTombstones = mutableMapOf<String, Long>().apply {
            putAll(currentSettings.handoffMessageTombstones)
            dto.messageTombstones
                .filter { it.id.isNotBlank() && it.deletedAt > 0L }
                .forEach { entry ->
                    this[entry.id] = maxOf(this[entry.id] ?: Long.MIN_VALUE, entry.deletedAt)
                }
        }
        val deadMessageIds = mergedMessageTombstones.keys

        val pathsToDelete = mutableListOf<String>()

        database.withTransaction {
            for ((id, deletedAt) in deletions) {
                val local = conversationDao.getById(id)
                if (local != null && deletedAt >= local.updatedAt.toEpochMilli()) {
                    pathsToDelete += attachmentDao.getLocalPathsByConversation(id)
                    conversationDao.deleteById(id)
                }
            }

            val messagesByConv = entities.messages.groupBy { it.conversationId }
            val versionsByMsg = entities.versions.groupBy { it.messageId }
            val attachmentsByMsg = entities.attachments.groupBy { it.messageId }

            for (conv in entities.conversations) {
                val deletedAt = deletions[conv.id]
                if (deletedAt != null && deletedAt >= conv.updatedAt.toEpochMilli()) continue

                val existingConv = conversationDao.getById(conv.id)
                if (existingConv != conv) {
                    conversationDao.upsert(conv)
                }

                val targetMsgs = (messagesByConv[conv.id] ?: emptyList())
                    .filterNot { it.id in deadMessageIds }
                val targetMsgIds = targetMsgs.mapTo(mutableSetOf()) { it.id }

                val existingWithAttachments = messageDao.getByConversationWithAttachments(conv.id)
                val existingById = existingWithAttachments.associateBy { it.message.id }

                for (existing in existingWithAttachments) {
                    if (existing.message.id !in targetMsgIds) {
                        existing.attachments.mapNotNullTo(pathsToDelete) { it.localPath }
                        messageDao.delete(existing.message)
                    }
                }

                for (msg in targetMsgs) {
                    val existing = existingById[msg.id]
                    if (existing?.message != msg) {
                        messageDao.upsert(msg)
                    }

                    val targetVersions = versionsByMsg[msg.id] ?: emptyList()
                    val existingVersions = messageDao.observeVersions(msg.id).first().associateBy { it.versionIndex }
                    for (version in targetVersions) {
                        if (existingVersions[version.versionIndex] != version) {
                            messageDao.upsertVersion(version)
                        }
                    }

                    val targetAtts = attachmentsByMsg[msg.id] ?: emptyList()
                    val existingAtts = existing?.attachments?.associateBy { it.id }.orEmpty()
                    for (att in targetAtts) {
                        val prev = existingAtts[att.id]
                        if (prev == null) {
                            attachmentDao.insert(att)
                        } else if (prev.localPath.isNullOrBlank() && !att.localPath.isNullOrBlank()) {
                            attachmentDao.insert(att)
                        } else if (prev.localPath != null && att.localPath == null) {
                            // Keep already materialized local file rather than regressing to Base64.
                            continue
                        } else if (prev != att) {
                            attachmentDao.insert(att)
                        }
                    }
                }
            }
        }

        if (pathsToDelete.isNotEmpty()) {
            fileStore?.deleteFiles(pathsToDelete)
        }

        if (dto.messageTombstones.isNotEmpty()) {
            dto.messageTombstones.forEach { entry ->
                settings.markHandoffMessagesDeleted(listOf(entry.id), entry.deletedAt)
            }
        }

        for (conv in entities.conversations) {
            val deletedAt = deletions[conv.id]
            if (deletedAt == null || conv.updatedAt.toEpochMilli() > deletedAt) {
                settings.clearHandoffConversationDeleted(conv.id)
            }
        }
    }

    private companion object {
        val HANDOFF_JSON: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
