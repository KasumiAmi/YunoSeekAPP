package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.providerDisplayLabel
import asia.ownbangdream.yunoseek.data.remote.dto.AuthProviderDto
import asia.ownbangdream.yunoseek.i18n.t

@Composable
fun AuthAccountDialog(
    session: AuthSession?,
    providers: List<AuthProviderDto>,
    error: String?,
    handoffToken: String? = null,
    claimStatus: String? = null,
    onLogin: (AuthProviderDto) -> Unit,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onClaimHandoff: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val cleanToken = handoffToken?.trim().orEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("authDialogTitle")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (session == null) {
                    Text(t("authGuestHint"))
                    if (providers.isEmpty()) {
                        Text(t("authNoProviders"))
                    } else {
                        providers.forEach { provider ->
                            Button(
                                onClick = { onLogin(provider) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(provider.label.ifBlank { provider.id })
                            }
                        }
                    }
                } else {
                    Text(
                        text = session.displayName.ifBlank { session.accountId },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        t("authLinkedProvider", mapOf("provider" to session.providerDisplayLabel())),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (cleanToken.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = t("claimHandoffTitle"),
                            style = MaterialTheme.typography.labelLarge
                        )
                        OutlinedButton(
                            onClick = { onClaimHandoff(cleanToken) },
                            enabled = claimStatus != "syncing",
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (claimStatus == "syncing") t("syncing") else t("claimHandoffButton")
                            )
                        }
                        when {
                            claimStatus == "success" -> Text(
                                text = t("claimHandoffSuccess"),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall
                            )
                            claimStatus?.startsWith("error:") == true -> Text(
                                text = claimStatus.removePrefix("error:"),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Button(
                        onClick = onLogout,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(t("authLogout"))
                    }
                }
                if (!error.isNullOrBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text(t("retry")) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(t("close")) }
        }
    )
}
