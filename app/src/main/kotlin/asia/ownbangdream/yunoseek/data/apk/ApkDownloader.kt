// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/apk/ApkDownloader.kt
package asia.ownbangdream.yunoseek.data.apk

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.buffer
import okio.sink
import java.io.File

/**
 * APK 下载状态。
 */
data class DownloadState(
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val error: String? = null,
    val completed: Boolean = false
)

/**
 * APK 下载器（spec Phase 5.4）。
 *
 * 使用 [OkHttpClient] 下载 APK 至 `externalCacheDir/yunoseek-update.apk`，
 * 通过 [StateFlow] 暴露下载进度，完成后通过 [getApkUri] 提供 FileProvider 可分享的 content Uri。
 */
class ApkDownloader(
    private val context: Context,
    private val client: OkHttpClient
) {
    private val _state = MutableStateFlow(DownloadState())
    val state: StateFlow<DownloadState> = _state.asStateFlow()

    suspend fun download(url: String) = withContext(Dispatchers.IO) {
        _state.value = DownloadState()
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    _state.value = _state.value.copy(error = "HTTP ${response.code}")
                    return@use
                }
                val body = response.body ?: run {
                    _state.value = _state.value.copy(error = "Empty body")
                    return@use
                }
                val contentLength = body.contentLength()
                val totalBytes = if (contentLength > 0) contentLength else 0L
                val apkFile = File(context.externalCacheDir, "yunoseek-update.apk")
                apkFile.parentFile?.mkdirs()
                apkFile.outputStream().use { output ->
                    val source = body.source()
                    val sink = output.sink().buffer()
                    val buffer = okio.Buffer()
                    var downloaded = 0L
                    while (!source.exhausted()) {
                        val read = source.read(buffer, 8192)
                        if (read == -1L) break
                        sink.write(buffer, read)
                        sink.flush()
                        downloaded += read
                        _state.value = DownloadState(
                            progress = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0f,
                            downloadedBytes = downloaded,
                            totalBytes = totalBytes
                        )
                    }
                    sink.flush()
                }
                _state.value = _state.value.copy(completed = true)
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(error = e.localizedMessage ?: e.toString())
        }
    }

    fun getApkUri(): Uri {
        val apkFile = File(context.externalCacheDir, "yunoseek-update.apk")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.apk.fileprovider",
            apkFile
        )
    }
}
