package asia.ownbangdream.yunoseek.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import asia.ownbangdream.yunoseek.data.local.converter.RoomConverters
import asia.ownbangdream.yunoseek.data.local.dao.AttachmentDao
import asia.ownbangdream.yunoseek.data.local.dao.ConversationDao
import asia.ownbangdream.yunoseek.data.local.dao.MessageDao
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageVersionEntity

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        AttachmentEntity::class,
        MessageVersionEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class YunoSeekDatabase : RoomDatabase() {

    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        @Volatile
        private var INSTANCE: YunoSeekDatabase? = null

        fun getInstance(context: Context): YunoSeekDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YunoSeekDatabase::class.java,
                    "yunoseek.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN current_version INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE messages ADD COLUMN version_count INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS message_versions (
                        id TEXT NOT NULL,
                        message_id TEXT NOT NULL,
                        version_index INTEGER NOT NULL,
                        content TEXT NOT NULL,
                        reasoning TEXT,
                        search_results TEXT,
                        PRIMARY KEY(id),
                        FOREIGN KEY(message_id) REFERENCES messages(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_message_versions_message_id_version_index " +
                        "ON message_versions(message_id, version_index)"
                )
            }
        }

        /** Move large attachments to filesDir and persist per-turn usage breakdowns. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE attachments ADD COLUMN local_path TEXT")
                db.execSQL("ALTER TABLE messages ADD COLUMN usage_json TEXT")
                db.execSQL("ALTER TABLE message_versions ADD COLUMN usage_json TEXT")
                db.execSQL("DROP INDEX IF EXISTS index_message_versions_message_id")
            }
        }
    }
}
