package asia.ownbangdream.yunoseek.data.usage

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object TokenUsageCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(values: Map<String, TokenUsageSnapshot>): String =
        json.encodeToString(values)

    fun decode(raw: String?): Map<String, TokenUsageSnapshot> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, TokenUsageSnapshot>>(raw)
        }.getOrDefault(emptyMap())
    }
}
