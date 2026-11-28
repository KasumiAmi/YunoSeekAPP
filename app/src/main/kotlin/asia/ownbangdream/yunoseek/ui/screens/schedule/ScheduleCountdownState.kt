package asia.ownbangdream.yunoseek.ui.screens.schedule

import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.ui.screens.chat.broadcastStateAt
import java.time.LocalDate
import java.time.ZoneId

enum class ScheduleCountdownPhase {
    COUNTDOWN,
    LIVE,
    FINISHED
}

data class ScheduleCountdownState(
    val phase: ScheduleCountdownPhase,
    val remainingMs: Long,
    val episodeNumber: Int?
)

private val broadcastZone = ZoneId.of("Asia/Shanghai")
private const val broadcastHour = 22
private const val weekMs = 7 * 24 * 60 * 60 * 1000L

fun scheduleCountdownStateAt(
    epochMs: Long,
    schedule: AnimeScheduleDto
): ScheduleCountdownState {
    if (schedule.isFinished()) {
        return ScheduleCountdownState(
            phase = ScheduleCountdownPhase.FINISHED,
            remainingMs = 0L,
            episodeNumber = schedule.episodes.maxOfOrNull { it.number }
        )
    }

    val broadcast = broadcastStateAt(epochMs)
    val premiereAt = schedule.premiereDate
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?.atTime(broadcastHour, 0)
        ?.atZone(broadcastZone)
        ?.toInstant()
        ?.toEpochMilli()
    val episodeNumber = premiereAt
        ?.takeIf { broadcast.targetAtMs >= it }
        ?.let {
            val weeksSincePremiere = Math.round(
                (broadcast.targetAtMs - it).toDouble() / weekMs.toDouble()
            )
            val premiereEpisodeCount = (schedule.premiereEpisodeCount ?: 3).coerceAtLeast(1)
            if (weeksSincePremiere <= 0) 1 else premiereEpisodeCount + weeksSincePremiere.toInt()
        }

    return ScheduleCountdownState(
        phase = if (broadcast.live) ScheduleCountdownPhase.LIVE else ScheduleCountdownPhase.COUNTDOWN,
        remainingMs = broadcast.remainingMs,
        episodeNumber = episodeNumber
    )
}
