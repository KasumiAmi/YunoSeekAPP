package asia.ownbangdream.yunoseek.data.apk

import android.content.Intent
import android.net.Uri

internal const val APK_MIME_TYPE = "application/vnd.android.package-archive"

internal fun createApkInstallIntent(uri: Uri): Intent = Intent(Intent.ACTION_VIEW).apply {
    setDataAndType(uri, APK_MIME_TYPE)
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    addFlags(Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
