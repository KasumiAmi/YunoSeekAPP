// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffPayload.kt
package asia.ownbangdream.yunoseek.data.handoff

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 引继码负载（spec 5.4）。
 *
 * 与 [asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto] 同构，
 * 但这是业务层模型；网络层用 DTO。二者通过 [HandoffConverter] 互转。
 *
 * 时间戳统一用 epoch millis（Long）。
 */
@Serializable
data class HandoffPayload(
    @SerialName("conversations") val conversations: List<HandoffConversation> = emptyList()
) {
    companion object {
        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}

@Serializable
data class HandoffConversation(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("profileKey") val profileKey: String,
    @SerialName("createdAt") val createdAt: Long,
    @SerialName("updatedAt") val updatedAt: Long,
    @SerialName("pinned") val pinned: Boolean,
    @SerialName("archivedAt") val archivedAt: Long?,
    @SerialName("lastMessagePreview") val lastMessagePreview: String?,
    @SerialName("tokenCount") val tokenCount: Long,
    @SerialName("messages") val messages: List<HandoffMessage> = emptyList()
)

@Serializable
data class HandoffMessage(
    @SerialName("id") val id: String,
    @SerialName("role") val role: String,
    @SerialName("content") val content: String,
    @SerialName("reasoning") val reasoning: String?,
    @SerialName("createdAt") val createdAt: Long,
    @SerialName("isStreaming") val isStreaming: Boolean,
    @SerialName("searchResults") val searchResults: String?,
    @SerialName("currentVersion") val currentVersion: Int = 0,
    @SerialName("versionCount") val versionCount: Int = 1,
    @SerialName("versions") val versions: List<HandoffMessageVersion> = emptyList(),
    @SerialName("attachments") val attachments: List<HandoffAttachment> = emptyList()
)

@Serializable
data class HandoffMessageVersion(
    @SerialName("versionIndex") val versionIndex: Int,
    @SerialName("content") val content: String,
    @SerialName("reasoning") val reasoning: String?,
    @SerialName("searchResults") val searchResults: String?
)

@Serializable
data class HandoffAttachment(
    @SerialName("id") val id: String,
    @SerialName("type") val type: String,
    @SerialName("base64String") val base64String: String,
    @SerialName("fileName") val fileName: String?,
    @SerialName("mimeType") val mimeType: String,
    @SerialName("sizeBytes") val sizeBytes: Long,
    @SerialName("name") val name: String? = null,
    @SerialName("url") val url: String? = null,
    @SerialName("size") val size: Long? = null
)
