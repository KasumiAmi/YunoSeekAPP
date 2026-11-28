package asia.ownbangdream.yunoseek.ui.screens.chat

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AttachmentImage(
    localPath: String? = null,
    base64String: String = "",
    contentDescription: String?,
    contentScale: ContentScale,
    modifier: Modifier = Modifier
) {
    val file = remember(localPath) {
        localPath?.trim()?.takeIf { it.isNotEmpty() }?.let(::File)?.takeIf { it.exists() && it.isFile }
    }
    if (file != null) {
        val context = LocalContext.current
        val request = remember(file) {
            ImageRequest.Builder(context)
                .data(file)
                .crossfade(true)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        return
    }

    val imageBitmap = produceState<ImageBitmap?>(
        initialValue = null,
        key1 = base64String
    ) {
        value = if (base64String.isBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                decodePreview(base64String)
            }
        }
    }

    val bitmap = imageBitmap.value
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.18f))
        )
    }
}

private fun decodePreview(base64String: String): ImageBitmap? {
    val bytes = runCatching {
        val payload = base64String.substringAfter("base64,", base64String)
        Base64.decode(payload, Base64.DEFAULT)
    }.getOrNull() ?: return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight)
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}

private fun sampleSizeFor(width: Int, height: Int): Int {
    var sampleSize = 1
    while (maxOf(width / sampleSize, height / sampleSize) > 512) {
        sampleSize *= 2
    }
    return sampleSize
}
