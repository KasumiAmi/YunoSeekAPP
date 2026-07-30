// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/DtoSerializationTest.kt
package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.json.Json
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DtoSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `ServerConfigDto deserializes from sample JSON`() {
        val source = """
        {
            "models": [
                {"key": "gpt-4", "name": "GPT-4", "provider": "openai"},
                {"key": "claude-3", "name": "Claude 3", "provider": "anthropic"}
            ],
            "apiKeys": {"openai": "sk-xxx"},
            "captchaEnabled": true,
            "announcementEnabled": false
        }
        """.trimIndent()

        val dto = json.decodeFromString<ServerConfigDto>(source)
        assertThat(dto.models).hasSize(2)
        assertThat(dto.models[0].key).isEqualTo("gpt-4")
        assertThat(dto.apiKeys["openai"]).isEqualTo("sk-xxx")
        assertThat(dto.captchaEnabled).isTrue()
        assertThat(dto.announcementEnabled).isFalse()
    }

    @Test
    fun `ModelHealthDto deserializes from sample JSON`() {
        val source = """
        {
            "models": [
                {"key": "gpt-4", "status": "ok"},
                {"key": "claude-3", "status": "down"}
            ]
        }
        """.trimIndent()

        val dto = json.decodeFromString<ModelHealthDto>(source)
        assertThat(dto.models).hasSize(2)
        assertThat(dto.models[0].status).isEqualTo("ok")
        assertThat(dto.models[1].status).isEqualTo("down")
    }

    @Test
    fun `ChatRequestDto serializes with snake_case fields`() {
        val request = ChatRequestDto(
            model = "gpt-4",
            messages = listOf(
                ChatMessageDto(role = "user", content = "Hello"),
                ChatMessageDto(role = "assistant", content = "Hi there")
            ),
            stream = true,
            temperature = 0.7
        )

        val encoded = json.encodeToString(ChatRequestDto.serializer(), request)
        assertThat(encoded).contains("\"model\":\"gpt-4\"")
        assertThat(encoded).contains("\"stream\":true")
        assertThat(encoded).contains("\"temperature\":0.7")
        assertThat(encoded).contains("\"role\":\"user\"")
    }

    @Test
    fun `ChatStreamDeltaDto deserializes content delta`() {
        val source = """
        {
            "choices": [
                {
                    "delta": {"content": "Hello"},
                    "index": 0
                }
            ]
        }
        """.trimIndent()

        val dto = json.decodeFromString<ChatStreamDeltaDto>(source)
        assertThat(dto.choices).hasSize(1)
        assertThat(dto.choices[0].delta.content).isEqualTo("Hello")
        assertThat(dto.choices[0].delta.reasoningContent).isNull()
    }

    @Test
    fun `ChatStreamDeltaDto deserializes reasoning_content delta`() {
        val source = """
        {
            "choices": [
                {
                    "delta": {"reasoning_content": "thinking..."},
                    "index": 0
                }
            ]
        }
        """.trimIndent()

        val dto = json.decodeFromString<ChatStreamDeltaDto>(source)
        assertThat(dto.choices[0].delta.reasoningContent).isEqualTo("thinking...")
        assertThat(dto.choices[0].delta.content).isNull()
    }

    @Test
    fun `SummarizeRequestDto serializes correctly`() {
        val request = SummarizeRequestDto(
            messages = listOf(ChatMessageDto(role = "user", content = "Long text")),
            model = "gpt-4"
        )

        val encoded = json.encodeToString(SummarizeRequestDto.serializer(), request)
        assertThat(encoded).contains("\"model\":\"gpt-4\"")
        assertThat(encoded).contains("\"role\":\"user\"")
    }

    @Test
    fun `SummarizeResponseDto deserializes correctly`() {
        val source = """
        {
            "title": "Conversation about Kotlin"
        }
        """.trimIndent()

        val dto = json.decodeFromString<SummarizeResponseDto>(source)
        assertThat(dto.title).isEqualTo("Conversation about Kotlin")
    }

    @Test
    fun `HandoffPayloadDto deserializes from sample JSON`() {
        val source = """
        {
            "conversations": [
                {
                    "id": "conv-1",
                    "title": "Test",
                    "profileKey": "yuno",
                    "createdAt": 1000,
                    "updatedAt": 2000,
                    "pinned": false,
                    "archivedAt": null,
                    "lastMessagePreview": "preview",
                    "tokenCount": 100,
                    "messages": [
                        {
                            "id": "msg-1",
                            "role": "USER",
                            "content": "Hello",
                            "reasoning": null,
                            "createdAt": 1500,
                            "isStreaming": false,
                            "searchResults": null,
                            "attachments": [
                                {
                                    "id": "att-1",
                                    "type": "IMAGE",
                                    "base64String": "base64data",
                                    "fileName": "image.png",
                                    "mimeType": "image/png",
                                    "sizeBytes": 1024
                                }
                            ]
                        }
                    ]
                }
            ]
        }
        """.trimIndent()

        val dto = json.decodeFromString<HandoffPayloadDto>(source)
        assertThat(dto.conversations).hasSize(1)
        val conv = dto.conversations[0]
        assertThat(conv.id).isEqualTo("conv-1")
        assertThat(conv.profileKey).isEqualTo("yuno")
        assertThat(conv.messages).hasSize(1)
        assertThat(conv.messages[0].attachments).hasSize(1)
        assertThat(conv.messages[0].attachments[0].type).isEqualTo("IMAGE")
    }

    @Test
    fun `HandoffCreateResponseDto deserializes token`() {
        val source = """{"token": "abc123"}"""
        val dto = json.decodeFromString<HandoffCreateResponseDto>(source)
        assertThat(dto.token).isEqualTo("abc123")
    }

    @Test
    fun `AnimeScheduleDto deserializes by day`() {
        val source = """
        {
            "schedule": [
                {"day": "Monday", "anime": [{"title": "Frieren", "time": "23:00"}]}
            ]
        }
        """.trimIndent()

        val dto = json.decodeFromString<AnimeScheduleDto>(source)
        assertThat(dto.schedule).hasSize(1)
        assertThat(dto.schedule[0].day).isEqualTo("Monday")
        assertThat(dto.schedule[0].anime[0].title).isEqualTo("Frieren")
    }

    @Test
    fun `ApkUpdateDto deserializes correctly`() {
        val source = """
        {
            "versionCode": 8,
            "versionName": "2.1.0",
            "downloadUrl": "https://example.com/app.apk",
            "updateMessage": "Bug fixes"
        }
        """.trimIndent()

        val dto = json.decodeFromString<ApkUpdateDto>(source)
        assertThat(dto.versionCode).isEqualTo(8)
        assertThat(dto.versionName).isEqualTo("2.1.0")
        assertThat(dto.downloadUrl).isEqualTo("https://example.com/app.apk")
        assertThat(dto.updateMessage).isEqualTo("Bug fixes")
    }

    @Test
    fun `AnnouncementDto deserializes correctly`() {
        val source = """
        {
            "id": "ann-1",
            "title": "Maintenance",
            "content": "Server down at 3am",
            "date": "2026-07-30"
        }
        """.trimIndent()

        val dto = json.decodeFromString<AnnouncementDto>(source)
        assertThat(dto.id).isEqualTo("ann-1")
        assertThat(dto.title).isEqualTo("Maintenance")
        assertThat(dto.content).isEqualTo("Server down at 3am")
        assertThat(dto.date).isEqualTo("2026-07-30")
    }
}
