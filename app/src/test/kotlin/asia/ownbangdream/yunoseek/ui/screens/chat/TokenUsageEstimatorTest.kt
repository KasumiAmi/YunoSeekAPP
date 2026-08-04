package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TokenUsageEstimatorTest {

    @Test
    fun nonEmptyRequestAndResponseProducePositiveEstimate() {
        val request = ChatRequestDto(
            messages = listOf(ChatMessageDto(role = "user", content = "hello"))
        )

        val result = TokenUsageEstimator.estimate(
            request = request,
            assistant = "a useful answer",
            reasoning = "short reasoning"
        )

        assertThat(result).isGreaterThan(0)
    }

    @Test
    fun emptyRequestAndResponseDoNotInventUsage() {
        val result = TokenUsageEstimator.estimate(
            request = ChatRequestDto(messages = emptyList()),
            assistant = "",
            reasoning = ""
        )

        assertThat(result).isEqualTo(0)
    }
}
