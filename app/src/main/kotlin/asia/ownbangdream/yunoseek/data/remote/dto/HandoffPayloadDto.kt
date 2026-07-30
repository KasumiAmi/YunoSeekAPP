// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/HandoffPayloadDto.kt
package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 引继码创建响应（POST /api/handoff）。
 */
@Serializable
data class HandoffCreateResponseDto(
    @SerialName("token") val token: String
)

/**
 * 引继码负载（GET /api/handoff/{token}、POST /api/handoff/{token}/push）。
 *
 * 注：与 [asia.ownbangdream.yunoseek.data.handoff.HandoffPayload] 同构，
 * 网络层用 DTO 表示，业务层用 HandoffPayload；二者通过 HandoffConverter 互转。
 */
@Serializable
data class HandoffPayloadDto(
    @SerialName("conversations") val conversations: List<HandoffConversationDto> = emptyList()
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
    @SerialName("attachments") val attachments: List<HandoffAttachmentDto> = emptyList()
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
