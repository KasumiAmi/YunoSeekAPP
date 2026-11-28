package asia.ownbangdream.yunoseek.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.ThreadLocalRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

/**
 * Exponential backoff retry helper for transient network errors and upstream 429/5xx responses.
 */
object RetryPolicy {
    private val json = Json { ignoreUnknownKeys = true }
    private val retryableStatusCodes = setOf(408, 429, 502, 503, 504)

    suspend fun <T> execute(
        maxAttempts: Int = 3,
        initialDelayMs: Long = 800L,
        maxDelayMs: Long = 10_000L,
        block: suspend () -> T
    ): T {
        var attempt = 0
        while (true) {
            attempt += 1
            try {
                return block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                if (attempt >= maxAttempts || !isRetryable(error)) {
                    throw error
                }
                val delayMs = computeDelayMs(error, attempt, initialDelayMs, maxDelayMs)
                delay(delayMs)
            }
        }
    }

    internal fun isRetryable(error: Throwable): Boolean = when (error) {
        is HttpException -> error.code() in retryableStatusCodes
        is SocketTimeoutException -> true
        is IOException -> true
        else -> false
    }

    internal fun computeDelayMs(
        error: Throwable,
        attempt: Int,
        initialDelayMs: Long,
        maxDelayMs: Long
    ): Long {
        if (error is HttpException) {
            extractRetryAfterMs(error)?.let { hinted ->
                return hinted.coerceIn(200L, maxDelayMs)
            }
        }
        val exp = initialDelayMs * (1L shl (attempt - 1).coerceAtLeast(0))
        val capped = exp.coerceAtMost(maxDelayMs)
        val jitter = ThreadLocalRandom.current().nextLong(0L, (capped / 4L).coerceAtLeast(1L))
        return (capped + jitter).coerceAtMost(maxDelayMs)
    }

    private fun extractRetryAfterMs(error: HttpException): Long? {
        val response = error.response() ?: return null
        response.headers()["Retry-After"]?.trim()?.toLongOrNull()?.let { seconds ->
            if (seconds > 0L) return seconds * 1000L
        }
        val rawBody = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
        if (rawBody.isBlank()) return null
        return runCatching {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            obj["retryAfterSeconds"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()?.let { sec ->
                if (sec > 0.0) (sec * 1000.0).toLong() else null
            }
        }.getOrNull()
    }
}
