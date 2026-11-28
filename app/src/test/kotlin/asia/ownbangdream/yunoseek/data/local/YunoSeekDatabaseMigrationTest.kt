package asia.ownbangdream.yunoseek.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class YunoSeekDatabaseMigrationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `migration metadata matches schema 1 to 2 to 3`() {
        assertThat(YunoSeekDatabase.MIGRATION_1_2.startVersion).isEqualTo(1)
        assertThat(YunoSeekDatabase.MIGRATION_1_2.endVersion).isEqualTo(2)
        assertThat(YunoSeekDatabase.MIGRATION_2_3.startVersion).isEqualTo(2)
        assertThat(YunoSeekDatabase.MIGRATION_2_3.endVersion).isEqualTo(3)
    }

    @Test
    fun `migrating from v1 to v3 preserves existing data and satisfies Room schema`() = runTest {
        val v1SeedingFactory = SupportSQLiteOpenHelper.Factory { config ->
            val delegateCallback = config.callback
            val wrappedCallback = object : SupportSQLiteOpenHelper.Callback(delegateCallback.version) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    delegateCallback.onConfigure(db)
                }

                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS conversations (
                            id TEXT NOT NULL,
                            title TEXT NOT NULL,
                            profile_key TEXT NOT NULL,
                            created_at INTEGER NOT NULL,
                            updated_at INTEGER NOT NULL,
                            pinned INTEGER NOT NULL,
                            archived_at INTEGER,
                            last_message_preview TEXT,
                            token_count INTEGER NOT NULL,
                            PRIMARY KEY(id)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS messages (
                            id TEXT NOT NULL,
                            conversation_id TEXT NOT NULL,
                            role TEXT NOT NULL,
                            content TEXT NOT NULL,
                            reasoning TEXT,
                            created_at INTEGER NOT NULL,
                            is_streaming INTEGER NOT NULL,
                            search_results TEXT,
                            PRIMARY KEY(id),
                            FOREIGN KEY(conversation_id) REFERENCES conversations(id) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_messages_conversation_id ON messages(conversation_id)")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS attachments (
                            id TEXT NOT NULL,
                            message_id TEXT NOT NULL,
                            type TEXT NOT NULL,
                            base64_string TEXT NOT NULL,
                            file_name TEXT,
                            mime_type TEXT NOT NULL,
                            size_bytes INTEGER NOT NULL,
                            PRIMARY KEY(id),
                            FOREIGN KEY(message_id) REFERENCES messages(id) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_attachments_message_id ON attachments(message_id)")
                    db.execSQL(
                        "INSERT INTO conversations(id, title, profile_key, created_at, updated_at, pinned, archived_at, last_message_preview, token_count) " +
                            "VALUES('c1', 'Legacy Chat', 'yuno', 1000, 2000, 0, NULL, 'hello', 5)"
                    )
                    db.execSQL(
                        "INSERT INTO messages(id, conversation_id, role, content, reasoning, created_at, is_streaming, search_results) " +
                            "VALUES('m1', 'c1', 'USER', 'hello', NULL, 1500, 0, NULL)"
                    )
                    db.execSQL(
                        "INSERT INTO attachments(id, message_id, type, base64_string, file_name, mime_type, size_bytes) " +
                            "VALUES('a1', 'm1', 'IMAGE', 'YWJj', 'old.png', 'image/png', 3)"
                    )

                    delegateCallback.onUpgrade(db, 1, delegateCallback.version)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                    delegateCallback.onUpgrade(db, oldVersion, newVersion)
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    delegateCallback.onOpen(db)
                }
            }
            FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(config.context)
                    .name(config.name)
                    .callback(wrappedCallback)
                    .build()
            )
        }

        val roomDb = Room.inMemoryDatabaseBuilder(context, YunoSeekDatabase::class.java)
            .openHelperFactory(v1SeedingFactory)
            .addMigrations(YunoSeekDatabase.MIGRATION_1_2, YunoSeekDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val conv = roomDb.conversationDao().getById("c1")
            val msg = roomDb.messageDao().getById("m1")
            val atts = roomDb.attachmentDao().getByMessage("m1")

            assertThat(conv?.title).isEqualTo("Legacy Chat")
            assertThat(msg?.content).isEqualTo("hello")
            assertThat(msg?.currentVersion).isZero()
            assertThat(msg?.versionCount).isEqualTo(1)
            assertThat(msg?.usageJson).isNull()
            assertThat(atts).hasSize(1)
            assertThat(atts.single().base64String).isEqualTo("YWJj")
            assertThat(atts.single().localPath).isNull()
        } finally {
            roomDb.close()
        }
    }
}
