package asia.ownbangdream.yunoseek.data.usage

import kotlinx.serialization.Serializable

@Serializable
data class TokenUsageSnapshot(
    val totalTokens: Long = 0,
    val updatedAt: Long? = null
)
