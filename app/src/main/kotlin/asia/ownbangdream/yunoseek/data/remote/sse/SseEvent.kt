// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseEvent.kt
package asia.ownbangdream.yunoseek.data.remote.sse

/**
 * SSE 解析后的事件类型（spec 6.2）。
 */
sealed class SseEvent {

    /**
     * 正式回复增量。
     */
    data class Delta(val content: String) : SseEvent()

    /**
     * 推理增量（`<think>` 内容）。
     */
    data class ReasoningDelta(val content: String) : SseEvent()

    /**
     * Provider usage for the completed request.
     */
    data class Usage(val totalTokens: Long) : SseEvent()

    /**
     * yuno-search 事件。
     */
    data class SearchResults(val results: String) : SseEvent()

    /**
     * 解析错误。
     */
    data class Error(val message: String) : SseEvent()

    /**
     * `[DONE]` 终止。
     */
    object Done : SseEvent()
}
