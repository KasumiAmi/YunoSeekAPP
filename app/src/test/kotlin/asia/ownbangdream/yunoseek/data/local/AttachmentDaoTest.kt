// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/local/AttachmentDaoTest.kt
package asia.ownbangdream.yunoseek.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.local.dao.AttachmentDao
import asia.ownbangdream.yunoseek.data.local.dao.ConversationDao
import asia.ownbangdream.yunoseek.data.local.dao.MessageDao
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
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
class AttachmentDaoTest {

    private lateinit var database: YunoSeekDatabase
    private lateinit var attachmentDao: AttachmentDao
    private lateinit var messageDao: MessageDao
    private lateinit var conversationDao: ConversationDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            YunoSeekDatabase::class.java
        ).allowMainThreadQueries().build()
        attachmentDao = database.attachmentDao()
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

    private fun seedMessage(id: String = "msg-1", conversationId: String = "conv-1") =
        MessageEntity(
            id = id,
            conversationId = conversationId,
            role = MessageRole.USER,
            content = "Hello",
            reasoning = null,
            createdAt = Instant.ofEpochMilli(0L),
            isStreaming = false,
            searchResults = null
        )

    private fun sampleAttachment(
        id: String = "att-1",
        messageId: String = "msg-1",
        type: AttachmentType = AttachmentType.IMAGE,
        base64String: String = "base64data",
        fileName: String? = "image.png",
        mimeType: String = "image/png",
        sizeBytes: Long = 1024L
    ): AttachmentEntity = AttachmentEntity(
        id = id,
        messageId = messageId,
        type = type,
        base64String = base64String,
        fileName = fileName,
        mimeType = mimeType,
        sizeBytes = sizeBytes
    )

    @Test
    fun `insert and getByMessage returns the attachment`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        messageDao.upsert(seedMessage())
        val att = sampleAttachment()
        attachmentDao.insert(att)

        val results = attachmentDao.getByMessage("msg-1")
        assertThat(results).hasSize(1)
        assertThat(results.first()).isEqualTo(att)
    }

    @Test
    fun `observeByMessage emits inserted attachments`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        messageDao.upsert(seedMessage())
        attachmentDao.insert(sampleAttachment(id = "a1"))
        attachmentDao.insert(sampleAttachment(id = "a2"))

        val results = attachmentDao.observeByMessage("msg-1").first()
        assertThat(results).hasSize(2)
        assertThat(results.map { it.id }).containsExactlyInAnyOrder("a1", "a2")
    }

    @Test
    fun `deleteByMessage removes all attachments for the message`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        messageDao.upsert(seedMessage())
        attachmentDao.insert(sampleAttachment(id = "a1"))
        attachmentDao.insert(sampleAttachment(id = "a2"))

        attachmentDao.deleteByMessage("msg-1")

        val results = attachmentDao.getByMessage("msg-1")
        assertThat(results).isEmpty()
    }

    @Test
    fun `deleting a message cascades to its attachments`(): Unit = runTest {
        conversationDao.upsert(seedConversation())
        val msg = seedMessage()
        messageDao.upsert(msg)
        attachmentDao.insert(sampleAttachment(id = "a1"))
        attachmentDao.insert(sampleAttachment(id = "a2"))

        messageDao.delete(msg)

        val results = attachmentDao.getByMessage("msg-1")
        assertThat(results).isEmpty()
    }
}
