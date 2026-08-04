package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChatTopBarLayoutTest {

    @Test
    fun `compact phone keeps the title capsule wider than schedule`() {
        val slots = chatTopBarSlotWidths(screenWidthDp = 360)

        assertThat(slots.schedule).isEqualTo(46)
        assertThat(slots.title).isGreaterThan(slots.schedule)
    }

    @Test
    fun `schedule capsule has no visible text label`() {
        assertThat(CHAT_TOP_BAR_SCHEDULE_LABEL).isEmpty()
    }
}
