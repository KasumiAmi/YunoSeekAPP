package asia.ownbangdream.yunoseek.data.apk

import android.content.Intent
import android.net.Uri
import org.assertj.core.api.Assertions.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ApkInstallerTest {

    @Test
    fun `install intent grants the package installer read access to the APK`() {
        val uri = Uri.parse("content://asia.ownbangdream.yunoseek.apk.fileprovider/apk_updates/update.apk")

        val intent = createApkInstallIntent(uri)

        assertThat(intent.action).isEqualTo(Intent.ACTION_VIEW)
        assertThat(intent.data).isEqualTo(uri)
        assertThat(intent.type).isEqualTo(APK_MIME_TYPE)
        assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .isEqualTo(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertThat(intent.flags and Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
            .isEqualTo(Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
    }
}
