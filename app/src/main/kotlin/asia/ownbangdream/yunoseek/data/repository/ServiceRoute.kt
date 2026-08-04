package asia.ownbangdream.yunoseek.data.repository

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

enum class ServiceRoute {
    PRIMARY,
    FALLBACK,
    UNKNOWN;

    companion object {
        fun fromJson(element: JsonElement?): ServiceRoute {
            val state = (element as? JsonObject)
                ?.get("state")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.lowercase()
            return when (state) {
                "primary" -> PRIMARY
                "fallback", "recovering" -> FALLBACK
                // An outage means neither route is currently serving traffic;
                // do not present it as a healthy backup route.
                "outage" -> UNKNOWN
                else -> UNKNOWN
            }
        }
    }
}
