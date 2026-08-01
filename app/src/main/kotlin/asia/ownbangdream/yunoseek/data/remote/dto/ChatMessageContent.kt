package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

object ChatMessageContent {
    fun from(text: String, imageDataUris: List<String>): JsonElement {
        if (imageDataUris.isEmpty()) return JsonPrimitive(text)

        return buildJsonArray {
            if (text.isNotBlank()) {
                add(
                    buildJsonObject {
                        put("type", "text")
                        put("text", text)
                    }
                )
            }
            imageDataUris.forEach { dataUri ->
                add(
                    buildJsonObject {
                        put("type", "image_url")
                        putJsonObject("image_url") {
                            put("url", dataUri)
                        }
                    }
                )
            }
        }
    }
}
