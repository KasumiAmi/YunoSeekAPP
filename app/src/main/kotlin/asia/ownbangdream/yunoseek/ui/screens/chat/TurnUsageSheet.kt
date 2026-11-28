package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.remote.dto.TurnUsageBreakdownDto
import asia.ownbangdream.yunoseek.data.usage.QuotaFormatting
import asia.ownbangdream.yunoseek.i18n.t
import kotlinx.serialization.json.Json

private val turnUsageJson = Json { ignoreUnknownKeys = true }

internal fun parseTurnUsageBreakdown(rawJson: String?): TurnUsageBreakdownDto? {
    val trimmed = rawJson?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    return runCatching { turnUsageJson.decodeFromString<TurnUsageBreakdownDto>(trimmed) }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnUsageSheet(
    breakdown: TurnUsageBreakdownDto,
    onDismiss: () -> Unit
) {
    val isPeak = breakdown.period.equals("peak", ignoreCase = true)
    val contextFraction = (breakdown.contextPercent.coerceIn(0, 100) / 100f)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("turnUsageTitle"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isPeak) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Text(
                        text = t(if (isPeak) "turnUsagePeak" else "turnUsageOffpeak"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isPeak) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = t("turnUsageContext"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${breakdown.contextPercent}% · ${QuotaFormatting.formatTokenUsage(breakdown.totalTokens)} / ${QuotaFormatting.formatTokenUsage(breakdown.contextWindow)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
                LinearProgressIndicator(
                    progress = { contextFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            HorizontalDivider()

            TurnUsageRow(
                label = t("turnUsageCachedInput"),
                tokens = breakdown.cachedInputTokens,
                ratePerMillion = breakdown.ratesCnyPerMillion.cachedInput,
                costCny = breakdown.cachedInputCostCny
            )
            TurnUsageRow(
                label = t("turnUsageUncachedInput"),
                tokens = breakdown.uncachedInputTokens,
                ratePerMillion = breakdown.ratesCnyPerMillion.uncachedInput,
                costCny = breakdown.uncachedInputCostCny
            )
            TurnUsageRow(
                label = t("turnUsageOutput"),
                tokens = breakdown.outputTokens,
                ratePerMillion = breakdown.ratesCnyPerMillion.output,
                costCny = breakdown.outputCostCny
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("turnUsageTotal"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "¥${QuotaFormatting.formatCnyAmount(breakdown.totalCostCny, maxDecimals = 6)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun TurnUsageRow(
    label: String,
    tokens: Long,
    ratePerMillion: Double,
    costCny: Double
) {
    val rateText = remember(ratePerMillion) {
        QuotaFormatting.formatCnyAmount(ratePerMillion, maxDecimals = 4)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${QuotaFormatting.formatIntegerTokens(tokens)} tok · ¥$rateText/1M",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "¥${QuotaFormatting.formatCnyAmount(costCny, maxDecimals = 6)}",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
