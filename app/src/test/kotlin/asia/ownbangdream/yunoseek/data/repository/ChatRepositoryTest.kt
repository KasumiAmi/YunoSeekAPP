// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepositoryTest.kt
package asia.ownbangdream.yunoseek.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffCreateResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffDeletionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPullRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPushRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffSyncResponseDto
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.SummarizeRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.SummarizeResponseDto
import asia.ownbangdream.yunoseek.data.remote.sse.SseEvent
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import okio.Buffer
import okio.BufferedSource
import okio.Source
import okio.Timeout
import okio.buffer
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatRepositoryTest {

    private lateinit var database: YunoSeekDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var api: FakeApi
    private lateinit var repo: ChatRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            YunoSeekDatabase::class.java
        ).allowMainThreadQueries().build()
        settings = SettingsRepository(context, name = "chat_repo_test_${System.nanoTime()}")
        api = FakeApi()
        repo = ChatRepository(database, settings, api, OkHttpClient())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `createConversation inserts new conversation and returns id`(): Unit = runTest {
        val id = repo.createConversation(profileKey = "yuno")
        assertThat(id).isNotEmpty()

        val conv = database.conversationDao().getById(id)
        assertThat(conv).isNotNull
        assertThat(conv?.profileKey).isEqualTo("yuno")
    }

    @Test
    fun `summarizeConversation sends trimmed first message and locale`() = runTest {
        api.summarizeResponse = SummarizeResponseDto(title = "  Kotlin 问题排查  ")

        val title = repo.summarizeConversation("  帮我排查 Kotlin 问题  ", "zh-CN")

        assertThat(title).isEqualTo("Kotlin 问题排查")
        assertThat(api.summarizeCalls).hasSize(1)
        val request = api.summarizeCalls.single()
        assertThat(request.locale).isEqualTo("zh-CN")
        assertThat(request.messages).hasSize(1)
        assertThat(request.messages.single().content.toString()).isEqualTo("\"帮我排查 Kotlin 问题\"")
    }

    @Test
    fun `getConversationProfileKey returns bound key or null`(): Unit = runTest {
        val id = repo.createConversation("miyako")
        assertThat(repo.getConversationProfileKey(id)).isEqualTo("miyako")
        assertThat(repo.getConversationProfileKey("nonexistent")).isNull()
    }

    @Test
    fun `observeActiveConversations returns only active conversations`(): Unit = runTest {
        repo.createConversation("yuno")
        val archivedId = repo.createConversation("miyako")
        repo.archiveConversation(archivedId)

        val active = repo.observeActiveConversations().first()
        assertThat(active).hasSize(1)
        assertThat(active[0].profileKey).isEqualTo("yuno")
    }

    @Test
    fun `observeArchivedConversations returns only archived`(): Unit = runTest {
        val id1 = repo.createConversation("yuno")
        val id2 = repo.createConversation("miyako")
        repo.archiveConversation(id1)

        val archived = repo.observeArchivedConversations().first()
        assertThat(archived).hasSize(1)
        assertThat(archived[0].id).isEqualTo(id1)
    }

    @Test
    fun `searchConversations delegates to dao`(): Unit = runTest {
        repo.createConversation("yuno") // 默认 title 为 "New Conversation"
        val id = repo.createConversation("yuno")
        database.conversationDao().upsert(
            database.conversationDao().getById(id)!!.copy(title = "Kotlin Talk")
        )

        val results = repo.searchConversations("Kotlin").first()
        assertThat(results).hasSize(1)
        assertThat(results[0].title).isEqualTo("Kotlin Talk")
    }

    @Test
    fun `pinConversation updates pinned flag`(): Unit = runTest {
        val id = repo.createConversation("yuno")
        repo.pinConversation(id, true)

        val conv = database.conversationDao().getById(id)
        assertThat(conv?.pinned).isTrue()
    }

    @Test
    fun `unarchiveConversation clears archivedAt`(): Unit = runTest {
        val id = repo.createConversation("yuno")
        repo.archiveConversation(id)
        repo.unarchiveConversation(id)

        val conv = database.conversationDao().getById(id)
        assertThat(conv?.archivedAt).isNull()
    }

    @Test
    fun `deleteConversation removes conversation and cascades messages`(): Unit = runTest {
        val id = repo.createConversation("yuno")
        val msgId = repo.createMessage(id, MessageRole.USER, "Hi")
        repo.deleteConversation(id)

        assertThat(database.conversationDao().getById(id)).isNull()
        assertThat(database.messageDao().getById(msgId)).isNull()
    }

    @Test
    fun `createMessage inserts new message and returns id`(): Unit = runTest {
        val cid = repo.createConversation("yuno")
        val mid = repo.createMessage(cid, MessageRole.USER, "Hello")

        val msg = database.messageDao().getById(mid)
        assertThat(msg).isNotNull
        assertThat(msg?.content).isEqualTo("Hello")
        assertThat(msg?.role).isEqualTo(MessageRole.USER)
    }

    @Test
    fun `observeMessages returns messages for conversation`(): Unit = runTest {
        val cid = repo.createConversation("yuno")
        repo.createMessage(cid, MessageRole.USER, "Q")
        repo.createMessage(cid, MessageRole.ASSISTANT, "A")

        val msgs = repo.observeMessages(cid).first()
        assertThat(msgs).hasSize(2)
    }

    @Test
    fun `updateMessageStreaming updates the flag`(): Unit = runTest {
        val cid = repo.createConversation("yuno")
        val mid = repo.createMessage(cid, MessageRole.ASSISTANT, "streaming...")
        repo.updateMessageStreaming(mid, true)

        val msg = database.messageDao().getById(mid)
        assertThat(msg?.isStreaming).isTrue()
    }

    @Test
    fun `chatStream emits Delta events from response body`(): Unit = runTest {
        api.chatStreamBody = """
            data: {"choices":[{"delta":{"content":"Hello"}}]}

            data: {"choices":[{"delta":{"content":" world"}}]}

            data: [DONE]

        """.trimIndent().toResponseBody(null)

        val events = repo.chatStream(
            ChatRequestDto(
                model = "gpt-4",
                messages = listOf(ChatMessageDto(role = "user", content = "Hi"))
            )
        ).toList()

        assertThat(events).hasSize(3)
        assertThat(events[0]).isEqualTo(SseEvent.Delta("Hello"))
        assertThat(events[1]).isEqualTo(SseEvent.Delta(" world"))
        assertThat(events[2]).isEqualTo(SseEvent.Done)
    }

    @Test
    fun `chatStream emits the first event before the response completes`(): Unit = runTest {
        val allowSecondChunk = CountDownLatch(1)
        val firstEvent = CountDownLatch(1)
        val received = mutableListOf<SseEvent>()
        val firstChunk = "data: {\"choices\":[{\"delta\":{\"content\":\"first\"}}]}\n\n".encodeToByteArray()
        val secondChunk = "data: [DONE]\n\n".encodeToByteArray()
        api.chatStreamBody = streamingResponseBody(
            firstChunk = firstChunk,
            secondChunk = secondChunk,
            allowSecondChunk = allowSecondChunk
        )

        val job = launch(Dispatchers.Default) {
            repo.chatStream(
                ChatRequestDto(
                    model = "gpt-4",
                    messages = listOf(ChatMessageDto(role = "user", content = "Hi"))
                )
            ).collect { event ->
                received += event
                firstEvent.countDown()
            }
        }

        try {
            assertThat(firstEvent.await(1, TimeUnit.SECONDS)).isTrue()
            assertThat(received.first()).isEqualTo(SseEvent.Delta("first"))
        } finally {
            allowSecondChunk.countDown()
            job.join()
        }

        assertThat(received).containsExactly(SseEvent.Delta("first"), SseEvent.Done)
    }

    @Test
    fun `chatStream emits ReasoningDelta for think content`(): Unit = runTest {
        api.chatStreamBody = """
            data: {"choices":[{"delta":{"content":"<think>reasoning"}}]}

            data: {"choices":[{"delta":{"content":"</think>answer"}}]}

            data: [DONE]

        """.trimIndent().toResponseBody(null)

        val events = repo.chatStream(
            ChatRequestDto(
                model = "gpt-4",
                messages = listOf(ChatMessageDto(role = "user", content = "Hi"))
            )
        ).toList()

        assertThat(events).hasSize(3)
        assertThat(events[0]).isEqualTo(SseEvent.ReasoningDelta("reasoning"))
        assertThat(events[1]).isEqualTo(SseEvent.Delta("answer"))
        assertThat(events[2]).isEqualTo(SseEvent.Done)
    }

    @Test
    fun `pushHandoff gathers all data and calls api pushHandoff`(): Unit = runTest {
        val cid = repo.createConversation("yuno")
        repo.createMessage(cid, MessageRole.USER, "Hello")

        repo.pushHandoff("tok-123")

        assertThat(api.pushHandoffCalls).hasSize(1)
        val request = api.pushHandoffCalls.last()
        assertThat(request.token).isEqualTo("tok-123")
        assertThat(request.snapshot.conversations).hasSize(1)
        assertThat(request.snapshot.conversations[0].messages).hasSize(1)
    }

    @Test
    fun `pullHandoff fetches payload and inserts into database`(): Unit = runTest {
        api.handoffPayload = HandoffPayloadDto(
            conversations = listOf(
                HandoffPayloadDtoFixtures.conversationDto(
                    id = "ext-1",
                    msgId = "ext-m1",
                    attId = "ext-a1"
                )
            )
        )

        repo.pullHandoff("tok-456")

        assertThat(api.pullHandoffCalls).hasSize(1)
        assertThat(api.pullHandoffCalls.last().token).isEqualTo("tok-456")
        val conv = database.conversationDao().getById("ext-1")
        assertThat(conv).isNotNull
        assertThat(conv?.title).isEqualTo("Imported")
        val msgs = database.messageDao().getByConversation("ext-1")
        assertThat(msgs).hasSize(1)
        val atts = database.attachmentDao().getByMessage("ext-m1")
        assertThat(atts).hasSize(1)
    }

    @Test
    fun `pullHandoff imports a Web preview attachment`() : Unit = runTest {
        api.handoffPayload = HandoffPayloadDto(
            conversations = listOf(
                asia.ownbangdream.yunoseek.data.remote.dto.HandoffConversationDto(
                    id = "web-conv",
                    updatedAt = 2000L,
                    messages = listOf(
                        asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageDto(
                            id = "web-msg",
                            role = "user",
                            content = "image",
                            attachments = listOf(
                                asia.ownbangdream.yunoseek.data.remote.dto.HandoffAttachmentDto(
                                    type = "image/png",
                                    name = "image.png",
                                    url = "data:image/png;base64,AAAA",
                                    size = 4L
                                )
                            )
                        )
                    )
                )
            )
        )

        repo.pullHandoff("tok-web")

        val message = database.messageDao().getByConversation("web-conv").single()
        assertThat(message.role).isEqualTo(MessageRole.USER)
        assertThat(database.attachmentDao().getByMessage(message.id).single().fileName)
            .isEqualTo("image.png")
    }

    @Test
    fun `deleting a conversation persists a handoff tombstone`() : Unit = runTest {
        val id = repo.createConversation("yuno")
        repo.deleteConversation(id)

        assertThat(database.conversationDao().getById(id)).isNull()
        assertThat(settings.settingsFlow.first().handoffDeletedConversations).containsKey(id)
    }

    @Test
    fun `pullHandoff applies a remote deletion tombstone`() : Unit = runTest {
        val id = repo.createConversation("yuno")
        api.handoffPayload = HandoffPayloadDto(
            deletedConversations = listOf(HandoffDeletionDto(id = id, deletedAt = Long.MAX_VALUE))
        )

        repo.pullHandoff("tok-delete")

        assertThat(database.conversationDao().getById(id)).isNull()
    }

    @Test
    fun `syncHandoff sends local snapshot and applies merged response`(): Unit = runTest {
        val localId = repo.createConversation("yuno")
        repo.createMessage(localId, MessageRole.USER, "Local")
        api.handoffPayload = HandoffPayloadDto(
            conversations = listOf(
                HandoffPayloadDtoFixtures.conversationDto(
                    id = "remote-1",
                    msgId = "remote-m1",
                    attId = "remote-a1"
                )
            )
        )

        repo.syncHandoff("tok-sync")

        val request = api.pullHandoffCalls.last()
        assertThat(request.token).isEqualTo("tok-sync")
        assertThat(request.snapshot?.conversations?.map { it.id }).contains(localId)
        assertThat(database.conversationDao().getById("remote-1")).isNotNull
    }

    @Test
    fun `pushHandoff applies the server merged response`(): Unit = runTest {
        api.pushHandoffResponse = HandoffSyncResponseDto(
            snapshot = HandoffPayloadDto(
                conversations = listOf(
                    HandoffPayloadDtoFixtures.conversationDto(
                        id = "merged-1",
                        msgId = "merged-m1",
                        attId = "merged-a1"
                    )
                )
            )
        )

        repo.pushHandoff("tok-push")

        assertThat(database.conversationDao().getById("merged-1")).isNotNull
        assertThat(database.messageDao().getByConversation("merged-1")).hasSize(1)
    }

    @Test
    fun `setHandoffToken persists token via settings`(): Unit = runTest {
        repo.setHandoffToken("new-token")
        val settings = settings.settingsFlow.first()
        assertThat(settings.handoffToken).isEqualTo("new-token")
    }
}

