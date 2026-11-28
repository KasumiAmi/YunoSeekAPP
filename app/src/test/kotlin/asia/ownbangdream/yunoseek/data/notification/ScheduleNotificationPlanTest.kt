package asia.ownbangdream.yunoseek.data.notification

import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.data.remote.dto.Episode
import asia.ownbangdream.yunoseek.i18n.Locale
import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ScheduleNotificationPlanTest {

    private val schedule = AnimeScheduleDto(
        premiereDate = "2026-07-02",
        premiereEpisodeCount = 3,
        episodes = listOf(
            Episode(number = 8, titleZh = "满分表现"),
            Episode(number = 9, titleZh = "标题待公布")
        )
    )

    @Test
    fun `plan targets the next broadcast episode`() {
        val plan = nextScheduleNotificationPlan(
            nowMs = Instant.parse("2026-08-06T13:30:00Z").toEpochMilli(),
            schedule = schedule,
            profileKey = "yuno",
            locale = Locale.ZH_CN
        )

        assertThat(plan).isNotNull
        assertThat(plan!!.targetAtMs)
            .isEqualTo(Instant.parse("2026-08-06T14:00:00Z").toEpochMilli())
        assertThat(plan.episodeNumber).isEqualTo(8)
        assertThat(plan.episodeTitleZh).isEqualTo("满分表现")
    }

    @Test
    fun `next weekly plan advances target and episode`() {
        val plan = nextScheduleNotificationPlan(
            nowMs = Instant.parse("2026-08-06T13:30:00Z").toEpochMilli(),
            schedule = schedule,
            profileKey = "yuno",
            locale = Locale.ZH_CN
        )!!

        val next = nextWeeklyPlan(plan)

        assertThat(next.targetAtMs - plan.targetAtMs).isEqualTo(7 * 24 * 60 * 60 * 1000L)
        assertThat(next.episodeNumber).isEqualTo(9)
    }

    @Test
    fun `finished schedule does not schedule notifications`() {
        val plan = nextScheduleNotificationPlan(
            nowMs = Instant.parse("2026-08-06T13:30:00Z").toEpochMilli(),
            schedule = schedule.copy(seriesStatus = "finished"),
            profileKey = "yuno",
            locale = Locale.ZH_CN
        )

        assertThat(plan).isNull()
    }
}
