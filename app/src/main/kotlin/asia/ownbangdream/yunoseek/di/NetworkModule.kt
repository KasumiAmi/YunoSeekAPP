// app/src/main/kotlin/asia/ownbangdream/yunoseek/di/NetworkModule.kt
package asia.ownbangdream.yunoseek.di

import android.content.Context
import asia.ownbangdream.yunoseek.data.apk.ApkDownloader
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.remote.NetworkClient
import asia.ownbangdream.yunoseek.data.remote.ServiceEndpoint
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.api.IpInfoApi
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SseClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ShortClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DownloadClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val DEFAULT_BASE_URL = ServiceEndpoint.BASE_URL_WITH_SLASH

    @Provides
    @Singleton
    @DefaultClient
    fun provideDefaultClient(): OkHttpClient = NetworkClient.createDefaultClient()

    @Provides
    @Singleton
    @SseClient
    fun provideSseClient(): OkHttpClient = NetworkClient.createSseClient()

    @Provides
    @Singleton
    @ShortClient
    fun provideShortTimeoutClient(): OkHttpClient = NetworkClient.createShortTimeoutClient()

    @Provides
    @Singleton
    @DownloadClient
    fun provideDownloadClient(): OkHttpClient = NetworkClient.createDownloadClient()

    @Provides
    @Singleton
    fun provideSettingsRepository(@ApplicationContext context: Context): SettingsRepository {
        return SettingsRepository(context)
    }

    @Provides
    @Singleton
    fun provideAuthSessionRepository(@ApplicationContext context: Context): AuthSessionRepository {
        return AuthSessionRepository(context)
    }

    @Provides
    @Singleton
    fun provideApi(
        @DefaultClient client: OkHttpClient,
        authSessionRepository: AuthSessionRepository
    ): YunoSeekApi {
        return NetworkClient.createApiClient(DEFAULT_BASE_URL, client, authSessionRepository)
    }

    @Provides
    @Singleton
    fun provideAuthApi(
        @DefaultClient client: OkHttpClient,
        authSessionRepository: AuthSessionRepository
    ): AuthApi = NetworkClient.createJsonApiClient(
        baseUrl = DEFAULT_BASE_URL,
        service = AuthApi::class.java,
        client = client,
        authSessionRepository = authSessionRepository
    )

    @Provides
    @Singleton
    fun provideIpInfoApi(
        @ShortClient client: OkHttpClient
    ): IpInfoApi = NetworkClient.createJsonApiClient(
        baseUrl = "https://api.ip.sb/",
        service = IpInfoApi::class.java,
        client = client
    )

    @Provides
    @Singleton
    fun provideApkUpdateRepository(api: YunoSeekApi): ApkUpdateRepository {
        return ApkUpdateRepository(api)
    }

    @Provides
    @Singleton
    fun provideApkDownloader(
        @ApplicationContext context: Context,
        @DownloadClient client: OkHttpClient
    ): ApkDownloader = ApkDownloader(context, client)
}