/** 测试用 Fake YunoSeekApi。 */
private fun streamingResponseBody(
    firstChunk: ByteArray,
    secondChunk: ByteArray,
    allowSecondChunk: CountDownLatch
): ResponseBody {
    val source = object : Source {
        private var reads = 0

        override fun read(sink: Buffer, byteCount: Long): Long {
            return when (reads++) {
                0 -> {
                    sink.write(firstChunk)
                    firstChunk.size.toLong()
                }
                1 -> {
                    check(allowSecondChunk.await(2, TimeUnit.SECONDS))
                    sink.write(secondChunk)
                    secondChunk.size.toLong()
                }
                else -> -1L
            }
        }

        override fun timeout(): Timeout = Timeout.NONE

        override fun close() = Unit
    }.buffer()

    return object : ResponseBody() {
        override fun contentType() = null
        override fun contentLength() = -1L
        override fun source(): BufferedSource = source
        override fun close() = source.close()
    }
}

private class FakeApi : YunoSeekApi {
    var chatStreamBody: ResponseBody = "".toResponseBody(null)
    var handoffPayload: HandoffPayloadDto = HandoffPayloadDto()
    var pushHandoffResponse: HandoffSyncResponseDto = HandoffSyncResponseDto()
    var summarizeResponse: SummarizeResponseDto = SummarizeResponseDto(title = "Summary")
    val summarizeCalls = mutableListOf<SummarizeRequestDto>()
    val pushHandoffCalls = mutableListOf<HandoffPushRequestDto>()
    val pullHandoffCalls = mutableListOf<HandoffPullRequestDto>()

