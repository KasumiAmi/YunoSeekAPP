package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MessageActionSemanticsTest {

    @Test
    fun `assistant exposes version counter and only enables arrows at valid edges`() {
        val state = messageActionState(
            message(
                role = MessageRole.ASSISTANT,
                currentVersion = 1,
                versionCount = 3
            )
        )

        assertThat(state.showAssistantActions).isTrue()
        assertThat(state.versionLabel).isEqualTo("2/3")
        assertThat(state.canGoPrevious).isTrue()
        assertThat(state.canGoNext).isTrue()

        val first = messageActionState(
            message(role = MessageRole.ASSISTANT, currentVersion = 0, versionCount = 3)
        )
        val last = messageActionState(
            message(role = MessageRole.ASSISTANT, currentVersion = 2, versionCount = 3)
        )
        assertThat(first.canGoPrevious).isFalse()
        assertThat(last.canGoNext).isFalse()
    }

    @Test
    fun `streaming messages expose no message actions`() {
        val state = messageActionState(
            message(role = MessageRole.ASSISTANT, isStreaming = true, content = "partial")
        )

        assertThat(state.showAssistantActions).isFalse()
        assertThat(state.showUserActions).isFalse()
    }

    @Test
    fun `user messages expose copy and edit actions when complete`() {
        val state = messageActionState(message(role = MessageRole.USER))

        assertThat(state.showUserActions).isTrue()
        assertThat(state.showAssistantActions).isFalse()
    }

    private fun message(
        role: MessageRole,
        content: String = "answer",
        isStreaming: Boolean = false,
        currentVersion: Int = 0,
        versionCount: Int = 1
    ) = MessageEntity(
        id = "message",
        conversationId = "conversation",
        role = role,
        content = content,
        reasoning = null,
        createdAt = Instant.EPOCH,
        isStreaming = isStreaming,
        searchResults = null,
        currentVersion = currentVersion,
        versionCount = versionCount
    )
}
