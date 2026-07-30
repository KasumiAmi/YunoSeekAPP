// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/YunoSeekApiTest.kt
package asia.ownbangdream.yunoseek.data.remote

import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import asia.ownbangdream.yunoseek.data.remote.dto.SummarizeRequestDto
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class YunoSeekApiTest {

    private lateinit var server: MockWebServer
    private lateinit var api: YunoSeekApi

    @BeforeEach
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = NetworkClient.createApiClient(server.url("/").toString())
    }

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `getConfig sends GET to api-config and parses response`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                    "models": [{"key": "gpt-4", "name": "GPT-4", "provider": "openai"}],
                    "apiKeys": {},
                    "captchaEnabled": false,
                    "announcementEnabled": false
                }
                """.trimIndent()
            )
        )

        val dto = api.getConfig()
        assertThat(dto.models).hasSize(1)
        assertThat(dto.models[0].key).isEqualTo("gpt-4")

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.path).isEqualTo("/api/config")
    }

    @Test
    fun `getModelHealth sends GET to api-model-health`() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"models": [{"key": "gpt-4", "status": "ok"}]}""")
        )

        val dto = api.getModelHealth()
        assertThat(dto.models[0].status).isEqualTo("ok")

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.path).isEqualTo("/api/model-health")
    }

    @Test
    fun `chatStream sends POST to api-chat-stream with body`() = runTest {
        server.enqueue(MockResponse().setBody("data: {\"choices\":[]}\n\n"))

        val request = ChatRequestDto(
            model = "gpt-4",
            messages = listOf(ChatMessageDto(role = "user", content = "Hi")),
            stream = true
        )
        val body = api.chatStream(request)
        assertThat(body.string()).isNotEmpty()

        val recorded = server.takeRequest()
        assertThat(recorded.method).isEqualTo("POST")
        assertThat(recorded.path).isEqualTo("/api/chat/stream")
        assertThat(recorded.body.readUtf8()).contains("\"model\":\"gpt-4\"")
    }

    @Test
    fun `summarize sends POST to api-summarize and returns title`() = runTest {
        server.enqueue(MockResponse().setBody("""{"title": "Summarized"}"""))

        val request = SummarizeRequestDto(
            messages = listOf(ChatMessageDto(role = "user", content = "Long")),
            model = "gpt-4"
        )
        val dto = api.summarize(request)
        assertThat(dto.title).isEqualTo("Summarized")

        val recorded = server.takeRequest()
        assertThat(recorded.method).isEqualTo("POST")
        assertThat(recorded.path).isEqualTo("/api/summarize")
    }

    @Test
    fun `getHandoff sends GET to api-handoff-token`() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"conversations":[]}""")
        )

        val dto = api.getHandoff("abc123")
        assertThat(dto.conversations).isEmpty()

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.path).isEqualTo("/api/handoff/abc123")
    }

    @Test
    fun `createHandoff sends POST to api-handoff and returns token`() = runTest {
        server.enqueue(MockResponse().setBody("""{"token": "new-token"}"""))

        val dto = api.createHandoff()
        assertThat(dto.token).isEqualTo("new-token")

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("POST")
        assertThat(request.path).isEqualTo("/api/handoff")
    }

    @Test
    fun `pushHandoff sends POST to api-handoff-token-push`() = runTest {
        server.enqueue(MockResponse().setBody(""))

        val payload = HandoffPayloadDto(conversations = emptyList())
        api.pushHandoff("tok123", payload)

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("POST")
        assertThat(request.path).isEqualTo("/api/handoff/tok123/push")
    }

    @Test
    fun `getAnimeSchedule sends GET to api-anime-schedule`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"title": "BanG Dream!", "episodes": [{"number": 1}]}"""
            )
        )

        val dto = api.getAnimeSchedule()
        assertThat(dto.title).isEqualTo("BanG Dream!")
        assertThat(dto.episodes).hasSize(1)
        assertThat(dto.episodes[0].number).isEqualTo(1)

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.path).isEqualTo("/api/anime-schedule")
    }

    @Test
    fun `checkApkUpdate sends GET to api-apk-check with versionCode query`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                    "versionCode": 8,
                    "versionName": "2.1.0",
                    "downloadUrl": "https://example.com/a.apk",
                    "updateMessage": "fix"
                }
                """.trimIndent()
            )
        )

        val dto = api.checkApkUpdate(7)
        assertThat(dto.versionCode).isEqualTo(8)

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.path).isEqualTo("/api/apk/check?versionCode=7")
    }

    @Test
    fun `getAnnouncement sends GET to api-announcement`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                    "id": "a1",
                    "title": "T",
                    "content": "C",
                    "date": "2026-07-30"
                }
                """.trimIndent()
            )
        )

        val dto = api.getAnnouncement()
        assertThat(dto.id).isEqualTo("a1")

        val request = server.takeRequest()
        assertThat(request.method).isEqualTo("GET")
        assertThat(request.path).isEqualTo("/api/announcement")
    }
}
