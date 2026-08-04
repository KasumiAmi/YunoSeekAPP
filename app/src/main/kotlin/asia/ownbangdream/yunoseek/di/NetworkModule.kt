// app/src/main/kotlin/asia/ownbangdream/yunoseek/di/NetworkModule.kt
package asia.ownbangdream.yunoseek.di

import android.content.Context
import asia.ownbangdream.yunoseek.data.apk.ApkDownloader
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.remote.NetworkClient
import asia.ownbangdream.yunoseek.data.remote.api.IpInfoApi
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton
import okhttp3.OkHttpClient

/**
 * 标记 SSE 长连接 OkHttpClient。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SseClient

/**
 * 标记短超时 OkHttpClient（用于 model-health 等快速请求）。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ShortClient

/**
 * 标记用于文件下载的 OkHttpClient（无读/写超时，适合大文件下载）。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DownloadClient

/**
 * 网络 + DataStore Hilt 模块。
 *
 * baseUrl 默认值为生产环境地址；可通过 SettingsRepository 自定义 API 配置覆盖（后续 Phase 实现）。
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // 与 main 分支 lib/api.ts 的 API_BASE 对齐
    private const val DEFAULT_BASE_URL = "https://yunoseek.ownbangdream.asia/"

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
    fun provideDownloadClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(0, TimeUnit.SECONDS)
        .build()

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
        @SseClient client: OkHttpClient,
        authSessionRepository: AuthSessionRepository
    ): YunoSeekApi {
        // 当前 Phase 用默认 baseUrl；后续可从 SettingsRepository 读取自定义 API 配置
        return NetworkClient.createApiClient(DEFAULT_BASE_URL, client, authSessionRepository)
    }

    @Provides
    @Singleton
    fun provideAuthApi(
        @SseClient client: OkHttpClient,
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
