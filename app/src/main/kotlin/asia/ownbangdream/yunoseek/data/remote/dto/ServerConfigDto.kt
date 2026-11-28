// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt
package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * 服务器配置（GET /api/config），对齐 server.js (2026-11-27)。
 * 保留可选旧字段兼容历史测试。
 */
@Serializable
data class ServerConfigDto(
    @SerialName("model") val model: String = "",
    @SerialName("apiProtocol") val apiProtocol: String = "",
    @SerialName("providerName") val providerName: String = "",
    @SerialName("reasoningEffort") val reasoningEffort: String = "medium",
    @SerialName("temperature") val temperature: Double? = null,
    @SerialName("maxTokens") val maxTokens: Int? = null,
    @SerialName("hasChatConfig") val hasChatConfig: Boolean = false,
    @SerialName("hasSystemPrompt") val hasSystemPrompt: Boolean = false,
    @SerialName("hasAnySearchApiKey") val hasAnySearchApiKey: Boolean = false,
    @SerialName("hasVisionConfig") val hasVisionConfig: Boolean = false,
    @SerialName("turnstileEnabled") val turnstileEnabled: Boolean = false,
    @SerialName("handoffEnabled") val handoffEnabled: Boolean = true,
    @SerialName("animeScheduleEnabled") val animeScheduleEnabled: Boolean = true,
    @SerialName("worldArchiveEnabled") val worldArchiveEnabled: Boolean = false,
    @SerialName("assetBaseUrl") val assetBaseUrl: String? = null,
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
 * 模型健康与全站共享额度（GET /api/model-health）。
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
    @SerialName("totalCostCny") val totalCostCny: Double? = null,
    @SerialName("hasLegacyEstimate") val hasLegacyEstimate: Boolean = false,
    @SerialName("updatedAt") val updatedAt: Long? = null,
    @SerialName("windows") val windows: BillingCreditsWindowsDto? = null
)

@Serializable
data class BillingCreditsWindowsDto(
    @SerialName("remainingPercent") val remainingPercent: Double? = null,
    @SerialName("fiveHour") val fiveHour: BillingWindowDto? = null,
    @SerialName("weekly") val weekly: BillingWindowDto? = null,
    @SerialName("belowThreshold") val belowThreshold: Boolean = false,
    @SerialName("fetchedAt") val fetchedAt: Long? = null
)

@Serializable
data class BillingWindowDto(
    @SerialName("remainingPercent") val remainingPercent: Double? = null,
    @SerialName("exceeded") val exceeded: Boolean = false,
    @SerialName("resetAt") val resetAt: Long? = null
)

@Serializable
data class ModelHealthItem(
    @SerialName("key") val key: String,
    @SerialName("status") val status: String
)

/**
 * 单轮消耗明细（event: yuno-usage）。
 */
@Serializable
data class TurnUsageRatesDto(
    @SerialName("cachedInput") val cachedInput: Double = 0.0,
    @SerialName("uncachedInput") val uncachedInput: Double = 0.0,
    @SerialName("output") val output: Double = 0.0
)

@Serializable
data class TurnUsageBreakdownDto(
    @SerialName("period") val period: String = "offpeak",
    @SerialName("timestampMs") val timestampMs: Long = 0L,
    @SerialName("contextWindow") val contextWindow: Long = 1_000_000L,
    @SerialName("contextPercent") val contextPercent: Int = 0,
    @SerialName("ratesCnyPerMillion") val ratesCnyPerMillion: TurnUsageRatesDto = TurnUsageRatesDto(),
    @SerialName("cachedInputTokens") val cachedInputTokens: Long = 0L,
    @SerialName("uncachedInputTokens") val uncachedInputTokens: Long = 0L,
    @SerialName("outputTokens") val outputTokens: Long = 0L,
    @SerialName("totalTokens") val totalTokens: Long = 0L,
    @SerialName("cachedInputCostCny") val cachedInputCostCny: Double = 0.0,
    @SerialName("uncachedInputCostCny") val uncachedInputCostCny: Double = 0.0,
    @SerialName("outputCostCny") val outputCostCny: Double = 0.0,
    @SerialName("totalCostCny") val totalCostCny: Double = 0.0
)

/**
 * 聊天请求（POST /api/chat）。
 */
@Serializable
data class ChatRequestDto(
    @SerialName("model") val model: String = "",
    @SerialName("conversationId") val conversationId: String? = null,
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

@Serializable
data class SummarizeRequestDto(
    @SerialName("messages") val messages: List<ChatMessageDto>,
    @SerialName("model") val model: String? = null,
    @SerialName("locale") val locale: String? = null
)

@Serializable
data class SummarizeResponseDto(
    @SerialName("title") val title: String
)

@Serializable
data class AnimeScheduleDto(
    @SerialName("title") val title: String? = null,
    @SerialName("originalTitle") val originalTitle: String? = null,
    @SerialName("seriesStatus") val seriesStatus: String? = null,
    @SerialName("premiereDate") val premiereDate: String? = null,
    @SerialName("premiereEpisodeCount") val premiereEpisodeCount: Int? = null,
    @SerialName("episodes") val episodes: List<Episode> = emptyList(),
    @SerialName("sourceUrls") val sourceUrls: List<String> = emptyList()
) {
    fun isFinished(): Boolean =
        seriesStatus?.trim()?.equals("finished", ignoreCase = true) == true
}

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

@Serializable
data class ApkUpdateDto(
    @SerialName("latestVersion") val latestVersion: String? = null,
    @SerialName("latestVersionCode") val latestVersionCode: Int? = null,
    @SerialName("changelog") val changelog: String? = null,
    @SerialName("forceUpdate") val forceUpdate: Boolean = false,
    @SerialName("githubReleaseUrl") val githubReleaseUrl: String? = null
)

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
