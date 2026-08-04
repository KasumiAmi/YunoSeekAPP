package asia.ownbangdream.yunoseek.data.usage

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TokenUsageCodecTest {

    @Test
    fun usageBucketsRoundTripWithoutMixingTokens() {
        val raw = TokenUsageCodec.encode(
            mapOf(
                "a" to TokenUsageSnapshot(totalTokens = 12, updatedAt = 100),
                "b" to TokenUsageSnapshot(totalTokens = 8, updatedAt = 200)
            )
        )

        val decoded = TokenUsageCodec.decode(raw)

        assertThat(decoded["a"]?.totalTokens).isEqualTo(12)
        assertThat(decoded["b"]?.totalTokens).isEqualTo(8)
    }

    @Test
    fun malformedDataFallsBackToEmptyBuckets() {
        assertThat(TokenUsageCodec.decode("not-json")).isEmpty()
        assertThat(TokenUsageCodec.decode(null)).isEmpty()
    }
}
