// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/apk/ApkDownloader.kt
package asia.ownbangdream.yunoseek.data.apk

import android.content.Context
import android.net.Uri
import android.os.Build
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
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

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

    fun reportError(message: String) {
        _state.value = _state.value.copy(error = message, completed = false)
    }

    suspend fun download(url: String, expectedVersionCode: Int) = withContext(Dispatchers.IO) {
        _state.value = DownloadState()
        val updateDirectory = context.externalCacheDir ?: context.cacheDir
        val apkFile = File(updateDirectory, "yunoseek-update.apk")
        val temporaryFile = File(updateDirectory, "yunoseek-update.apk.part")
        temporaryFile.delete()
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    _state.value = _state.value.copy(error = "HTTP ${response.code}")
                    return@withContext
                }
                val body = response.body ?: run {
                    _state.value = _state.value.copy(error = "Empty body")
                    return@withContext
                }
                val contentLength = body.contentLength()
                val totalBytes = if (contentLength > 0) contentLength else 0L
                updateDirectory.mkdirs()
                temporaryFile.outputStream().use { output ->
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

                val metadata = inspectApkArtifact(context, temporaryFile)
                val expectation = ApkArtifactExpectation(
                    packageName = context.packageName,
                    versionCode = expectedVersionCode.toLong(),
                    supportedAbis = Build.SUPPORTED_ABIS.toSet()
                )
                val validationError = validateApkArtifact(metadata, expectation)
                if (validationError != null) {
                    temporaryFile.delete()
                    _state.value = _state.value.copy(error = validationError)
                    return@withContext
                }

                try {
                    Files.move(
                        temporaryFile.toPath(),
                        apkFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(
                        temporaryFile.toPath(),
                        apkFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                    )
                }
                _state.value = _state.value.copy(completed = true)
            }
        } catch (e: Exception) {
            temporaryFile.delete()
            _state.value = _state.value.copy(error = e.localizedMessage ?: e.toString())
        }
    }

    fun getApkUri(): Uri {
        val updateDirectory = context.externalCacheDir ?: context.cacheDir
        val apkFile = File(updateDirectory, "yunoseek-update.apk")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.apk.fileprovider",
            apkFile
        )
    }
}
