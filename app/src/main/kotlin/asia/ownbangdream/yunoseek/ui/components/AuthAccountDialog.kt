package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.providerDisplayLabel
import asia.ownbangdream.yunoseek.data.remote.dto.AuthProviderDto

@Composable
fun AuthAccountDialog(
    session: AuthSession?,
    providers: List<AuthProviderDto>,
    error: String?,
    onLogin: (AuthProviderDto) -> Unit,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("登录与同步") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (session == null) {
                    Text("当前为匿名模式；登录后可在网页端与应用间同步账户会话。")
                    if (providers.isEmpty()) {
                        Text("当前没有可用的第三方登录方式。")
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
                    Text(session.displayName.ifBlank { session.accountId })
                    Text(
                        "已关联：${session.providerDisplayLabel()}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onLogout,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("退出登录")
                    }
                }
                if (!error.isNullOrBlank()) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text("重试") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
