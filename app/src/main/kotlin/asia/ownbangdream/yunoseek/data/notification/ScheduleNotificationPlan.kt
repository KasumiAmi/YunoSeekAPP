package asia.ownbangdream.yunoseek.data.notification

import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.screens.chat.broadcastStateAt
import asia.ownbangdream.yunoseek.ui.screens.schedule.ScheduleCountdownPhase
import asia.ownbangdream.yunoseek.ui.screens.schedule.scheduleCountdownStateAt

private const val broadcastDurationMs = 24 * 60 * 1000L
private const val weekMs = 7 * 24 * 60 * 60 * 1000L

data class ScheduleNotificationPlan(
    val targetAtMs: Long,
    val episodeNumber: Int,
    val episodeTitleZh: String?,
    val episodeTitleJa: String?,
    val profileKey: String,
    val locale: Locale
)

fun nextScheduleNotificationPlan(
    nowMs: Long,
    schedule: AnimeScheduleDto,
    profileKey: String,
    locale: Locale
): ScheduleNotificationPlan? {
    if (schedule.isFinished()) return null
    val current = scheduleCountdownStateAt(nowMs, schedule)
    if (current.phase == ScheduleCountdownPhase.FINISHED) return null
    val sampleAt = if (current.phase == ScheduleCountdownPhase.LIVE) {
        nowMs + broadcastDurationMs + 1L
    } else {
        nowMs
    }
    val state = scheduleCountdownStateAt(sampleAt, schedule)
    val episodeNumber = state.episodeNumber ?: return null
    val targetAtMs = broadcastStateAt(sampleAt).targetAtMs
    if (targetAtMs <= nowMs) return null

    val episode = schedule.episodes.firstOrNull { it.number == episodeNumber }
    return ScheduleNotificationPlan(
        targetAtMs = targetAtMs,
        episodeNumber = episodeNumber,
        episodeTitleZh = episode?.titleZh,
        episodeTitleJa = episode?.titleJa,
        profileKey = profileKey,
        locale = locale
    )
}

fun nextWeeklyPlan(plan: ScheduleNotificationPlan): ScheduleNotificationPlan =
    plan.copy(
        targetAtMs = plan.targetAtMs + weekMs,
        episodeNumber = plan.episodeNumber + 1,
        episodeTitleZh = null,
        episodeTitleJa = null
    )
