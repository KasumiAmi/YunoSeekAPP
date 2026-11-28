package asia.ownbangdream.yunoseek.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.AuthHandoffClaimRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthHandoffClaimResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthSnapshotRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthSnapshotResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffConversationDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffDeletionDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffMessageDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPayloadDto
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import org.assertj.core.api.Assertions.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncRepositoryTest {

    private lateinit var database: YunoSeekDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var syncRepository: SyncRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, YunoSeekDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settings = SettingsRepository(context, "sync_repo_test_${System.nanoTime()}")
        syncRepository = SyncRepository(
            database = database,
            settings = settings,
            api = mock<YunoSeekApi>()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `diff merge updates changed conversations, preserves local-only, and filters message tombstones`() =
        runTest {
            val localOnly = ConversationEntity(
                id = "conv-local-only",
                title = "Local Only",
                profileKey = "yuno",
                createdAt = Instant.ofEpochMilli(1000L),
                updatedAt = Instant.ofEpochMilli(2000L),
                pinned = false,
                archivedAt = null,
                lastMessagePreview = "stay",
                tokenCount = 1L
            )
            val shared = ConversationEntity(
                id = "conv-shared",
                title = "Old Title",
                profileKey = "yuno",
                createdAt = Instant.ofEpochMilli(1000L),
                updatedAt = Instant.ofEpochMilli(2000L),
                pinned = false,
                archivedAt = null,
                lastMessagePreview = null,
                tokenCount = 0L
            )
            database.conversationDao().upsert(localOnly)
            database.conversationDao().upsert(shared)
            database.messageDao().upsert(
                MessageEntity(
                    id = "m-dead",
                    conversationId = "conv-shared",
                    role = MessageRole.USER,
                    content = "deleted",
                    reasoning = null,
                    createdAt = Instant.ofEpochMilli(1500L),
                    isStreaming = false,
                    searchResults = null
                )
            )

            val favJson = JsonArray(listOf(JsonPrimitive("card-1")))
            val remote = HandoffPayloadDto(
                conversations = listOf(
                    HandoffConversationDto(
                        id = "conv-shared",
                        title = "Updated Title",
                        profileKey = "yuno",
                        createdAt = 1000L,
                        updatedAt = 3000L,
                        messages = listOf(
                            HandoffMessageDto(id = "m-dead", role = "user", content = "deleted", createdAt = 1500L),
                            HandoffMessageDto(id = "m-live", role = "assistant", content = "kept", createdAt = 2500L)
                        )
                    )
                ),
                messageTombstones = listOf(HandoffDeletionDto(id = "m-dead", deletedAt = 2600L)),
                cardFavorites = favJson,
                cardFavoritesUpdatedAt = 5000L
            )

            syncRepository.applyHandoffPayload(remote)

            assertThat(database.conversationDao().getById("conv-local-only")).isNotNull()
            assertThat(database.conversationDao().getById("conv-shared")?.title).isEqualTo("Updated Title")
            assertThat(database.messageDao().getByConversation("conv-shared").map { it.id })
                .containsExactly("m-live")
            val savedSettings = settings.settingsFlow.first()
            assertThat(savedSettings.handoffMessageTombstones).containsKey("m-dead")
            assertThat(savedSettings.handoffCardFavoritesJson).isEqualTo("""["card-1"]""")
            assertThat(savedSettings.handoffCardFavoritesUpdatedAt).isEqualTo(5000L)
        }

    @Test
    fun `claimHandoff calls auth api, persists returned token, and merges snapshot`() = runTest {
        val authApi: AuthApi = mock()
        val claimedPayload = HandoffPayloadDto(
            conversations = listOf(
                HandoffConversationDto(
                    id = "conv-claimed",
                    title = "Claimed",
                    profileKey = "ritsu",
                    createdAt = 1000L,
                    updatedAt = 4000L
                )
            )
        )
        val snapshotObj = HandoffPayloadDto.json.encodeToJsonElement(claimedPayload).jsonObject
        whenever(authApi.claimHandoff(AuthHandoffClaimRequestDto("OLD-CODE"))).thenReturn(
            AuthHandoffClaimResponseDto(token = "NEW-CODE", snapshot = snapshotObj)
        )
        whenever(authApi.syncAccountSnapshot(any<AuthSnapshotRequestDto>())).thenReturn(
            AuthSnapshotResponseDto(snapshot = snapshotObj)
        )

        val result = syncRepository.claimHandoff(authApi, " OLD-CODE ")

        assertThat(result).isEqualTo("NEW-CODE")
        verify(authApi).claimHandoff(AuthHandoffClaimRequestDto("OLD-CODE"))
        verify(authApi).syncAccountSnapshot(any())
        assertThat(settings.settingsFlow.first().handoffToken).isEqualTo("NEW-CODE")
        assertThat(database.conversationDao().getById("conv-claimed")?.title).isEqualTo("Claimed")
    }
}
