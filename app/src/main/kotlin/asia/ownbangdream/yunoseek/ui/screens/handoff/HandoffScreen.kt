package asia.ownbangdream.yunoseek.ui.screens.handoff

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.OverlayScaffold
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HandoffScreen(
    navController: NavHostController,
    vm: HandoffViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.refreshIp()
    }

    OverlayScaffold(
        title = t("handoff"),
        onBack = { navController.popBackStack() }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(top = padding.calculateTopPadding())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            state.token?.takeIf { it.isNotBlank() }?.let { token ->
                Text(t("currentHandoff"), style = MaterialTheme.typography.labelLarge)
                Text(
                    text = token,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val qr = remember(token) { generateQrBitmap(token, 400) }
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "QR",
                    modifier = Modifier
                        .size(200.dp)
                        .align(Alignment.CenterHorizontally)
                )
                HandoffInfoRow(
                    label = t("handoffLocalUsage"),
                    value = formatHandoffCount(state.localTokenUsage.totalTokens)
                )
                HandoffInfoRow(
                    label = t("ipAttribution"),
                    value = state.ipInfo.attribution?.let { attribution ->
                        listOf(attribution.ip, attribution.location)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                    } ?: t("ipInfoUnavailable")
                )
                Text(
                    text = t("ipInfoPrivacy"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.ipInfo.error) {
                    Text(
                        text = t("ipInfoUnavailable"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = vm::push,
                        modifier = Modifier.weight(1f),
                        enabled = state.pushResult != HandoffPushResult.LOADING
                    ) { Text(t("handoffSync")) }
                    Button(
                        onClick = vm::pull,
                        modifier = Modifier.weight(1f),
                        enabled = state.pullResult != HandoffPushResult.LOADING
                    ) { Text(t("handoffRestore")) }
                }
                HandoffActionResult(state.pushResult, t("syncedToCloud"))
                HandoffActionResult(state.pullResult, t("restoreSuccess"))
            } ?: run {
                Text(t("noHandoffToken"), style = MaterialTheme.typography.bodyLarge)
                Button(
                    onClick = vm::createHandoff,
                    enabled = state.pushResult != HandoffPushResult.LOADING
                ) { Text(t("createHandoff")) }
                HandoffActionResult(state.pushResult, t("syncedToCloud"))
            }

            Spacer(Modifier.height(4.dp))
            Text(t("restoreFromHandoff"), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = state.restoreInput,
                onValueChange = vm::setRestoreInput,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(t("handoffPlaceholder")) }
            )
            Button(
                onClick = { vm.restoreFromToken() },
                enabled = state.restoreInput.isNotBlank() &&
                    state.restoreResult != HandoffPushResult.LOADING,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(t("restoreFromHandoff"))
            }
            when (val result = state.restoreResult) {
                HandoffPushResult.SUCCESS -> Text(
                    t("restoreSuccess"),
                    color = MaterialTheme.colorScheme.primary
                )
                is HandoffPushResult.Error -> Text(
                    result.message,
                    color = MaterialTheme.colorScheme.error
                )
                HandoffPushResult.LOADING -> Text(t("syncing"))
                HandoffPushResult.IDLE -> Unit
            }
        }
    }
}

@Composable
private fun HandoffInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.35f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(0.65f)
        )
    }
}

@Composable
private fun HandoffActionResult(result: HandoffPushResult, successText: String) {
    when (result) {
        HandoffPushResult.IDLE -> Unit
        HandoffPushResult.LOADING -> Text(t("syncing"))
        HandoffPushResult.SUCCESS -> Text(
            successText,
            color = MaterialTheme.colorScheme.primary
        )
        is HandoffPushResult.Error -> Text(
            result.message,
            color = MaterialTheme.colorScheme.error
        )
    }
}

private fun formatHandoffCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.SIMPLIFIED_CHINESE).format(value)

private fun generateQrBitmap(content: String, size: Int): Bitmap {
    val writer = QRCodeWriter()
    val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
        }
    }
    return bitmap
}
