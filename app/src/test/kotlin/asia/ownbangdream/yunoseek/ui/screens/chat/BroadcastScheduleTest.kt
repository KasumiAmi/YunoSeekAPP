package asia.ownbangdream.yunoseek.ui.screens.chat

import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class BroadcastScheduleTest {

    @Test
    fun `thursday before broadcast returns countdown state`() {
        val state = broadcastStateAt(Instant.parse("2026-08-06T13:30:00Z").toEpochMilli())

        assertThat(state.live).isFalse()
        assertThat(state.remainingMs).isEqualTo(30 * 60 * 1000L)
    }

    @Test
    fun `broadcast window is live`() {
        val state = broadcastStateAt(Instant.parse("2026-08-06T14:10:00Z").toEpochMilli())

        assertThat(state.live).isTrue()
        assertThat(state.remainingMs).isZero()
    }

    @Test
    fun `after broadcast window returns next target`() {
        val state = broadcastStateAt(Instant.parse("2026-08-06T14:25:00Z").toEpochMilli())

        assertThat(state.live).isFalse()
        assertThat(state.remainingMs).isGreaterThan(6 * 24 * 60 * 60 * 1000L)
    }

    @Test
    fun `friday midday is outside one hour display window`() {
        val state = broadcastStateAt(Instant.parse("2026-08-07T04:00:00Z").toEpochMilli())

        assertThat(state.live).isFalse()
        assertThat(state.remainingMs).isGreaterThan(3_600_000L)
    }

    @Test
    fun `countdown formats hours minutes and seconds`() {
        assertThat(formatBroadcastCountdown(3_661_000L)).isEqualTo("01:01:01")
    }

    @Test
    fun `countdown formats days`() {
        assertThat(formatBroadcastCountdown(90_061_000L)).isEqualTo("1d 01:01:01")
    }
}
