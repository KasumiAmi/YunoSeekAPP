// app/src/main/kotlin/asia/ownbangdream/yunoseek/di/DatabaseModule.kt
package asia.ownbangdream.yunoseek.di

import android.content.Context
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.local.dao.AttachmentDao
import asia.ownbangdream.yunoseek.data.local.dao.ConversationDao
import asia.ownbangdream.yunoseek.data.local.dao.MessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Room Database Hilt 模块。
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): YunoSeekDatabase {
        return YunoSeekDatabase.getInstance(context)
    }

    @Provides
    fun provideConversationDao(database: YunoSeekDatabase): ConversationDao =
        database.conversationDao()

    @Provides
    fun provideMessageDao(database: YunoSeekDatabase): MessageDao =
        database.messageDao()

    @Provides
    fun provideAttachmentDao(database: YunoSeekDatabase): AttachmentDao =
        database.attachmentDao()
}
