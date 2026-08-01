package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.screens.chat.BroadcastState
import asia.ownbangdream.yunoseek.ui.screens.chat.broadcastStateAt
import asia.ownbangdream.yunoseek.ui.screens.chat.formatBroadcastCountdown

private const val bubbleWindowMs = 60 * 60 * 1000L

internal fun shouldShowStreamBubble(state: BroadcastState): Boolean =
    state.live || state.remainingMs in 1..bubbleWindowMs

@Composable
fun StreamBubble(
    nowMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = remember(nowMs) { broadcastStateAt(nowMs) }
    if (!shouldShowStreamBubble(state)) return

    val label = if (state.live) {
        t("streamBubbleAiring")
    } else {
        t(
            "streamBubbleCountdown",
            mapOf("t" to formatBroadcastCountdown(state.remainingMs))
        )
    }

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        tonalElevation = 3.dp
    ) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(2.dp))
        }
    }
}
