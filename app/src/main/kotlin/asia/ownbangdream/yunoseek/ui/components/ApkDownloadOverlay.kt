package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import asia.ownbangdream.yunoseek.data.apk.ApkDownloader
import asia.ownbangdream.yunoseek.i18n.t

@Composable
fun ApkDownloadOverlay(
    downloader: ApkDownloader,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val state by downloader.state.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                state.error != null -> {
                    Text(t("downloadFailed"), color = MaterialTheme.colorScheme.error)
                    Text(state.error!!, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.material3.TextButton(onClick = onDismiss) {
                            Text(t("close"))
                        }
                        androidx.compose.material3.TextButton(onClick = onRetry) {
                            Text(t("retry"))
                        }
                    }
                }
                state.completed -> {
                    Text(t("installing"), style = MaterialTheme.typography.titleMedium)
                    CircularProgressIndicator()
                }
                else -> {
                    Text(t("downloadingUpdate"), style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(progress = { state.progress })
                    val percent = (state.progress * 100).toInt()
                    Text("$percent%", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
