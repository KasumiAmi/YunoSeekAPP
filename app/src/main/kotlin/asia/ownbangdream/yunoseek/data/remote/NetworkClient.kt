// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/NetworkClient.kt
package asia.ownbangdream.yunoseek.data.remote

import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.concurrent.TimeUnit
import okhttp3.Interceptor
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * 网络客户端工厂（spec 6.3）。
 *
 * - `createApiClient`：Retrofit + kotlinx.serialization 转换器
 * - `createSseClient`：SSE 流式读取（connect 10s / read 30s / write 15s）
 * - `createShortTimeoutClient`：模型健康检查等短超时（connect 5s / read 8s / write 5s）
 */
object NetworkClient {

    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val loggingInterceptor: HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

    private class AuthSessionInterceptor(
        private val repository: AuthSessionRepository
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
            val token = runBlocking(Dispatchers.IO) {
                repository.session.first()?.accessToken?.trim()?.takeIf { it.isNotEmpty() }
            }
            val request = if (token == null) {
                chain.request()
            } else {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            }
            return chain.proceed(request)
        }
    }

    private fun authenticatedClient(
        client: OkHttpClient,
        repository: AuthSessionRepository?
    ): OkHttpClient = repository?.let {
        client.newBuilder()
            .addInterceptor(AuthSessionInterceptor(it))
            .build()
    } ?: client

    /**
     * 创建 SSE 长连接 OkHttpClient（connect 10s / read 30s / write 15s）。
     */
    fun createSseClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    /**
     * 创建短超时 OkHttpClient（connect 5s / read 8s / write 5s），
     * 用于 model-health 等快速请求。
     */
    fun createShortTimeoutClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    /**
     * 创建 YunoSeekApi 实例。
     *
     * @param baseUrl 服务端 base URL（必须以 `/` 结尾）
     * @param client 自定义 OkHttpClient（默认使用 SSE 客户端，常规请求也复用）
     */
    fun createApiClient(
        baseUrl: String,
        client: OkHttpClient = createSseClient(),
        authSessionRepository: AuthSessionRepository? = null
    ): YunoSeekApi {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(authenticatedClient(client, authSessionRepository))
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(YunoSeekApi::class.java)
    }

    fun <T> createJsonApiClient(
        baseUrl: String,
        service: Class<T>,
        client: OkHttpClient = createShortTimeoutClient(),
        authSessionRepository: AuthSessionRepository? = null
    ): T {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(authenticatedClient(client, authSessionRepository))
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(service)
    }
}
