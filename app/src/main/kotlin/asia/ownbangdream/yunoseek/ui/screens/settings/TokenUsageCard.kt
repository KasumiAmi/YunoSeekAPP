package asia.ownbangdream.yunoseek.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.repository.ModelUsageState
import asia.ownbangdream.yunoseek.data.repository.ServiceRoute
import asia.ownbangdream.yunoseek.i18n.t
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun formatLargeTokenCount(value: Long?): String =
    value?.let { NumberFormat.getIntegerInstance(Locale.US).format(it) } ?: "—"

@Composable
fun TokenUsageCard(
    state: ModelUsageState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usageDescription = t("globalTokenUsage")
    val updateText = state.updatedAt?.let {
        val date = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.of("Asia/Shanghai"))
            .format(Instant.ofEpochMilli(it))
        t("globalTokenUsageUpdated", mapOf("time" to date))
    } ?: t("globalTokenUsageUnavailable")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .semantics { contentDescription = usageDescription },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("globalTokenUsage"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.loading
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = t("refresh")
                    )
                }
            }
            Text(
                text = formatLargeTokenCount(state.totalTokens),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (state.error) t("globalTokenUsageUnavailable") else updateText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1f)
                )
                if (!state.error) {
                    val routeLabel = when (state.route) {
                        ServiceRoute.PRIMARY -> t("routePrimary")
                        ServiceRoute.FALLBACK -> t("routeFallback")
                        ServiceRoute.UNKNOWN -> null
                    }
                    val routeColor = when (state.route) {
                        ServiceRoute.PRIMARY -> Color(0xFF2E7D32)
                        ServiceRoute.FALLBACK -> Color(0xFFF9A825)
                        ServiceRoute.UNKNOWN -> Color.Transparent
                    }
                    if (routeLabel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(routeColor, CircleShape)
                            )
                            Text(
                                text = routeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = routeColor
                            )
                        }
                    }
                }
            }
        }
    }
}
