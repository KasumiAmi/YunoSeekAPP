// app/src/main/kotlin/asia/ownbangdream/yunoseek/di/RepositoryModule.kt
package asia.ownbangdream.yunoseek.di

import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.local.YunoSeekDatabase
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.repository.ChatRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient

/**
 * Repository Hilt 模块。
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideChatRepository(
        database: YunoSeekDatabase,
        settings: SettingsRepository,
        api: YunoSeekApi,
        @SseClient sseClient: OkHttpClient
    ): ChatRepository {
        return ChatRepository(database, settings, api, sseClient)
    }
}
