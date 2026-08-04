package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import asia.ownbangdream.yunoseek.i18n.t

enum class UpdateCheckStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    FAILED
}

@Composable
fun UpdateCheckStatusDialog(
    status: UpdateCheckStatus,
    onDismiss: () -> Unit,
    onRetry: () -> Unit
) {
    if (status != UpdateCheckStatus.UP_TO_DATE && status != UpdateCheckStatus.FAILED) return

    val failed = status == UpdateCheckStatus.FAILED
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t(if (failed) "checkFailed" else "upToDate")) },
        text = { Text(t(if (failed) "tryAgainLater" else "upToDateMessage")) },
        confirmButton = {
            TextButton(onClick = if (failed) onRetry else onDismiss) {
                Text(t(if (failed) "retry" else "ok"))
            }
        },
        dismissButton = {
            if (failed) {
                TextButton(onClick = onDismiss) { Text(t("close")) }
            }
        }
    )
}
