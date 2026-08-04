package asia.ownbangdream.yunoseek.ui.screens.handoff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.i18n.t
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HandoffSummaryDialog(
    state: HandoffUiState,
    onRefreshIp: () -> Unit,
    onManage: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("currentHandoff")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                state.token?.takeIf { it.isNotBlank() }?.let { token ->
                    SelectionContainer {
                        Text(
                            text = token,
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                } ?: Text(t("noHandoffToken"))

                SummaryRow(
                    label = t("handoffLocalUsage"),
                    value = NumberFormat.getIntegerInstance(Locale.SIMPLIFIED_CHINESE)
                        .format(state.localTokenUsage.totalTokens)
                )
                val attribution = state.ipInfo.attribution
                SummaryRow(
                    label = t("ipAttribution"),
                    value = attribution?.let { info ->
                        listOf(info.ip, info.location)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                    } ?: t("ipInfoUnavailable")
                )
                Text(
                    text = t("ipInfoPrivacy"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onRefreshIp,
                        enabled = !state.ipInfo.loading
                    ) { Text(t("refresh")) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onManage) { Text(t("manageHandoff")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t("close")) }
        }
    )
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(0.62f)
                .padding(top = 1.dp)
        )
    }
}
