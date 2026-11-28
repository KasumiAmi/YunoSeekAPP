// app/src/main/kotlin/asia/ownbangdream/yunoseek/di/RepositoryModule.kt
package asia.ownbangdream.yunoseek.di

import asia.ownbangdream.yunoseek.data.attachment.AttachmentFileStore
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.repository.AnnouncementRepository
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import asia.ownbangdream.yunoseek.data.repository.ModelHealthRepository
import asia.ownbangdream.yunoseek.data.repository.SyncRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideChatRepository(
        database: YunoSeekDatabase,
        settings: SettingsRepository,
        api: YunoSeekApi,
        fileStore: AttachmentFileStore
    ): ChatRepository = ChatRepository(database, settings, api, fileStore)

    @Provides
    @Singleton
    fun provideSyncRepository(
        database: YunoSeekDatabase,
        settings: SettingsRepository,
        api: YunoSeekApi,
        fileStore: AttachmentFileStore
    ): SyncRepository = SyncRepository(database, settings, api, fileStore)

    @Provides
    @Singleton
    fun provideModelHealthRepository(
        api: YunoSeekApi
    ): ModelHealthRepository = ModelHealthRepository(api)

    @Provides
    @Singleton
    fun provideAnnouncementRepository(
        api: YunoSeekApi
    ): AnnouncementRepository = AnnouncementRepository(api)
}
