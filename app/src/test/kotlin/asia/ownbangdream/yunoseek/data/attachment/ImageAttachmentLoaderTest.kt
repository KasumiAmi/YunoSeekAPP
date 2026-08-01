package asia.ownbangdream.yunoseek.data.attachment

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImageAttachmentLoaderTest {

    @Test
    fun `bitmap loader scales the longest edge and returns decodable jpeg`() {
        val bitmap = Bitmap.createBitmap(4096, 1024, Bitmap.Config.ARGB_8888)

        val draft = ImageAttachmentLoader.fromBitmap(bitmap, fileName = "camera.jpg")

        assertThat(draft).isNotNull
        assertThat(draft!!.type.name).isEqualTo("IMAGE")
        assertThat(draft.fileName).isEqualTo("camera.jpg")
        assertThat(draft.mimeType).isEqualTo("image/jpeg")
        assertThat(draft.sizeBytes).isGreaterThan(0L)

        val bytes = Base64.decode(draft.base64String, Base64.DEFAULT)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertThat(decoded).isNotNull
        assertThat(maxOf(decoded.width, decoded.height))
            .isLessThanOrEqualTo(ImageAttachmentLoader.MAX_IMAGE_DIMENSION)

        bitmap.recycle()
        decoded.recycle()
    }

    @Test
    fun `uri loader returns null when the provider cannot be opened`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val draft = ImageAttachmentLoader.fromUri(
            context,
            Uri.parse("file:///definitely-not-present/image.jpg")
        )

        assertThat(draft).isNull()
    }
}
