package asia.ownbangdream.yunoseek.ui.components

import asia.ownbangdream.yunoseek.ui.screens.chat.BroadcastState
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class StreamBubbleTest {

    @Test
    fun `bubble is visible while live or within one hour`() {
        assertThat(shouldShowStreamBubble(BroadcastState(live = true, remainingMs = 0L))).isTrue()
        assertThat(shouldShowStreamBubble(BroadcastState(live = false, remainingMs = 3_600_000L))).isTrue()
    }

    @Test
    fun `bubble is hidden outside the display window`() {
        assertThat(shouldShowStreamBubble(BroadcastState(live = false, remainingMs = 3_600_001L))).isFalse()
        assertThat(shouldShowStreamBubble(BroadcastState(live = false, remainingMs = 0L))).isFalse()
    }
}
