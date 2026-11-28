package asia.ownbangdream.yunoseek.data.attachment

import android.content.Context
import android.util.Base64
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import java.io.File
import java.time.Instant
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
class AttachmentStorageMigratorTest {

    private lateinit var context: Context
    private lateinit var database: YunoSeekDatabase
    private lateinit var fileStore: AttachmentFileStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, YunoSeekDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fileStore = AttachmentFileStore(context)
    }

    @After
    fun tearDown() {
        database.close()
        File(context.filesDir, "attachments").deleteRecursively()
    }

    @Test
    fun `migrates legacy base64 attachments into filesDir and is idempotent`() = runTest {
        val rawBytes = "hello-png-payload".toByteArray()
        val encoded = Base64.encodeToString(rawBytes, Base64.NO_WRAP)

        database.conversationDao().upsert(
            ConversationEntity(
                id = "c1",
                title = "T",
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
                id = "m1",
                conversationId = "c1",
                role = MessageRole.USER,
                content = "img",
                reasoning = null,
                createdAt = Instant.EPOCH,
                isStreaming = false,
                searchResults = null
            )
        )
        database.attachmentDao().insert(
            AttachmentEntity(
                id = "att-legacy",
                messageId = "m1",
                type = AttachmentType.IMAGE,
                base64String = encoded,
                fileName = "legacy.png",
                mimeType = "image/png",
                sizeBytes = rawBytes.size.toLong(),
                localPath = null
            )
        )

        val migrator = AttachmentStorageMigrator(database.attachmentDao(), fileStore)
        migrator.migrateIfNeeded()

        val migrated = database.attachmentDao().getByMessage("m1").single()
        assertThat(migrated.localPath).isNotNull()
        assertThat(migrated.base64String).isEmpty()
        val storedFile = fileStore.resolveFile(migrated.localPath)
        assertThat(storedFile).isNotNull()
        assertThat(storedFile!!.readBytes()).isEqualTo(rawBytes)

        // Second run must be a no-op and preserve the migrated file.
        migrator.migrateIfNeeded()
        assertThat(storedFile.exists()).isTrue()
    }
}
