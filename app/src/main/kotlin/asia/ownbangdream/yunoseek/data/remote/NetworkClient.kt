// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/NetworkClient.kt
package asia.ownbangdream.yunoseek.data.remote

import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import java.util.concurrent.TimeUnit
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
        client: OkHttpClient = createSseClient()
    ): YunoSeekApi {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(YunoSeekApi::class.java)
    }
}
