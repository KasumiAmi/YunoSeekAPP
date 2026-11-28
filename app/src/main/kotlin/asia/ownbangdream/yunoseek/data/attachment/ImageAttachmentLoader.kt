package asia.ownbangdream.yunoseek.data.attachment

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageAttachmentLoader {
    const val MAX_ATTACHMENTS = 4
    const val MAX_IMAGE_DIMENSION = 1600
    const val MAX_ENCODED_BYTES = 2L * 1024L * 1024L

    suspend fun fromUri(
        context: Context,
        uri: Uri,
        fileStore: AttachmentFileStore? = AttachmentFileStore(context.applicationContext)
    ): AttachmentDraft? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val fileName = resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "image.jpg"

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight)
            }
            val bitmap = resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            } ?: return@withContext null
            try {
                fromBitmapToStore(bitmap, fileName, fileStore)
            } finally {
                bitmap.recycle()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fromBitmapToStore(
        bitmap: Bitmap,
        fileName: String = "camera.jpg",
        fileStore: AttachmentFileStore? = null
    ): AttachmentDraft? {
        if (bitmap.width <= 0 || bitmap.height <= 0) return null
        val bytes = encodeScaledJpeg(bitmap) ?: return null
        val id = UUID.randomUUID().toString()
        val localPath = fileStore?.saveBytes(id, bytes, "image/jpeg")
        return AttachmentDraft(
            id = id,
            type = AttachmentType.IMAGE,
            base64String = if (localPath == null) Base64.encodeToString(bytes, Base64.NO_WRAP) else "",
            fileName = fileName,
            mimeType = "image/jpeg",
            sizeBytes = bytes.size.toLong(),
            localPath = localPath
        )
    }

    fun fromBitmap(bitmap: Bitmap, fileName: String = "camera.jpg"): AttachmentDraft? {
        if (bitmap.width <= 0 || bitmap.height <= 0) return null
        val bytes = encodeScaledJpeg(bitmap) ?: return null
        return AttachmentDraft(
            id = UUID.randomUUID().toString(),
            type = AttachmentType.IMAGE,
            base64String = Base64.encodeToString(bytes, Base64.NO_WRAP),
            fileName = fileName,
            mimeType = "image/jpeg",
            sizeBytes = bytes.size.toLong(),
            localPath = null
        )
    }

    private fun encodeScaledJpeg(bitmap: Bitmap): ByteArray? {
        val longestEdge = maxOf(bitmap.width, bitmap.height)
        val scaled = if (longestEdge > MAX_IMAGE_DIMENSION) {
            val scale = MAX_IMAGE_DIMENSION.toFloat() / longestEdge.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        return try {
            compressToLimit(scaled)
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    private fun compressToLimit(bitmap: Bitmap): ByteArray? {
        val output = ByteArrayOutputStream()
        var quality = 85
        var bytes: ByteArray
        do {
            output.reset()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)) return null
            bytes = output.toByteArray()
            quality -= 10
        } while (bytes.size > MAX_ENCODED_BYTES && quality >= 35)

        return bytes.takeIf { it.size <= MAX_ENCODED_BYTES }
    }

    private fun sampleSizeFor(width: Int, height: Int): Int {
        var sampleSize = 1
        while (maxOf(width / sampleSize, height / sampleSize) > MAX_IMAGE_DIMENSION) {
            sampleSize *= 2
        }
        return sampleSize
    }
}
