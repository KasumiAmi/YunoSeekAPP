// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt
package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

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
    @SerialName("chatQuota") val chatQuota: ChatQuotaDto? = null,
    @SerialName("chatRoute") val chatRoute: JsonElement? = null,
    @SerialName("models") val models: List<ModelHealthItem> = emptyList()
)

@Serializable
data class ChatQuotaDto(
    @SerialName("totalTokens") val totalTokens: Long? = null,
    @SerialName("updatedAt") val updatedAt: Long? = null
)

@Serializable
data class ModelHealthItem(
    @SerialName("key") val key: String,
    @SerialName("status") val status: String
)

/**
 * 聊天请求（POST /api/chat）。
 */
@Serializable
data class ChatRequestDto(
    @SerialName("model") val model: String = "",
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("stream") val stream: Boolean = true,
    @SerialName("temperature") val temperature: Double? = null,
    @SerialName("reasoning") val reasoning: Boolean? = null,
    @SerialName("reasoningEffort") val reasoningEffort: String? = null,
    @SerialName("webSearch") val webSearch: Boolean? = null,
    @SerialName("vision") val vision: Boolean = false,
    @SerialName("profileKey") val profileKey: String? = null,
    @SerialName("profileName") val profileName: String? = null,
    @SerialName("locale") val locale: String? = null
)

@Serializable
data class ChatMessageDto(
    @SerialName("role") val role: String,
    @SerialName("content") val content: JsonElement,
    @SerialName("reasoning_content") val reasoningContent: String? = null,
    @SerialName("profileKey") val profileKey: String? = null,
    @SerialName("profileName") val profileName: String? = null
) {
    constructor(
        role: String,
        content: String,
        reasoningContent: String? = null,
        profileKey: String? = null,
        profileName: String? = null
    ) : this(
        role = role,
        content = JsonPrimitive(content),
        reasoningContent = reasoningContent,
        profileKey = profileKey,
        profileName = profileName
    )
}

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
    /**
     * 保留旧客户端可选的模型字段；正式标题模型由服务端配置决定。
     */
    @SerialName("model") val model: String? = null,
    @SerialName("locale") val locale: String? = null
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
 *
 * 与 main 分支 lib/api.ts 的 animeSchedule() 返回结构对齐：
 * - title / originalTitle：节目中文/原始标题
 * - premiereDate / premiereEpisodeCount：首播日期与连播话数，用于倒计时推算
 * - episodes：剧集列表
 * - sourceUrls：官方来源链接
 */
@Serializable
data class AnimeScheduleDto(
    @SerialName("title") val title: String? = null,
    @SerialName("originalTitle") val originalTitle: String? = null,
    @SerialName("premiereDate") val premiereDate: String? = null,
    @SerialName("premiereEpisodeCount") val premiereEpisodeCount: Int? = null,
    @SerialName("episodes") val episodes: List<Episode> = emptyList(),
    @SerialName("sourceUrls") val sourceUrls: List<String> = emptyList()
)

/**
 * 单集信息。staff 服务端可能返回 string 或 object，用 JsonElement 兼容。
 */
@Serializable
data class Episode(
    @SerialName("number") val number: Int,
    @SerialName("titleZh") val titleZh: String? = null,
    @SerialName("titleJa") val titleJa: String? = null,
    @SerialName("airDate") val airDate: String? = null,
    @SerialName("status") val status: String? = null,
    @SerialName("staff") val staff: JsonElement? = null,
    @SerialName("synopsisZh") val synopsisZh: String? = null,
    @SerialName("synopsisJa") val synopsisJa: String? = null,
    @SerialName("imageUrls") val imageUrls: List<String> = emptyList()
)

/**
 * APK 更新检查（GET /api/apk/version?current=&abi=）。
 * 对齐 main 分支 lib/update-check.ts 的服务端响应。
 */
@Serializable
data class ApkUpdateDto(
    @SerialName("latestVersion") val latestVersion: String? = null,
    @SerialName("latestVersionCode") val latestVersionCode: Int? = null,
    @SerialName("changelog") val changelog: String? = null,
    @SerialName("forceUpdate") val forceUpdate: Boolean = false,
    @SerialName("githubReleaseUrl") val githubReleaseUrl: String? = null
)

/**
 * 公告（GET /api/announcement）。
 */
@Serializable
data class AnnouncementDto(
    @SerialName("id") val id: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("content") val content: String = "",
    @SerialName("date") val date: String = "",
    @SerialName("level") val level: String? = null,
    @SerialName("updatedAt") val updatedAt: Long? = null,
    @SerialName("announcements") val announcements: List<AnnouncementDto> = emptyList()
)
