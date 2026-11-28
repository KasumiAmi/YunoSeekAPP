package asia.ownbangdream.yunoseek.ui.screens.schedule

import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.data.remote.dto.Episode
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScheduleCountdownStateTest {

    private val schedule = AnimeScheduleDto(
        premiereDate = "2026-07-02",
        premiereEpisodeCount = 3,
        episodes = listOf(
            Episode(number = 8, titleZh = "第八话"),
            Episode(number = 9, titleZh = "第九话")
        )
    )

    @Test
    fun `before broadcast exposes the next episode and remaining time`() {
        val state = scheduleCountdownStateAt(
            Instant.parse("2026-08-06T13:30:00Z").toEpochMilli(),
            schedule
        )

        assertThat(state.phase).isEqualTo(ScheduleCountdownPhase.COUNTDOWN)
        assertThat(state.remainingMs).isEqualTo(30 * 60 * 1000L)
        assertThat(state.episodeNumber).isEqualTo(8)
    }

    @Test
    fun `during broadcast exposes live state for the current episode`() {
        val state = scheduleCountdownStateAt(
            Instant.parse("2026-08-06T14:10:00Z").toEpochMilli(),
            schedule
        )

        assertThat(state.phase).isEqualTo(ScheduleCountdownPhase.LIVE)
        assertThat(state.remainingMs).isZero()
        assertThat(state.episodeNumber).isEqualTo(8)
    }

    @Test
    fun `after broadcast advances to the next weekly episode`() {
        val state = scheduleCountdownStateAt(
            Instant.parse("2026-08-06T14:25:00Z").toEpochMilli(),
            schedule
        )

        assertThat(state.phase).isEqualTo(ScheduleCountdownPhase.COUNTDOWN)
        assertThat(state.remainingMs).isEqualTo(6 * 24 * 60 * 60 * 1000L + 23 * 60 * 60 * 1000L + 35 * 60 * 1000L)
        assertThat(state.episodeNumber).isEqualTo(9)
    }

    @Test
    fun `finished seriesStatus returns FINISHED phase`() {
        val finishedSchedule = schedule.copy(seriesStatus = "finished")
        val state = scheduleCountdownStateAt(
            Instant.parse("2026-08-06T13:30:00Z").toEpochMilli(),
            finishedSchedule
        )

        assertThat(state.phase).isEqualTo(ScheduleCountdownPhase.FINISHED)
        assertThat(state.remainingMs).isZero()
        assertThat(state.episodeNumber).isEqualTo(9)
    }
}
