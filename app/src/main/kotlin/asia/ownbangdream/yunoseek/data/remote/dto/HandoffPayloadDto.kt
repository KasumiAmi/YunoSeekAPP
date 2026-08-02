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
    @SerialName("conversations") val conversations: List<HandoffConversationDto> = emptyList()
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
    @SerialName("title") val title: String,
    @SerialName("profileKey") val profileKey: String,
    @SerialName("createdAt") val createdAt: Long,
    @SerialName("updatedAt") val updatedAt: Long,
    @SerialName("pinned") val pinned: Boolean,
    @SerialName("archivedAt") val archivedAt: Long?,
    @SerialName("lastMessagePreview") val lastMessagePreview: String?,
    @SerialName("tokenCount") val tokenCount: Long,
    @SerialName("messages") val messages: List<HandoffMessageDto> = emptyList()
)

@Serializable
data class HandoffMessageDto(
    @SerialName("id") val id: String,
    @SerialName("role") val role: String,
    @SerialName("content") val content: String,
    @SerialName("reasoning") val reasoning: String?,
    @SerialName("createdAt") val createdAt: Long,
    @SerialName("isStreaming") val isStreaming: Boolean,
    @SerialName("searchResults") val searchResults: String?,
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
    @SerialName("id") val id: String,
    @SerialName("type") val type: String,
    @SerialName("base64String") val base64String: String,
    @SerialName("fileName") val fileName: String?,
    @SerialName("mimeType") val mimeType: String,
    @SerialName("sizeBytes") val sizeBytes: Long
)
