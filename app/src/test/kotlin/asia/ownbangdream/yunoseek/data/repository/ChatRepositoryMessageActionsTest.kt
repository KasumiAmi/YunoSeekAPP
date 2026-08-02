package asia.ownbangdream.yunoseek.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import java.time.Instant
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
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
class ChatRepositoryMessageActionsTest {

    private lateinit var database: YunoSeekDatabase
    private lateinit var repository: ChatRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, YunoSeekDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ChatRepository(
            database = database,
            settings = SettingsRepository(context, "message-actions-${System.nanoTime()}"),
            api = mock<YunoSeekApi>(),
            sseClient = mock<OkHttpClient>()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `starting a new version preserves the current assistant snapshot`() = runTest {
        val conversationId = repository.createConversation("yuno")
        val assistant = message(
            id = "assistant-1",
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = "first answer",
            reasoning = "first reasoning",
            searchResults = "first search"
        )
        database.messageDao().upsert(assistant)

        val nextVersion = repository.startNewMessageVersion(assistant.id)

        assertThat(nextVersion).isEqualTo(1)
        assertThat(database.messageDao().getById(assistant.id)).isEqualTo(
            assistant.copy(
                content = "",
                reasoning = null,
                searchResults = null,
                isStreaming = true,
                currentVersion = 1,
                versionCount = 2
            )
        )
        assertThat(database.messageDao().getVersion(assistant.id, 0)).isEqualTo(
            MessageVersionEntity(
                id = "${assistant.id}-v0",
                messageId = assistant.id,
                versionIndex = 0,
                content = "first answer",
                reasoning = "first reasoning",
                searchResults = "first search"
            )
        )
    }

    @Test
    fun `switching versions saves the active snapshot and restores the target`() = runTest {
        val conversationId = repository.createConversation("yuno")
        val assistant = message(
            id = "assistant-2",
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = "second answer",
            reasoning = "second reasoning",
            searchResults = "second search",
            currentVersion = 1,
            versionCount = 2
        )
        database.messageDao().upsert(assistant)
        database.messageDao().upsertVersion(
            MessageVersionEntity(
                id = "${assistant.id}-v0",
                messageId = assistant.id,
                versionIndex = 0,
                content = "first answer",
                reasoning = "first reasoning",
                searchResults = "first search"
            )
        )

        assertThat(repository.switchMessageVersion(assistant.id, 0)).isTrue()

        assertThat(database.messageDao().getById(assistant.id)).isEqualTo(
            assistant.copy(
                content = "first answer",
                reasoning = "first reasoning",
                searchResults = "first search",
                currentVersion = 0,
                isStreaming = false
            )
        )
        assertThat(database.messageDao().getVersion(assistant.id, 1)).isEqualTo(
            MessageVersionEntity(
                id = "${assistant.id}-v1",
                messageId = assistant.id,
                versionIndex = 1,
                content = "second answer",
                reasoning = "second reasoning",
                searchResults = "second search"
            )
        )
    }

    @Test
    fun `switching to an unavailable version leaves the message unchanged`() = runTest {
        val conversationId = repository.createConversation("yuno")
        val assistant = message(
            id = "assistant-3",
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = "answer"
        )
        database.messageDao().upsert(assistant)

        assertThat(repository.switchMessageVersion(assistant.id, 1)).isFalse()
        assertThat(database.messageDao().getById(assistant.id)).isEqualTo(assistant)
    }

    @Test
    fun `deleting from a user message removes it and all later messages`() = runTest {
        val conversationId = repository.createConversation("yuno")
        val first = message("user-1", conversationId, MessageRole.USER, "keep", createdAt = 1_000L)
        val selected = message("user-2", conversationId, MessageRole.USER, "edit me", createdAt = 2_000L)
        val later = message("assistant-2", conversationId, MessageRole.ASSISTANT, "remove me", createdAt = 3_000L)
        database.messageDao().upsert(first)
        database.messageDao().upsert(selected)
        database.messageDao().upsert(later)
        database.messageDao().upsertVersion(
            MessageVersionEntity(
                id = "${later.id}-v0",
                messageId = later.id,
                versionIndex = 0,
                content = "old",
                reasoning = null,
                searchResults = null
            )
        )
        database.attachmentDao().insert(
            AttachmentEntity(
                id = "attachment-later",
                messageId = later.id,
                type = AttachmentType.IMAGE,
                base64String = "base64",
                fileName = "later.png",
                mimeType = "image/png",
                sizeBytes = 1L
            )
        )

        repository.deleteFromMessage(conversationId, selected.id)

        assertThat(database.messageDao().getByConversation(conversationId).map { it.id })
            .containsExactly(first.id)
        assertThat(database.messageDao().getVersion(later.id, 0)).isNull()
        assertThat(database.attachmentDao().getByMessage(later.id)).isEmpty()
    }

    @Test
    fun `retry history excludes the selected assistant message`() = runTest {
        val conversationId = repository.createConversation("yuno")
        val user = message("user-4", conversationId, MessageRole.USER, "question", createdAt = 1_000L)
        val assistant = message("assistant-4", conversationId, MessageRole.ASSISTANT, "answer", createdAt = 2_000L)
        database.messageDao().upsert(user)
        database.messageDao().upsert(assistant)

        val history = repository.getMessagesForRetry(conversationId, assistant.id)

        assertThat(history.map { it.message.id }).containsExactly(user.id)
    }

    private fun message(
        id: String,
        conversationId: String,
        role: MessageRole,
        content: String,
        reasoning: String? = null,
        searchResults: String? = null,
        createdAt: Long = 1_000L,
        currentVersion: Int = 0,
        versionCount: Int = 1
    ) = MessageEntity(
        id = id,
        conversationId = conversationId,
        role = role,
        content = content,
        reasoning = reasoning,
        createdAt = Instant.ofEpochMilli(createdAt),
        isStreaming = false,
        searchResults = searchResults,
        currentVersion = currentVersion,
        versionCount = versionCount
    )
}
