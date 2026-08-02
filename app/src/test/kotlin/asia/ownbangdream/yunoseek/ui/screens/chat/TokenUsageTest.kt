package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TokenUsageTest {

    @Test
    fun `formatTokenUsage uses a dash when server has no quota`() {
        assertThat(formatTokenUsage(null)).isEqualTo("—")
    }

    @Test
    fun `formatTokenUsage keeps small counts exact`() {
        assertThat(formatTokenUsage(999)).isEqualTo("999")
    }

    @Test
    fun `formatTokenUsage uses compact suffixes at boundaries`() {
        assertThat(formatTokenUsage(1_000)).isEqualTo("1.0k")
        assertThat(formatTokenUsage(1_000_000)).isEqualTo("1.0M")
    }
}
