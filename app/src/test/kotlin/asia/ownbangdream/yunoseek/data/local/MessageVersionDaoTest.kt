package asia.ownbangdream.yunoseek.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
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
class MessageVersionDaoTest {

    private lateinit var database: YunoSeekDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, YunoSeekDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `new message defaults to one current version`() = runTest {
        database.conversationDao().upsert(
            ConversationEntity(
                id = "conv-1",
                title = "Test",
                profileKey = "yuno",
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
                pinned = false,
                archivedAt = null,
                lastMessagePreview = null,
                tokenCount = 0L
            )
        )
        database.messageDao().upsert(
            MessageEntity(
                id = "assistant-1",
                conversationId = "conv-1",
                role = MessageRole.ASSISTANT,
                content = "answer",
                reasoning = "thinking",
                createdAt = Instant.ofEpochMilli(1_000L),
                isStreaming = false,
                searchResults = null
            )
        )

        val message = database.messageDao().getById("assistant-1")

        assertThat(message?.currentVersion).isEqualTo(0)
        assertThat(message?.versionCount).isEqualTo(1)
    }

    @Test
    fun `version row can be upserted and observed in index order`() = runTest {
        database.conversationDao().upsert(
            ConversationEntity(
                id = "conv-1",
                title = "Test",
                profileKey = "yuno",
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
                pinned = false,
                archivedAt = null,
                lastMessagePreview = null,
                tokenCount = 0L
            )
        )
        database.messageDao().upsert(
            MessageEntity(
                id = "assistant-1",
                conversationId = "conv-1",
                role = MessageRole.ASSISTANT,
                content = "current",
                reasoning = null,
                createdAt = Instant.ofEpochMilli(1_000L),
                isStreaming = false,
                searchResults = null
            )
        )
        database.messageDao().upsertVersion(
            MessageVersionEntity(
                id = "version-1",
                messageId = "assistant-1",
                versionIndex = 1,
                content = "second",
                reasoning = "thought",
                searchResults = "[]"
            )
        )
        database.messageDao().upsertVersion(
            MessageVersionEntity(
                id = "version-0",
                messageId = "assistant-1",
                versionIndex = 0,
                content = "first",
                reasoning = null,
                searchResults = null
            )
        )

        val versions = database.messageDao().observeVersions("assistant-1").first()

        assertThat(versions.map { it.versionIndex }).containsExactly(0, 1)
        assertThat(database.messageDao().getVersion("assistant-1", 1)?.content)
            .isEqualTo("second")
    }
}
