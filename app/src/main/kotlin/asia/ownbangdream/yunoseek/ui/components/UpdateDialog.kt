package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import asia.ownbangdream.yunoseek.i18n.t

@Composable
fun UpdateDialog(
    latestVersion: String?,
    changelog: String?,
    forceUpdate: Boolean,
    onDownload: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!forceUpdate) onLater() },
        title = { Text(t("newVersionFound")) },
        text = {
            val msg = changelog ?: t("newVersionMessage", mapOf("v" to (latestVersion ?: "")))
            Text(msg)
        },
        confirmButton = { TextButton(onClick = onDownload) { Text(t("downloadNow")) } },
        dismissButton = {
            if (!forceUpdate) {
                TextButton(onClick = onLater) { Text(t("later")) }
            }
        }
    )
}
