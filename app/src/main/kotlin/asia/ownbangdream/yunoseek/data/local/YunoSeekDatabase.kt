package asia.ownbangdream.yunoseek.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import asia.ownbangdream.yunoseek.data.local.converter.RoomConverters
import asia.ownbangdream.yunoseek.data.local.dao.AttachmentDao
import asia.ownbangdream.yunoseek.data.local.dao.ConversationDao
import asia.ownbangdream.yunoseek.data.local.dao.MessageDao
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity

/**
 * YunoSeek Room Database（spec 5.1）。
 */
@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        AttachmentEntity::class
    ],
    version = 1,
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
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
