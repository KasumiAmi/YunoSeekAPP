// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/NetworkClient.kt
package asia.ownbangdream.yunoseek.data.remote

import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Network client factory with non-blocking session auth and per-endpoint timeout profiles.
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
            val token = repository.currentAccessToken()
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

    /**
     * Align OkHttp timeouts per endpoint with server.js behavior:
     * - `/api/chat`: 240s read timeout (deep reasoning + primary/fallback failover)
     * - `/api/model-health`, `/api/connection-ping`: 8s read timeout
     */
    private class EndpointTimeoutInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
            val request = chain.request()
            val path = request.url.encodedPath
            val adjusted = when {
                path.endsWith("/api/chat") -> chain
                    .withConnectTimeout(15, TimeUnit.SECONDS)
                    .withReadTimeout(240, TimeUnit.SECONDS)
                    .withWriteTimeout(30, TimeUnit.SECONDS)
                path.endsWith("/api/model-health") || path.endsWith("/api/connection-ping") -> chain
                    .withConnectTimeout(5, TimeUnit.SECONDS)
                    .withReadTimeout(8, TimeUnit.SECONDS)
                    .withWriteTimeout(5, TimeUnit.SECONDS)
                else -> chain
            }
            return adjusted.proceed(request)
        }
    }

    private fun authenticatedClient(
        client: OkHttpClient,
        repository: AuthSessionRepository?
    ): OkHttpClient {
        val builder = client.newBuilder().addInterceptor(EndpointTimeoutInterceptor())
        if (repository != null) {
            builder.addInterceptor(AuthSessionInterceptor(repository))
        }
        return builder.build()
    }

    fun createDefaultClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    fun createSseClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    fun createShortTimeoutClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    fun createDownloadClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(0, TimeUnit.SECONDS)
        .build()

    fun createApiClient(
        baseUrl: String,
        client: OkHttpClient = createDefaultClient(),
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
        client: OkHttpClient = createDefaultClient(),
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
