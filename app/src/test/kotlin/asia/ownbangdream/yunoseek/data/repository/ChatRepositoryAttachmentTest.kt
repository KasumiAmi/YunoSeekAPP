package asia.ownbangdream.yunoseek.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import kotlinx.coroutines.flow.first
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
class ChatRepositoryAttachmentTest {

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
            settings = SettingsRepository(context, "attachment-test-settings"),
            api = mock<YunoSeekApi>(),
            sseClient = mock<OkHttpClient>()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `repository persists and observes attachments with their message`() = runTest {
        val conversationId = repository.createConversation("yuno")
        val messageId = repository.createMessage(conversationId, MessageRole.USER, "look")
        val draft = AttachmentDraft(
            id = "attachment-1",
            type = AttachmentType.IMAGE,
            base64String = "YWJj",
            fileName = "photo.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 4L
        )

        repository.insertAttachments(messageId, listOf(draft))

        val snapshot = repository.getMessagesWithAttachments(conversationId)
        assertThat(snapshot).hasSize(1)
        assertThat(snapshot.single().message.content).isEqualTo("look")
        assertThat(snapshot.single().attachments).hasSize(1)
        assertThat(snapshot.single().attachments.single().id).isEqualTo("attachment-1")

        val observed = repository.observeMessagesWithAttachments(conversationId).first()
        assertThat(observed.single().attachments.single().messageId).isEqualTo(messageId)
    }
}
