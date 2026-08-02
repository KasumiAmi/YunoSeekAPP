package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TokenUsageSemanticsTest {

    @Test
    fun `known quota uses compact token text`() {
        assertThat(tokenUsageDisplayText(12_300L, hasError = false)).isEqualTo("12.3k")
    }

    @Test
    fun `missing quota does not pretend the server used zero tokens`() {
        assertThat(tokenUsageDisplayText(null, hasError = false)).isEqualTo("—")
    }

    @Test
    fun `quota error keeps the unavailable display`() {
        assertThat(tokenUsageDisplayText(null, hasError = true)).isEqualTo("—")
    }
}
