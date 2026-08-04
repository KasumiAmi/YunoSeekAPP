package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto

object TokenUsageEstimator {

    fun estimate(
        request: ChatRequestDto,
        assistant: String,
        reasoning: String
    ): Long {
        val inputLength = request.messages.sumOf { message ->
            message.content.toString().length + (message.reasoningContent?.length ?: 0)
        }
        val totalLength = inputLength + assistant.length + reasoning.length
        return (totalLength + 1L) / 2L
    }
}
