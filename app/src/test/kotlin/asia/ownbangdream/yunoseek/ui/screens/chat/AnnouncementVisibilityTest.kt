package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AnnouncementVisibilityTest {

    @Test
    fun `new conversation shows current announcement`() {
        assertThat(
            AnnouncementVisibility.shouldShow(
                isNewConversation = true,
                hasNewArrival = false,
                dismissed = false
            )
        ).isTrue()
    }

    @Test
    fun `started conversation hides unchanged announcement`() {
        assertThat(
            AnnouncementVisibility.shouldShow(
                isNewConversation = false,
                hasNewArrival = false,
                dismissed = false
            )
        ).isFalse()
    }

    @Test
    fun `new arrival shows over an active conversation`() {
        assertThat(
            AnnouncementVisibility.shouldShow(
                isNewConversation = false,
                hasNewArrival = true,
                dismissed = false
            )
        ).isTrue()
    }

    @Test
    fun `dismissal wins until a different announcement arrives`() {
        assertThat(
            AnnouncementVisibility.shouldShow(
                isNewConversation = true,
                hasNewArrival = false,
                dismissed = true
            )
        ).isFalse()
        assertThat(
            AnnouncementVisibility.shouldShow(
                isNewConversation = false,
                hasNewArrival = true,
                dismissed = false
            )
        ).isTrue()
    }
}
