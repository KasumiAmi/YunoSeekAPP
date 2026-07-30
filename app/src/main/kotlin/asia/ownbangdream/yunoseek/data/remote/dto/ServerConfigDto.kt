// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt
package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 服务器配置（GET /api/config）。
 */
@Serializable
data class ServerConfigDto(
    @SerialName("models") val models: List<ModelInfo> = emptyList(),
    @SerialName("apiKeys") val apiKeys: Map<String, String> = emptyMap(),
    @SerialName("captchaEnabled") val captchaEnabled: Boolean = false,
    @SerialName("announcementEnabled") val announcementEnabled: Boolean = false
)

@Serializable
data class ModelInfo(
    @SerialName("key") val key: String,
    @SerialName("name") val name: String,
    @SerialName("provider") val provider: String
)

/**
 * 模型健康（GET /api/model-health）。
 */
@Serializable
data class ModelHealthDto(
    @SerialName("models") val models: List<ModelHealthItem> = emptyList()
)

@Serializable
data class ModelHealthItem(
    @SerialName("key") val key: String,
    @SerialName("status") val status: String
)

/**
 * 聊天请求（POST /api/chat/stream）。
 */
@Serializable
data class ChatRequestDto(
    @SerialName("model") val model: String,
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("stream") val stream: Boolean = true,
    @SerialName("temperature") val temperature: Double? = null
)

@Serializable
data class ChatMessageDto(
    @SerialName("role") val role: String,
    @SerialName("content") val content: String
)

/**
 * 流式 delta（OpenAI 兼容）。
 */
@Serializable
data class ChatStreamDeltaDto(
    @SerialName("choices") val choices: List<DeltaChoice> = emptyList()
)

@Serializable
data class DeltaChoice(
    @SerialName("delta") val delta: DeltaContent,
    @SerialName("index") val index: Int = 0
)

@Serializable
data class DeltaContent(
    @SerialName("content") val content: String? = null,
    @SerialName("reasoning_content") val reasoningContent: String? = null
)

/**
 * 摘要请求（POST /api/summarize）。
 */
@Serializable
data class SummarizeRequestDto(
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("model") val model: String
)

/**
 * 摘要响应（POST /api/summarize）。
 */
@Serializable
data class SummarizeResponseDto(
    @SerialName("title") val title: String
)

/**
 * 番剧放送日程（GET /api/anime-schedule）。
 */
@Serializable
data class AnimeScheduleDto(
    @SerialName("schedule") val schedule: List<AnimeDay> = emptyList()
)

@Serializable
data class AnimeDay(
    @SerialName("day") val day: String,
    @SerialName("anime") val anime: List<AnimeItem> = emptyList()
)

@Serializable
data class AnimeItem(
    @SerialName("title") val title: String,
    @SerialName("time") val time: String
)

/**
 * APK 更新检查（GET /api/apk/check）。
 */
@Serializable
data class ApkUpdateDto(
    @SerialName("versionCode") val versionCode: Int,
    @SerialName("versionName") val versionName: String,
    @SerialName("downloadUrl") val downloadUrl: String,
    @SerialName("updateMessage") val updateMessage: String
)

/**
 * 公告（GET /api/announcement）。
 */
@Serializable
data class AnnouncementDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("content") val content: String,
    @SerialName("date") val date: String
)
