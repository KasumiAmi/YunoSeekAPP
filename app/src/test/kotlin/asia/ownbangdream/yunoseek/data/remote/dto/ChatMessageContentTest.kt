package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChatMessageContentTest {

    private val json = Json { encodeDefaults = true }

    @Test
    fun `text only content remains a json string`() {
        val content = ChatMessageContent.from("hello", emptyList())

        assertThat(content).isInstanceOf(JsonPrimitive::class.java)
        assertThat(content.jsonPrimitive.content).isEqualTo("hello")
    }

    @Test
    fun `image content uses text and image url parts`() {
        val first = "data:image/jpeg;base64,AAA"
        val second = "data:image/jpeg;base64,BBB"
        val content = ChatMessageContent.from("look", listOf(first, second))

        assertThat(content).isInstanceOf(JsonArray::class.java)
        val parts = content as JsonArray
        assertThat(parts).hasSize(3)
        assertThat(parts[0].jsonObject["type"]!!.jsonPrimitive.content).isEqualTo("text")
        assertThat(parts[0].jsonObject["text"]!!.jsonPrimitive.content).isEqualTo("look")
        assertThat(
            parts[1].jsonObject["image_url"]!!.jsonObject["url"]!!.jsonPrimitive.content
        ).isEqualTo(first)
        assertThat(
            parts[2].jsonObject["image_url"]!!.jsonObject["url"]!!.jsonPrimitive.content
        ).isEqualTo(second)

        val encoded = json.encodeToString(
            ChatMessageDto.serializer(),
            ChatMessageDto(role = "user", content = content)
        )
        assertThat(encoded).contains("\"type\":\"image_url\"")
        assertThat(encoded).contains(first)
    }
}
