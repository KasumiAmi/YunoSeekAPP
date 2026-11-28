package asia.ownbangdream.yunoseek.data.remote

import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import retrofit2.HttpException
import retrofit2.Response

class RetryPolicyTest {

    @Test
    fun `retries transient IOException and returns success`() = runTest {
        var attempts = 0
        val result = RetryPolicy.execute(maxAttempts = 3, initialDelayMs = 1L, maxDelayMs = 5L) {
            attempts += 1
            if (attempts < 3) throw IOException("transient")
            "ok"
        }
        assertThat(result).isEqualTo("ok")
        assertThat(attempts).isEqualTo(3)
    }

    @Test
    fun `does not retry non-retryable 400 HttpException`() = runTest {
        var attempts = 0
        val failure = runCatching {
            RetryPolicy.execute(maxAttempts = 3, initialDelayMs = 1L, maxDelayMs = 5L) {
                attempts += 1
                val body = """{"error":"bad"}""".toResponseBody("application/json".toMediaType())
                throw HttpException(Response.error<String>(400, body))
            }
        }.exceptionOrNull()

        assertThat(failure).isInstanceOf(HttpException::class.java)
        assertThat(attempts).isEqualTo(1)
    }

    @Test
    fun `retries 429 and respects retryAfterSeconds`() {
        val body = """{"retryAfterSeconds":2}""".toResponseBody("application/json".toMediaType())
        val ex = HttpException(Response.error<String>(429, body))
        assertThat(RetryPolicy.isRetryable(ex)).isTrue()
        assertThat(RetryPolicy.computeDelayMs(ex, 1, 500L, 10_000L)).isEqualTo(2_000L)
    }
}
