package asia.ownbangdream.yunoseek.ui.screens.chat

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

private val broadcastZone = ZoneId.of("Asia/Shanghai")
private val broadcastTime = LocalTime.of(22, 0)
private const val broadcastDurationMs = 24 * 60 * 60 * 1000L / 60
private const val weekMs = 7 * 24 * 60 * 60 * 1000L

data class BroadcastState(
    val live: Boolean,
    val remainingMs: Long,
    val targetAtMs: Long = 0L
)

/**
 * Calculates the weekly broadcast state at an explicit UTC epoch time.
 * The schedule is Thursday 22:00 Beijing time with a 24-minute live window.
 */
fun broadcastStateAt(epochMs: Long): BroadcastState {
    val now = Instant.ofEpochMilli(epochMs)
    val localDate = now.atZone(broadcastZone).toLocalDate()
    val thursday = localDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.THURSDAY))
    val currentTarget = thursday.atTime(broadcastTime).atZone(broadcastZone).toInstant().toEpochMilli()
    val currentEnd = currentTarget + broadcastDurationMs

    if (epochMs >= currentTarget && epochMs < currentEnd) {
        return BroadcastState(live = true, remainingMs = 0L, targetAtMs = currentTarget)
    }

    val target = if (epochMs < currentTarget) currentTarget else currentTarget + weekMs
    return BroadcastState(
        live = false,
        remainingMs = (target - epochMs).coerceAtLeast(0L),
        targetAtMs = target
    )
}

fun formatBroadcastCountdown(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    val time = "%02d:%02d:%02d".format(hours, minutes, seconds)
    return if (days > 0) "${days}d $time" else time
}
