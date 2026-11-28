package asia.ownbangdream.yunoseek.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.remote.dto.BillingWindowDto
import asia.ownbangdream.yunoseek.data.repository.ModelUsageState
import asia.ownbangdream.yunoseek.data.repository.ServiceRoute
import asia.ownbangdream.yunoseek.data.usage.QuotaFormatting
import asia.ownbangdream.yunoseek.data.usage.QuotaLevel
import asia.ownbangdream.yunoseek.i18n.Locale as AppLocale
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
    modifier: Modifier = Modifier,
    locale: AppLocale = AppLocale.ZH_CN,
    onMeasureLatency: () -> Unit = {}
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
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = QuotaFormatting.formatTokenUsage(state.totalTokens),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                state.totalCostCny?.let { cost ->
                    Text(
                        text = t(
                            "equivalentCost",
                            mapOf("amount" to QuotaFormatting.formatCnyAmount(cost, compact = true))
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            if (state.totalTokens != null) {
                Text(
                    text = "${formatLargeTokenCount(state.totalTokens)} tokens",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val fiveHour = state.windows?.fiveHour
            val weekly = state.windows?.weekly
            if (fiveHour != null || weekly != null) {
                Spacer(Modifier.height(2.dp))
                fiveHour?.let { window ->
                    QuotaWindowBar(
                        label = t("sharedQuota5h"),
                        window = window,
                        locale = locale
                    )
                }
                weekly?.let { window ->
                    QuotaWindowBar(
                        label = t("sharedQuotaWeekly"),
                        window = window,
                        locale = locale
                    )
                }
            }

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

            HorizontalDivider(modifier = Modifier.padding(top = 4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val rttLabel = when {
                    state.measuringRtt -> t("measuringLatency")
                    state.rttError -> t("latencyFailed")
                    state.rttMs != null -> t("latencyResult", mapOf("ms" to state.rttMs.toString()))
                    else -> t("measureLatency")
                }
                val rttColor = when {
                    state.rttError -> MaterialTheme.colorScheme.error
                    state.rttMs != null && state.rttMs <= 250L -> Color(0xFF2E7D32)
                    state.rttMs != null && state.rttMs <= 800L -> Color(0xFFF59E0B)
                    state.rttMs != null -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = rttLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = if (state.rttMs != null) FontFamily.Monospace else FontFamily.Default,
                    color = rttColor,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = onMeasureLatency,
                    enabled = !state.measuringRtt
                ) {
                    if (state.measuringRtt) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.NetworkPing,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(t("measureLatency"), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun QuotaWindowBar(
    label: String,
    window: BillingWindowDto,
    locale: AppLocale
) {
    val percent = window.remainingPercent
    val fraction = ((percent ?: 0.0).coerceIn(0.0, 100.0) / 100.0).toFloat()
    val level = if (window.exceeded) QuotaLevel.LOW else QuotaFormatting.quotaLevel(percent)
    val barColor = when (level) {
        QuotaLevel.HEALTHY -> Color(0xFF2E7D32)
        QuotaLevel.WARNING -> Color(0xFFF59E0B)
        QuotaLevel.LOW -> Color(0xFFDC2626)
        QuotaLevel.UNKNOWN -> MaterialTheme.colorScheme.primary
    }
    val nowMs = System.currentTimeMillis()
    val resetNote = when {
        window.exceeded -> t("quotaExceeded")
        window.resetAt != null && window.resetAt > nowMs -> t(
            "quotaResetIn",
            mapOf("time" to QuotaFormatting.formatQuotaDuration(window.resetAt - nowMs, locale))
        )
        else -> null
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                resetNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (window.exceeded) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${QuotaFormatting.formatQuotaPercent(percent)}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = barColor
                )
            }
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}
