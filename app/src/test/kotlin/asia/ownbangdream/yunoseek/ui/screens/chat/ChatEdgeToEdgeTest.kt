package asia.ownbangdream.yunoseek.ui.screens.chat

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChatEdgeToEdgeTest {

    @Test
    fun `chat content does not let Scaffold consume system bars`() {
        assertThat(chatEdgeToEdgeConfig.scaffoldConsumesSystemBars).isFalse()
    }

    @Test
    fun `chat interactive bottom content protects tappable element`() {
        assertThat(chatEdgeToEdgeConfig.bottomProtectionUsesTappableElement).isTrue()
    }
}
