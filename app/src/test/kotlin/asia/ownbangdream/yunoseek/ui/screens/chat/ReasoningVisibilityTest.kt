package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReasoningVisibilityTest {

    @Test
    fun `hidden reasoning is not exposed to the message renderer`() {
        assertThat(visibleReasoning(false, "private chain")).isNull()
    }

    @Test
    fun `enabled reasoning is exposed when it has content`() {
        assertThat(visibleReasoning(true, "visible chain")).isEqualTo("visible chain")
        assertThat(visibleReasoning(true, "  ")).isNull()
    }
}
