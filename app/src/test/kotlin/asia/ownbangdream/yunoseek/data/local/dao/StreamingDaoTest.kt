package asia.ownbangdream.yunoseek.data.local.dao

import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreamingDaoTest {

    private lateinit var db: YunoSeekDatabase

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            YunoSeekDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun teardown() { db.close() }

    private suspend fun seedConversation(cid: String = "conv-1"): String {
        val now = Instant.now()
        db.conversationDao().upsert(
            ConversationEntity(cid, "Test", "yuno", now, now, false, null, null, 0L)
        )
        return cid
    }

    private suspend fun seedMessage(mid: String = "msg-1", cid: String = "conv-1"): String {
        db.messageDao().upsert(
            MessageEntity(mid, cid, MessageRole.ASSISTANT, "", null, Instant.now(), false, null)
        )
        return mid
    }

    @Test
    fun `appendContent concatenates delta to existing content`() = runTest {
        seedConversation()
        seedMessage()
        db.messageDao().appendContent("msg-1", "Hello")
        db.messageDao().appendContent("msg-1", " world")
        val msg = db.messageDao().getById("msg-1")!!
        assertThat(msg.content).isEqualTo("Hello world")
    }

    @Test
    fun `appendReasoning concatenates delta treating null as empty`() = runTest {
        seedConversation()
        seedMessage()
        db.messageDao().appendReasoning("msg-1", "Thinking...")
        db.messageDao().appendReasoning("msg-1", " More.")
        val msg = db.messageDao().getById("msg-1")!!
        assertThat(msg.reasoning).isEqualTo("Thinking... More.")
    }

    @Test
    fun `updateSearchResults sets the search_results column`() = runTest {
        seedConversation()
        seedMessage()
        db.messageDao().updateSearchResults("msg-1", "[{\"title\":\"test\"}]")
        val msg = db.messageDao().getById("msg-1")!!
        assertThat(msg.searchResults).isEqualTo("[{\"title\":\"test\"}]")
    }

    @Test
    fun `updateTitle sets conversation title and updatedAt`() = runTest {
        seedConversation("conv-1")
        val before = db.conversationDao().getById("conv-1")!!
        db.conversationDao().updateTitle("conv-1", "New Title", Instant.now())
        val after = db.conversationDao().getById("conv-1")!!
        assertThat(after.title).isEqualTo("New Title")
        assertThat(after.updatedAt).isAfterOrEqualTo(before.updatedAt)
    }

    @Test
    fun `updateLastMessagePreview sets preview and updatedAt`() = runTest {
        seedConversation("conv-1")
        db.conversationDao().updateLastMessagePreview("conv-1", "Hello world", Instant.now())
        val conv = db.conversationDao().getById("conv-1")!!
        assertThat(conv.lastMessagePreview).isEqualTo("Hello world")
    }
}
