package asia.ownbangdream.yunoseek.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatRepositoryStreamingTest {

    private lateinit var db: YunoSeekDatabase
    private lateinit var repo: ChatRepository

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            YunoSeekDatabase::class.java
        ).allowMainThreadQueries().build()
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext(), "test-settings-repo")
        val api: YunoSeekApi = mock()
        repo = ChatRepository(db, settings, api)
    }

    @After
    fun teardown() { db.close() }

    @Test
    fun `appendMessageContent delegates to DAO`() = runTest {
        val cid = repo.createConversation("yuno")
        val mid = repo.createMessage(cid, MessageRole.ASSISTANT, "")
        repo.appendMessageContent(mid, "Hello")
        repo.appendMessageContent(mid, " world")
        val msg = db.messageDao().getById(mid)!!
        assertThat(msg.content).isEqualTo("Hello world")
    }

    @Test
    fun `appendMessageReasoning delegates to DAO`() = runTest {
        val cid = repo.createConversation("yuno")
        val mid = repo.createMessage(cid, MessageRole.ASSISTANT, "")
        repo.appendMessageReasoning(mid, "Thinking")
        val msg = db.messageDao().getById(mid)!!
        assertThat(msg.reasoning).isEqualTo("Thinking")
    }

    @Test
    fun `setMessageSearchResults delegates to DAO`() = runTest {
        val cid = repo.createConversation("yuno")
        val mid = repo.createMessage(cid, MessageRole.ASSISTANT, "")
        repo.setMessageSearchResults(mid, "[{}]")
        val msg = db.messageDao().getById(mid)!!
        assertThat(msg.searchResults).isEqualTo("[{}]")
    }

    @Test
    fun `finalizeMessage persists final fields and clears streaming`() = runTest {
        val cid = repo.createConversation("yuno")
        val mid = repo.createMessage(cid, MessageRole.ASSISTANT, "")
        repo.updateMessageStreaming(mid, true)

        repo.finalizeMessage(
            id = mid,
            content = "Final answer",
            reasoning = "Reasoning",
            searchResults = "[{\"url\":\"x\"}]",
            usageJson = "{\"totalTokens\":42}",
            isStreaming = false
        )

        val msg = db.messageDao().getById(mid)!!
        assertThat(msg.content).isEqualTo("Final answer")
        assertThat(msg.reasoning).isEqualTo("Reasoning")
        assertThat(msg.searchResults).isEqualTo("[{\"url\":\"x\"}]")
        assertThat(msg.usageJson).isEqualTo("{\"totalTokens\":42}")
        assertThat(msg.isStreaming).isFalse()
    }

    @Test
    fun `updateConversationTitle delegates to DAO`() = runTest {
        val cid = repo.createConversation("yuno")
        repo.updateConversationTitle(cid, "My Chat")
        val conv = db.conversationDao().getById(cid)!!
        assertThat(conv.title).isEqualTo("My Chat")
    }

    @Test
    fun `updateConversationPreview delegates to DAO`() = runTest {
        val cid = repo.createConversation("yuno")
        repo.updateConversationPreview(cid, "Preview text")
        val conv = db.conversationDao().getById(cid)!!
        assertThat(conv.lastMessagePreview).isEqualTo("Preview text")
    }

    @Test
    fun `getMessages returns snapshot list`() = runTest {
        val cid = repo.createConversation("yuno")
        repo.createMessage(cid, MessageRole.USER, "Hi")
        repo.createMessage(cid, MessageRole.ASSISTANT, "Hello")
        val msgs = repo.getMessages(cid)
        assertThat(msgs).hasSize(2)
        assertThat(msgs[0].role).isEqualTo(MessageRole.USER)
        assertThat(msgs[1].role).isEqualTo(MessageRole.ASSISTANT)
    }
}
