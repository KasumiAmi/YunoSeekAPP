// app/src/test/kotlin/asia/ownbangdream/yunoseek/data/local/ConversationDaoTest.kt
package asia.ownbangdream.yunoseek.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import asia.ownbangdream.yunoseek.data.local.dao.ConversationDao
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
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
class ConversationDaoTest {

    private lateinit var database: YunoSeekDatabase
    private lateinit var dao: ConversationDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            YunoSeekDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.conversationDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun sampleConversation(
        id: String = "conv-1",
        title: String = "Test Conversation",
        profileKey: String = "yuno",
        pinned: Boolean = false,
        archivedAt: Instant? = null,
        updatedAt: Instant = Instant.ofEpochMilli(1000L)
    ): ConversationEntity = ConversationEntity(
        id = id,
        title = title,
        profileKey = profileKey,
        createdAt = Instant.ofEpochMilli(500L),
        updatedAt = updatedAt,
        pinned = pinned,
        archivedAt = archivedAt,
        lastMessagePreview = "preview",
        tokenCount = 100L
    )

    @Test
    fun `upsert and getById returns the conversation`(): Unit = runTest {
        val conv = sampleConversation()
        dao.upsert(conv)

        val result = dao.getById("conv-1")
        assertThat(result).isEqualTo(conv)
    }

    @Test
    fun `observeActive returns only non-archived conversations ordered by pinned then updatedAt`(): Unit = runTest {
        val activePinned = sampleConversation(
            id = "pinned",
            pinned = true,
            updatedAt = Instant.ofEpochMilli(2000L)
        )
        val activeRecent = sampleConversation(
            id = "recent",
            pinned = false,
            updatedAt = Instant.ofEpochMilli(3000L)
        )
        val archived = sampleConversation(
            id = "archived",
            archivedAt = Instant.ofEpochMilli(4000L)
        )
        dao.upsert(activePinned)
        dao.upsert(activeRecent)
        dao.upsert(archived)

        val active = dao.observeActive().first()
        assertThat(active).hasSize(2)
        assertThat(active.map { it.id }).containsExactly("pinned", "recent")
    }

    @Test
    fun `observeArchived returns only archived conversations ordered by archivedAt desc`(): Unit = runTest {
        val archived1 = sampleConversation(
            id = "a1",
            archivedAt = Instant.ofEpochMilli(1000L)
        )
        val archived2 = sampleConversation(
            id = "a2",
            archivedAt = Instant.ofEpochMilli(3000L)
        )
        val active = sampleConversation(id = "active", archivedAt = null)
        dao.upsert(archived1)
        dao.upsert(archived2)
        dao.upsert(active)

        val archived = dao.observeArchived().first()
        assertThat(archived).hasSize(2)
        assertThat(archived.map { it.id }).containsExactly("a2", "a1")
    }

    @Test
    fun `search returns conversations whose title contains query`(): Unit = runTest {
        dao.upsert(sampleConversation(id = "c1", title = "Kotlin Compose"))
        dao.upsert(sampleConversation(id = "c2", title = "React Native"))
        dao.upsert(sampleConversation(id = "c3", title = "Kotlin Multiplatform"))

        val results = dao.search("%Kotlin%").first()
        assertThat(results.map { it.id }).containsExactlyInAnyOrder("c1", "c3")
    }

    @Test
    fun `setPinned updates the pinned flag`(): Unit = runTest {
        dao.upsert(sampleConversation(id = "c1", pinned = false))
        dao.setPinned("c1", true)

        val result = dao.getById("c1")
        assertThat(result?.pinned).isTrue()
    }

    @Test
    fun `setArchived sets archivedAt timestamp`(): Unit = runTest {
        dao.upsert(sampleConversation(id = "c1", archivedAt = null))
        val ts = Instant.ofEpochMilli(9000L)
        dao.setArchived("c1", ts)

        val result = dao.getById("c1")
        assertThat(result?.archivedAt).isEqualTo(ts)
    }

    @Test
    fun `setArchived with null unarchives the conversation`(): Unit = runTest {
        dao.upsert(sampleConversation(id = "c1", archivedAt = Instant.ofEpochMilli(1000L)))
        dao.setArchived("c1", null)

        val result = dao.getById("c1")
        assertThat(result?.archivedAt).isNull()
    }

    @Test
    fun `deleteById removes the conversation`(): Unit = runTest {
        dao.upsert(sampleConversation(id = "c1"))
        dao.deleteById("c1")

        val result = dao.getById("c1")
        assertThat(result).isNull()
    }
}
