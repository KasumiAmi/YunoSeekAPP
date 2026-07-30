// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/local/MessageDaoTest.kt
package asia.ownbangdream.yunoseek.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.local.dao.ConversationDao
import asia.ownbangdream.yunoseek.data.local.dao.MessageDao
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MessageDaoTest {

    private lateinit var database: YunoSeekDatabase
    private lateinit var messageDao: MessageDao
    private lateinit var conversationDao: ConversationDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            YunoSeekDatabase::class.java
        ).allowMainThreadQueries().build()
        messageDao = database.messageDao()
        conversationDao = database.conversationDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun seedConversation(id: String = "conv-1") = ConversationEntity(
        id = id,
        title = "Test",
        profileKey = "yuno",
        createdAt = Instant.ofEpochMilli(0L),
        updatedAt = Instant.ofEpochMilli(0L),
        pinned = false,
        archivedAt = null,
        lastMessagePreview = null,
        tokenCount = 0L
    )

    private fun sampleMessage(
        id: String = "msg-1",
        conversationId: String = "conv-1",
        role: MessageRole = MessageRole.USER,
        content: String = "Hello",
        createdAt: Instant = Instant.ofEpochMilli(1000L),
        isStreaming: Boolean = false
    ): MessageEntity = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role,
        content = content,
        reasoning = null,
        createdAt = createdAt,
        isStreaming = isStreaming,
        searchResults = null
    )

    @Test
    fun `upsert and getById returns the message`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        val msg = sampleMessage()
        messageDao.upsert(msg)

        val result = messageDao.getById("msg-1")
        assertThat(result).isEqualTo(msg)
    }

    @Test
    fun `observeByConversation returns messages ordered by createdAt asc`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        val m1 = sampleMessage(id = "m1", createdAt = Instant.ofEpochMilli(3000L))
        val m2 = sampleMessage(id = "m2", createdAt = Instant.ofEpochMilli(1000L))
        val m3 = sampleMessage(id = "m3", createdAt = Instant.ofEpochMilli(2000L))
        messageDao.upsert(m1)
        messageDao.upsert(m2)
        messageDao.upsert(m3)

        val results = messageDao.observeByConversation("conv-1").first()
        assertThat(results.map { it.id }).containsExactly("m2", "m3", "m1")
    }

    @Test
    fun `updateStreaming updates the isStreaming flag`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        messageDao.upsert(sampleMessage(id = "m1", isStreaming = true))
        messageDao.updateStreaming("m1", false)

        val result = messageDao.getById("m1")
        assertThat(result?.isStreaming).isFalse()
    }

    @Test
    fun `delete removes the message`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        val msg = sampleMessage(id = "m1")
        messageDao.upsert(msg)
        messageDao.delete(msg)

        val result = messageDao.getById("m1")
        assertThat(result).isNull()
    }

    @Test
    fun `deleting a conversation cascades to its messages`(): Unit = runTest {
        conversationDao.upsert(seedConversation(id = "conv-1"))
        messageDao.upsert(sampleMessage(id = "m1", conversationId = "conv-1"))
        messageDao.upsert(sampleMessage(id = "m2", conversationId = "conv-1"))

        conversationDao.deleteById("conv-1")

        assertThat(messageDao.getById("m1")).isNull()
        assertThat(messageDao.getById("m2")).isNull()
    }

    @Test
    fun `getByConversation returns all messages for the conversation`(): Unit = runTest {
        conversationDao.upsert(seedConversation(id = "conv-1"))
        conversationDao.upsert(seedConversation(id = "conv-2"))
        messageDao.upsert(sampleMessage(id = "m1", conversationId = "conv-1"))
        messageDao.upsert(sampleMessage(id = "m2", conversationId = "conv-1"))
        messageDao.upsert(sampleMessage(id = "m3", conversationId = "conv-2"))

        val results = messageDao.getByConversation("conv-1")
        assertThat(results).hasSize(2)
        assertThat(results.map { it.id }).containsExactlyInAnyOrder("m1", "m2")
    }
}
