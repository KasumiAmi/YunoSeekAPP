// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/HandoffPayloadDto.kt
package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

@Serializable
data class HandoffCreateResponseDto(
    @SerialName("token") val token: String
)

/**
 * Unified handoff/account snapshot payload matching server.js `sanitizeHandoffSnapshot`.
 */
@Serializable
data class HandoffPayloadDto(
    @SerialName("conversations") val conversations: List<HandoffConversationDto> = emptyList(),
    @SerialName("deletedConversations") val deletedConversations: List<HandoffDeletionDto> = emptyList(),
    @SerialName("messageTombstones") val messageTombstones: List<HandoffDeletionDto> = emptyList(),
    @SerialName("cardFavorites") val cardFavorites: JsonElement? = null,
    @SerialName("cardFavoritesUpdatedAt") val cardFavoritesUpdatedAt: Long? = null,
    @SerialName("ui") val ui: JsonElement? = null,
    @SerialName("activeConversationId") val activeConversationId: String? = null
) {
    companion object {
        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}

@Serializable
data class HandoffDeletionDto(
    @SerialName("id") val id: String,
    @SerialName("deletedAt") val deletedAt: Long
)

@Serializable
data class HandoffPullRequestDto(
    @SerialName("token") val token: String,
    @SerialName("snapshot") val snapshot: HandoffPayloadDto? = null
)

@Serializable
data class HandoffSyncResponseDto(
    @SerialName("snapshot") val snapshot: HandoffPayloadDto? = null,
    @SerialName("conversations") val conversations: List<HandoffConversationDto> = emptyList(),
    @SerialName("deletedConversations") val deletedConversations: List<HandoffDeletionDto> = emptyList(),
    @SerialName("messageTombstones") val messageTombstones: List<HandoffDeletionDto> = emptyList(),
    @SerialName("cardFavorites") val cardFavorites: JsonElement? = null,
    @SerialName("cardFavoritesUpdatedAt") val cardFavoritesUpdatedAt: Long? = null,
    @SerialName("savedAt") val savedAt: Long? = null,
    @SerialName("conversationCount") val conversationCount: Int? = null
) {
    fun payload(): HandoffPayloadDto = snapshot ?: HandoffPayloadDto(
        conversations = conversations,
        deletedConversations = deletedConversations,
        messageTombstones = messageTombstones,
        cardFavorites = cardFavorites,
        cardFavoritesUpdatedAt = cardFavoritesUpdatedAt
    )
}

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
    @SerialName("attachments") val attachments: List<HandoffAttachmentDto> = emptyList(),
    @SerialName("usage") val usage: JsonElement? = null
)

@Serializable
data class HandoffMessageVersionDto(
    @SerialName("versionIndex") val versionIndex: Int,
    @SerialName("content") val content: String,
    @SerialName("reasoning") val reasoning: String?,
    @SerialName("searchResults") val searchResults: String?,
    @SerialName("usage") val usage: JsonElement? = null
)

@Serializable
data class HandoffAttachmentDto(
    @SerialName("id") val id: String = "",
    @SerialName("type") val type: String = "FILE",
    @SerialName("base64String") val base64String: String = "",
    @SerialName("fileName") val fileName: String? = null,
    @SerialName("mimeType") val mimeType: String = "application/octet-stream",
    @SerialName("sizeBytes") val sizeBytes: Long = 0L,
    @SerialName("name") val name: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("size") val size: Long? = null
)
