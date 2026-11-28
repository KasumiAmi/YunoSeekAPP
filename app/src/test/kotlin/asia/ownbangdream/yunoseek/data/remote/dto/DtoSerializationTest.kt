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
            "model": "deepseek-chat",
            "apiProtocol": "anthropic",
            "providerName": "CommandCode",
            "reasoningEffort": "high",
            "hasVisionConfig": true,
            "handoffEnabled": true,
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
        assertThat(dto.model).isEqualTo("deepseek-chat")
        assertThat(dto.apiProtocol).isEqualTo("anthropic")
        assertThat(dto.providerName).isEqualTo("CommandCode")
        assertThat(dto.reasoningEffort).isEqualTo("high")
        assertThat(dto.hasVisionConfig).isTrue()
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
    fun `ModelHealthDto deserializes server chat quota and billing windows`() {
        val source = """
        {
            "chatQuota": {
                "totalTokens": 1234567,
                "totalCostCny": 18.42,
                "hasLegacyEstimate": true,
                "updatedAt": 1700000000000,
                "windows": {
                    "remainingPercent": 76.5,
                    "fiveHour": {"remainingPercent": 91.2, "exceeded": false, "resetAt": 1700005000000},
                    "weekly": {"remainingPercent": 76.5, "exceeded": false, "resetAt": 1700500000000},
                    "belowThreshold": false,
                    "fetchedAt": 1700000000000
                }
            },
            "chatRoute": {"ok": true}
        }
        """.trimIndent()

        val dto = json.decodeFromString<ModelHealthDto>(source)

        assertThat(dto.chatQuota?.totalTokens).isEqualTo(1_234_567L)
        assertThat(dto.chatQuota?.totalCostCny).isEqualTo(18.42)
        assertThat(dto.chatQuota?.hasLegacyEstimate).isTrue()
        assertThat(dto.chatQuota?.updatedAt).isEqualTo(1_700_000_000_000L)
        assertThat(dto.chatQuota?.windows?.fiveHour?.remainingPercent).isEqualTo(91.2)
        assertThat(dto.chatQuota?.windows?.weekly?.resetAt).isEqualTo(1_700_500_000_000L)
    }

    @Test
    fun `ModelHealthDto keeps quota nullable for old server response`() {
        val dto = json.decodeFromString<ModelHealthDto>("""{"models": []}""")

        assertThat(dto.chatQuota).isNull()
    }

    @Test
    fun `ChatRequestDto serializes with snake_case fields`() {
        val request = ChatRequestDto(
            model = "gpt-4",
            conversationId = "conv-1",
            messages = listOf(
                ChatMessageDto(role = "user", content = "Hello"),
                ChatMessageDto(role = "assistant", content = "Hi there")
            ),
            stream = true,
            temperature = 0.7
        )

        val encoded = json.encodeToString(ChatRequestDto.serializer(), request)
        assertThat(encoded).contains("\"model\":\"gpt-4\"")
        assertThat(encoded).contains("\"conversationId\":\"conv-1\"")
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
            model = "gpt-4",
            locale = "zh-CN"
        )

        val encoded = json.encodeToString(SummarizeRequestDto.serializer(), request)
        assertThat(encoded).contains("\"model\":\"gpt-4\"")
        assertThat(encoded).contains("\"locale\":\"zh-CN\"")
        assertThat(encoded).contains("\"role\":\"user\"")
    }

    @Test
    fun `SummarizeResponseDto deserializes correctly`() {
        val source = """{"title": "Conversation about Kotlin"}"""
        val dto = json.decodeFromString<SummarizeResponseDto>(source)
        assertThat(dto.title).isEqualTo("Conversation about Kotlin")
    }

    @Test
    fun `HandoffPayloadDto deserializes with messageTombstones and cardFavorites`() {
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
            ],
            "messageTombstones": [{"id": "m-del", "deletedAt": 999}],
            "cardFavorites": ["c-1"],
            "cardFavoritesUpdatedAt": 1234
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
        assertThat(dto.messageTombstones.single().id).isEqualTo("m-del")
        assertThat(dto.cardFavoritesUpdatedAt).isEqualTo(1234L)
    }

    @Test
    fun `AuthHandoffClaimRequestDto serializes token`() {
        val encoded = json.encodeToString(
            AuthHandoffClaimRequestDto.serializer(),
            AuthHandoffClaimRequestDto("CLAIM-123")
        )
        assertThat(encoded).isEqualTo("""{"token":"CLAIM-123"}""")
    }

    @Test
    fun `TurnUsageBreakdownDto deserializes from sample JSON`() {
        val source = """
        {
            "period": "peak",
            "timestampMs": 1785000000000,
            "contextWindow": 1000000,
            "contextPercent": 20,
            "ratesCnyPerMillion": {"cachedInput": 0.3, "uncachedInput": 2.0, "output": 3.0},
            "cachedInputTokens": 1000,
            "uncachedInputTokens": 2000,
            "outputTokens": 500,
            "totalTokens": 3500,
            "totalCostCny": 0.0058
        }
        """.trimIndent()

        val dto = json.decodeFromString<TurnUsageBreakdownDto>(source)
        assertThat(dto.period).isEqualTo("peak")
        assertThat(dto.contextPercent).isEqualTo(20)
        assertThat(dto.totalTokens).isEqualTo(3500L)
        assertThat(dto.ratesCnyPerMillion.output).isEqualTo(3.0)
    }

    @Test
    fun `HandoffCreateResponseDto deserializes token`() {
        val source = """{"token": "abc123"}"""
        val dto = json.decodeFromString<HandoffCreateResponseDto>(source)
        assertThat(dto.token).isEqualTo("abc123")
    }

    @Test
    fun `HandoffSyncResponseDto reads nested snapshot and root compatibility fields`() {
        val dto = json.decodeFromString<HandoffSyncResponseDto>(
            """{"snapshot":{"conversations":[{"id":"c1"}]},"conversations":[{"id":"c1"}],"savedAt":1234}"""
        )

        assertThat(dto.savedAt).isEqualTo(1234L)
        assertThat(dto.payload().conversations.single().id).isEqualTo("c1")
    }

    @Test
    fun `AnimeScheduleDto deserializes episodes structure and finished status`() {
        val source = """
        {
            "title": "BanG Dream! Ave Mujica",
            "originalTitle": "BanG Dream! Ave Mujica",
            "premiereDate": "2025-01-02",
            "premiereEpisodeCount": 3,
            "seriesStatus": "finished",
            "episodes": [
                {"number": 1, "titleZh": "第一集", "titleJa": "第1話", "airDate": "2025-01-02", "status": "aired", "staff": "监督: A"},
                {"number": 2, "titleZh": "第二集", "titleJa": "第2話", "airDate": "2025-01-09", "status": "aired"}
            ],
            "sourceUrls": ["https://example.com"]
        }
        """.trimIndent()

        val dto = json.decodeFromString<AnimeScheduleDto>(source)
        assertThat(dto.title).isEqualTo("BanG Dream! Ave Mujica")
        assertThat(dto.premiereDate).isEqualTo("2025-01-02")
        assertThat(dto.premiereEpisodeCount).isEqualTo(3)
        assertThat(dto.isFinished()).isTrue()
        assertThat(dto.episodes).hasSize(2)
        assertThat(dto.episodes[0].number).isEqualTo(1)
        assertThat(dto.episodes[0].titleZh).isEqualTo("第一集")
        assertThat(dto.episodes[0].titleJa).isEqualTo("第1話")
        assertThat(dto.episodes[0].airDate).isEqualTo("2025-01-02")
        assertThat(dto.episodes[0].status).isEqualTo("aired")
        assertThat(dto.sourceUrls).containsExactly("https://example.com")
    }

    @Test
    fun `AnimeScheduleDto tolerates missing fields`() {
        val source = """{"episodes": [{"number": 1}]}"""
        val dto = json.decodeFromString<AnimeScheduleDto>(source)
        assertThat(dto.title).isNull()
        assertThat(dto.isFinished()).isFalse()
        assertThat(dto.episodes).hasSize(1)
        assertThat(dto.episodes[0].titleZh).isNull()
        assertThat(dto.episodes[0].airDate).isNull()
        assertThat(dto.episodes[0].synopsisZh).isNull()
        assertThat(dto.episodes[0].synopsisJa).isNull()
        assertThat(dto.episodes[0].imageUrls).isEmpty()
    }

    @Test
    fun `AnimeScheduleDto deserializes synopsis and image urls`() {
        val source = """
        {"episodes": [{"number": 1, "synopsisZh": "Synopsis ZH", "synopsisJa": "Synopsis JA", "imageUrls": ["https://example.com/one.jpg", "https://example.com/two.jpg"]}]}
        """.trimIndent()

        val dto = json.decodeFromString<AnimeScheduleDto>(source)

        assertThat(dto.episodes[0].synopsisZh).isEqualTo("Synopsis ZH")
        assertThat(dto.episodes[0].synopsisJa).isEqualTo("Synopsis JA")
        assertThat(dto.episodes[0].imageUrls).containsExactly(
            "https://example.com/one.jpg",
            "https://example.com/two.jpg"
        )
    }

    @Test
    fun `AnimeScheduleDto tolerates staff as object`() {
        val source = """{"episodes": [{"number": 1, "staff": {"监督": "A", "脚本": "B"}}]}"""
        val dto = json.decodeFromString<AnimeScheduleDto>(source)
        assertThat(dto.episodes[0].staff).isNotNull()
        assertThat(dto.episodes[0].staff!!.toString()).contains("监督")
    }

    @Test
    fun `ApkUpdateDto deserializes correctly`() {
        val source = """
        {
            "latestVersion": "2.1.0",
            "latestVersionCode": 210,
            "changelog": "Bug fixes",
            "forceUpdate": false
        }
        """.trimIndent()

        val dto = json.decodeFromString<ApkUpdateDto>(source)
        assertThat(dto.latestVersion).isEqualTo("2.1.0")
        assertThat(dto.latestVersionCode).isEqualTo(210)
        assertThat(dto.changelog).isEqualTo("Bug fixes")
        assertThat(dto.forceUpdate).isFalse()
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

    @Test
    fun `AnnouncementDto deserializes current announcement envelope without date`() {
        val source = """
        {
            "available": true,
            "announcements": [
                {
                    "id": "announcement-1",
                    "title": "Latest",
                    "content": "Body",
                    "level": "info",
                    "updatedAt": 1785173948105
                }
            ],
            "title": "Latest",
            "content": "Body",
            "level": "info",
            "updatedAt": 1785173948105
        }
        """.trimIndent()

        val dto = json.decodeFromString<AnnouncementDto>(source)

        assertThat(dto.announcements).hasSize(1)
        assertThat(dto.announcements.first().id).isEqualTo("announcement-1")
        assertThat(dto.announcements.first().date).isEmpty()
        assertThat(dto.announcements.first().updatedAt).isEqualTo(1785173948105L)
    }
}
