package asia.ownbangdream.yunoseek.data.usage

import asia.ownbangdream.yunoseek.i18n.Locale
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class QuotaFormattingTest {

    @Test
    fun `formatTokenUsage formats k, M, and B units compactly`() {
        assertThat(QuotaFormatting.formatTokenUsage(null)).isEqualTo("—")
        assertThat(QuotaFormatting.formatTokenUsage(850L)).isEqualTo("0.85k")
        assertThat(QuotaFormatting.formatTokenUsage(12_340L)).isEqualTo("12.3k")
        assertThat(QuotaFormatting.formatTokenUsage(1_500_000L)).isEqualTo("1.5M")
        assertThat(QuotaFormatting.formatTokenUsage(2_345_000_000L)).isEqualTo("2.35B")
    }

    @Test
    fun `formatQuotaPercent clamps bounds and strips trailing zeros`() {
        assertThat(QuotaFormatting.formatQuotaPercent(null)).isEqualTo("-")
        assertThat(QuotaFormatting.formatQuotaPercent(Double.NaN)).isEqualTo("-")
        assertThat(QuotaFormatting.formatQuotaPercent(-5.0)).isEqualTo("0")
        assertThat(QuotaFormatting.formatQuotaPercent(105.0)).isEqualTo("100")
        assertThat(QuotaFormatting.formatQuotaPercent(82.50)).isEqualTo("82.5")
    }

    @Test
    fun `quotaLevel classifies thresholds accurately`() {
        assertThat(QuotaFormatting.quotaLevel(null)).isEqualTo(QuotaLevel.UNKNOWN)
        assertThat(QuotaFormatting.quotaLevel(5.0)).isEqualTo(QuotaLevel.LOW)
        assertThat(QuotaFormatting.quotaLevel(10.0)).isEqualTo(QuotaLevel.LOW)
        assertThat(QuotaFormatting.quotaLevel(25.0)).isEqualTo(QuotaLevel.WARNING)
        assertThat(QuotaFormatting.quotaLevel(30.0)).isEqualTo(QuotaLevel.WARNING)
        assertThat(QuotaFormatting.quotaLevel(75.0)).isEqualTo(QuotaLevel.HEALTHY)
    }

    @Test
    fun `formatQuotaDuration formats days, hours, and minutes per locale`() {
        assertThat(QuotaFormatting.formatQuotaDuration(45 * 60_000L, Locale.ZH_CN)).isEqualTo("45 分钟")
        assertThat(QuotaFormatting.formatQuotaDuration(2 * 3_600_000L + 15 * 60_000L, Locale.ZH_TW))
            .isEqualTo("2 小時 15 分")
        assertThat(QuotaFormatting.formatQuotaDuration(26 * 3_600_000L, Locale.JA_JP)).isEqualTo("1日2時間")
    }

    @Test
    fun `formatCnyAmount formats both compact and detailed values`() {
        assertThat(QuotaFormatting.formatCnyAmount(0.0, compact = true)).isEqualTo("0.00")
        assertThat(QuotaFormatting.formatCnyAmount(0.001234, compact = true)).isEqualTo("0.0012")
        assertThat(QuotaFormatting.formatCnyAmount(12.345, compact = true)).isEqualTo("12.35")
        assertThat(QuotaFormatting.formatCnyAmount(0.000580, maxDecimals = 6)).isEqualTo("0.00058")
    }
}
