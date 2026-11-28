// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseEvent.kt
package asia.ownbangdream.yunoseek.data.remote.sse

import asia.ownbangdream.yunoseek.data.remote.dto.TurnUsageBreakdownDto

sealed class SseEvent {

    data class Delta(val content: String) : SseEvent()

    data class ReasoningDelta(val content: String) : SseEvent()

    data class Usage(val totalTokens: Long) : SseEvent()

    data class TurnUsage(
        val rawJson: String,
        val breakdown: TurnUsageBreakdownDto
    ) : SseEvent()

    data class SearchResults(val results: String) : SseEvent()

    data class Error(val message: String) : SseEvent()

    object Done : SseEvent()
}
