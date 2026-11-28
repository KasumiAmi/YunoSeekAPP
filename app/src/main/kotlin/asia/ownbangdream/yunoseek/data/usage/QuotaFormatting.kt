package asia.ownbangdream.yunoseek.data.usage

import asia.ownbangdream.yunoseek.i18n.Locale
import java.text.NumberFormat
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round

enum class QuotaLevel {
    HEALTHY,
    WARNING,
    LOW,
    UNKNOWN
}

object QuotaFormatting {

    fun formatTokenUsage(value: Long?): String {
        if (value == null) return "—"
        val tokens = max(0L, value).toDouble()
        val (amount, unit) = when {
            tokens >= 1_000_000_000.0 -> (tokens / 1_000_000_000.0) to "B"
            tokens >= 1_000_000.0 -> (tokens / 1_000_000.0) to "M"
            else -> (tokens / 1_000.0) to "k"
        }
        val digits = when {
            amount >= 100.0 -> 0
            amount >= 10.0 -> 1
            else -> 2
        }
        val formatted = "%.${digits}f".format(java.util.Locale.US, amount)
            .replace(Regex("\\.0+$"), "")
            .replace(Regex("(\\.\\d*?)0+$"), "$1")
        return "$formatted$unit"
    }

    fun formatIntegerTokens(value: Long?): String =
        value?.let { NumberFormat.getIntegerInstance(java.util.Locale.US).format(max(0L, it)) } ?: "—"

    fun formatQuotaPercent(value: Double?): String {
        if (value == null || !value.isFinite()) return "-"
        val clamped = round(max(0.0, min(100.0, value)) * 100.0) / 100.0
        return if (clamped % 1.0 == 0.0) {
            clamped.toInt().toString()
        } else {
            "%.2f".format(java.util.Locale.US, clamped).trimEnd('0').trimEnd('.')
        }
    }

    fun quotaLevel(percent: Double?): QuotaLevel {
        if (percent == null || !percent.isFinite()) return QuotaLevel.UNKNOWN
        return when {
            percent <= 10.0 -> QuotaLevel.LOW
            percent <= 30.0 -> QuotaLevel.WARNING
            else -> QuotaLevel.HEALTHY
        }
    }

    fun formatQuotaDuration(remainingMs: Long, locale: Locale): String {
        val ms = max(0L, remainingMs)
        val totalMinutes = max(1L, ceil(ms / 60_000.0).toLong())
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L
        return when (locale) {
            Locale.JA_JP -> when {
                days > 0L -> if (hours > 0L) "${days}日${hours}時間" else "${days}日"
                hours > 0L -> if (minutes > 0L) "${hours}時間${minutes}分" else "${hours}時間"
                else -> "${minutes}分"
            }
            Locale.ZH_HK, Locale.ZH_TW -> when {
                days > 0L -> if (hours > 0L) "$days 天 $hours 小時" else "$days 天"
                hours > 0L -> if (minutes > 0L) "$hours 小時 $minutes 分" else "$hours 小時"
                else -> "$minutes 分鐘"
            }
            Locale.ZH_CN -> when {
                days > 0L -> if (hours > 0L) "$days 天 $hours 小时" else "$days 天"
                hours > 0L -> if (minutes > 0L) "$hours 小时 $minutes 分" else "$hours 小时"
                else -> "$minutes 分钟"
            }
        }
    }

    fun formatCnyAmount(amount: Double?, maxDecimals: Int = 8, compact: Boolean = false): String {
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            return if (compact) "0.00" else "0"
        }
        if (compact) {
            if (amount < 0.01) {
                return trimFixedDecimals(amount, 4, 2)
            }
            return NumberFormat.getNumberInstance(java.util.Locale.US).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }.format(amount)
        }
        return trimFixedDecimals(amount, maxDecimals, 0)
    }

    private fun trimFixedDecimals(value: Double, maxDecimals: Int, minDecimals: Int): String {
        val factor = 10.0.pow(maxDecimals)
        val rounded = round(value * factor) / factor
        val fixed = "%.${maxDecimals}f".format(java.util.Locale.US, rounded)
        if (maxDecimals <= 0 || !fixed.contains('.')) return fixed
        val parts = fixed.split('.', limit = 2)
        var frac = parts[1].trimEnd('0')
        if (frac.length < minDecimals) {
            frac = parts[1].take(minDecimals)
        }
        return if (frac.isEmpty()) parts[0] else "${parts[0]}.$frac"
    }
}
