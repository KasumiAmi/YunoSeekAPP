package asia.ownbangdream.yunoseek.ui.screens.settings

import org.assertj.core.api.Assertions.assertThat
import org.junit.Test

class TokenUsageFormatterTest {

    @Test
    fun nullUsageUsesDash() {
        assertThat(formatLargeTokenCount(null)).isEqualTo("—")
    }

    @Test
    fun largeUsageUsesGroupingWithoutCompactSuffix() {
        assertThat(formatLargeTokenCount(12_345_678)).isEqualTo("12,345,678")
    }

    @Test
    fun zeroUsageRemainsZero() {
        assertThat(formatLargeTokenCount(0)).isEqualTo("0")
    }
}
