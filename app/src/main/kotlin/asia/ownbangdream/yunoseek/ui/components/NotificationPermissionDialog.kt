package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import asia.ownbangdream.yunoseek.data.notification.PermissionPromptCopy
import asia.ownbangdream.yunoseek.ui.profile.Profile
import coil.compose.AsyncImage

@Composable
fun NotificationPermissionDialog(
    profile: Profile,
    copy: PermissionPromptCopy,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = profile.avatar,
                    contentDescription = profile.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Text(copy.title, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = { Text(copy.message) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(copy.confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(copy.dismiss)
            }
        }
    )
}