    override suspend fun getConfig() = throw NotImplementedError()
    override suspend fun getModelHealth() = throw NotImplementedError()
    override suspend fun chatStream(request: ChatRequestDto): ResponseBody = chatStreamBody
    override suspend fun summarize(request: SummarizeRequestDto): SummarizeResponseDto {
        summarizeCalls.add(request)
        return summarizeResponse
    }
    override suspend fun createHandoff(): HandoffCreateResponseDto =
        HandoffCreateResponseDto(token = "fake-token")
    override suspend fun pullHandoff(request: HandoffPullRequestDto): HandoffSyncResponseDto {
        pullHandoffCalls.add(request)
        return HandoffSyncResponseDto(snapshot = handoffPayload)
    }
    override suspend fun pushHandoff(request: HandoffPushRequestDto): HandoffSyncResponseDto {
        pushHandoffCalls.add(request)
        return pushHandoffResponse
    }
    override suspend fun getAnimeSchedule() = throw NotImplementedError()
    override suspend fun checkApkUpdate(versionCode: Int, abi: String) = throw NotImplementedError()
    override suspend fun getAnnouncement() = throw NotImplementedError()
}

/** 测试用 HandoffPayloadDto 构造工具。 */
private object HandoffPayloadDtoFixtures {
    fun conversationDto(
        id: String = "c1",
        msgId: String = "m1",
        attId: String = "a1"
    ) = asia.ownbangdream.yunoseek.data.remote.dto.HandoffConversationDto(
        id = id,
        title = "Imported",
        profileKey = "yuno",
        createdAt = 1000L,
        updatedAt = 2000L,
        pinned = false,
        archivedAt = null,
        lastMessagePreview = "preview",
        tokenCount = 50L,
        messages = listOf(
            asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageDto(
                id = msgId,
                role = "USER",
                content = "Hi",
                reasoning = null,
                createdAt = 1500L,
                isStreaming = false,
                searchResults = null,
                attachments = listOf(
                    asia.ownbangdream.yunoseek.data.remote.dto.HandoffAttachmentDto(
                        id = attId,
                        type = "IMAGE",
                        base64String = "base64",
                        fileName = "img.png",
                        mimeType = "image/png",
                        sizeBytes = 1024L
                    )
                )
            )
        )
    )
}
