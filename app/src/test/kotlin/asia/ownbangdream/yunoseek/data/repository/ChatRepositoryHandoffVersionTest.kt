package asia.ownbangdream.yunoseek.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffConversationDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageVersionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPullRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPushRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffSyncResponseDto
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatRepositoryHandoffVersionTest {

    private lateinit var database: YunoSeekDatabase
    private lateinit var api: YunoSeekApi
    private lateinit var chatRepository: ChatRepository
    private lateinit var syncRepository: SyncRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, YunoSeekDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settings = SettingsRepository(context, "handoff-version-${System.nanoTime()}")
        api = mock()
        chatRepository = ChatRepository(database = database, settings = settings, api = api)
        syncRepository = SyncRepository(database = database, settings = settings, api = api)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `push handoff includes persisted assistant versions`() = runTest {
        whenever(api.pushHandoff(any())).thenReturn(HandoffSyncResponseDto())
        val conversationId = chatRepository.createConversation("yuno")
        val assistant = MessageEntity(
            id = "assistant-push",
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = "current",
            reasoning = null,
            createdAt = Instant.ofEpochMilli(1_000L),
            isStreaming = false,
            searchResults = null,
            currentVersion = 1,
            versionCount = 2
        )
        database.messageDao().upsert(assistant)
        database.messageDao().upsertVersion(
            MessageVersionEntity(
                id = "${assistant.id}-v0",
                messageId = assistant.id,
                versionIndex = 0,
                content = "old",
                reasoning = "old reasoning",
                searchResults = null
            )
        )

        syncRepository.pushHandoff("push-token")

        val request = argumentCaptor<HandoffPushRequestDto>()
        verify(api).pushHandoff(request.capture())
        val message = request.firstValue.snapshot.conversations.single().messages.single()
        assertThat(message.currentVersion).isEqualTo(1)
        assertThat(message.versionCount).isEqualTo(2)
        assertThat(message.versions.single().content).isEqualTo("old")
    }

    @Test
    fun `pull handoff restores persisted assistant versions`() = runTest {
        whenever(api.pullHandoff(any<HandoffPullRequestDto>())).thenReturn(
            HandoffSyncResponseDto(
                snapshot = HandoffPayloadDto(
                    conversations = listOf(
                        HandoffConversationDto(
                            id = "conversation-pull",
                            title = "Imported",
                            profileKey = "yuno",
                            createdAt = 1_000L,
                            updatedAt = 2_000L,
                            pinned = false,
                            archivedAt = null,
                            lastMessagePreview = "current",
                            tokenCount = 4L,
                            messages = listOf(
                                HandoffMessageDto(
                                    id = "assistant-pull",
                                    role = "ASSISTANT",
                                    content = "current",
                                    reasoning = null,
                                    createdAt = 1_500L,
                                    isStreaming = false,
                                    searchResults = null,
                                    currentVersion = 1,
                                    versionCount = 2,
                                    versions = listOf(
                                        HandoffMessageVersionDto(
                                            versionIndex = 0,
                                            content = "old",
                                            reasoning = "old reasoning",
                                            searchResults = null
                                        )
                                    )
                                )
                            )
                        )
                    )
                )
            )
        )

        syncRepository.pullHandoff("pull-token")

        assertThat(database.messageDao().getById("assistant-pull")?.currentVersion).isEqualTo(1)
        assertThat(database.messageDao().getVersion("assistant-pull", 0)?.content).isEqualTo("old")
    }
}
