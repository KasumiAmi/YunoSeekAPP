// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/HandoffPayloadDto.kt
package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 引继码创建响应（POST /api/handoff/create）。
 */
@Serializable
data class HandoffCreateResponseDto(
    @SerialName("token") val token: String
)

/**
 * 引继码负载（POST /api/handoff/pull 响应、POST /api/handoff/push 请求体的 snapshot 字段）。
 *
 * 注：与 [asia.ownbangdream.yunoseek.data.handoff.HandoffPayload] 同构，
 * 网络层用 DTO 表示，业务层用 HandoffPayload；二者通过 HandoffConverter 互转。
 */
@Serializable
data class HandoffPayloadDto(
    @SerialName("conversations") val conversations: List<HandoffConversationDto> = emptyList(),
    @SerialName("deletedConversations") val deletedConversations: List<HandoffDeletionDto> = emptyList()
)

/** Deletion tombstone used to propagate conversation removals across devices. */
@Serializable
data class HandoffDeletionDto(
    @SerialName("id") val id: String,
    @SerialName("deletedAt") val deletedAt: Long
)

/**
 * pull 请求体（POST /api/handoff/pull）。
 * snapshot 可选：传入时服务端做双向合并，不传时仅返回服务端数据。
 */
@Serializable
data class HandoffPullRequestDto(
    @SerialName("token") val token: String,
    @SerialName("snapshot") val snapshot: HandoffPayloadDto? = null
)

/**
 * 引继码 pull/push 的统一响应。服务端同时保留根级 conversations 以兼容旧客户端，
 * 新客户端优先读取 snapshot，这样删除墓碑等字段不会被丢弃。
 */
@Serializable
data class HandoffSyncResponseDto(
    @SerialName("snapshot") val snapshot: HandoffPayloadDto? = null,
    @SerialName("conversations") val conversations: List<HandoffConversationDto> = emptyList(),
    @SerialName("deletedConversations") val deletedConversations: List<HandoffDeletionDto> = emptyList(),
    @SerialName("savedAt") val savedAt: Long? = null,
    @SerialName("conversationCount") val conversationCount: Int? = null
) {
    fun payload(): HandoffPayloadDto = snapshot ?: HandoffPayloadDto(
        conversations = conversations,
        deletedConversations = deletedConversations
    )
}

/**
 * push 请求体（POST /api/handoff/push）。
 */
@Serializable
data class HandoffPushRequestDto(
    @SerialName("token") val token: String,
    @SerialName("snapshot") val snapshot: HandoffPayloadDto
)

@Serializable
data class HandoffConversationDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String = "New Conversation",
    @SerialName("profileKey") val profileKey: String = "yuno",
    @SerialName("createdAt") val createdAt: Long = 0L,
    @SerialName("updatedAt") val updatedAt: Long = 0L,
    @SerialName("pinned") val pinned: Boolean = false,
    @SerialName("archivedAt") val archivedAt: Long? = null,
    @SerialName("lastMessagePreview") val lastMessagePreview: String? = null,
    @SerialName("tokenCount") val tokenCount: Long = 0L,
    @SerialName("messages") val messages: List<HandoffMessageDto> = emptyList()
)

@Serializable
data class HandoffMessageDto(
    @SerialName("id") val id: String,
    @SerialName("role") val role: String = "assistant",
    @SerialName("content") val content: String = "",
    @SerialName("reasoning") val reasoning: String? = null,
    @SerialName("createdAt") val createdAt: Long = 0L,
    @SerialName("isStreaming") val isStreaming: Boolean = false,
    @SerialName("searchResults") val searchResults: String? = null,
    @SerialName("currentVersion") val currentVersion: Int = 0,
    @SerialName("versionCount") val versionCount: Int = 1,
    @SerialName("versions") val versions: List<HandoffMessageVersionDto> = emptyList(),
    @SerialName("attachments") val attachments: List<HandoffAttachmentDto> = emptyList()
)

@Serializable
data class HandoffMessageVersionDto(
    @SerialName("versionIndex") val versionIndex: Int,
    @SerialName("content") val content: String,
    @SerialName("reasoning") val reasoning: String?,
    @SerialName("searchResults") val searchResults: String?
)

@Serializable
data class HandoffAttachmentDto(
    @SerialName("id") val id: String = "",
    @SerialName("type") val type: String = "FILE",
    @SerialName("base64String") val base64String: String = "",
    @SerialName("fileName") val fileName: String? = null,
    @SerialName("mimeType") val mimeType: String = "application/octet-stream",
    @SerialName("sizeBytes") val sizeBytes: Long = 0L,
    // Web handoff uses these lightweight preview fields. Native attachments
    // continue to use base64String/fileName/mimeType/sizeBytes.
    @SerialName("name") val name: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("size") val size: Long? = null
)
