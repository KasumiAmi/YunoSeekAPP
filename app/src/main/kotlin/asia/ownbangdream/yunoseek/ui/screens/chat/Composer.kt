package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.i18n.t

@Composable
fun Composer(
    isStreaming: Boolean,
    reasoningEnabled: Boolean,
    webSearchEnabled: Boolean,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onToggleReasoning: () -> Unit,
    onToggleWebSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf("") }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Reasoning toggle chip
        AssistChip(
            onClick = onToggleReasoning,
            label = { Text(t("deepThought"), style = MaterialTheme.typography.labelSmall) },
            leadingIcon = { Icon(Icons.Filled.Psychology, contentDescription = null) },
            colors = if (reasoningEnabled) {
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            } else {
                AssistChipDefaults.assistChipColors()
            }
        )

        // Web search toggle chip
        AssistChip(
            onClick = onToggleWebSearch,
            label = { Text(t("webSearch"), style = MaterialTheme.typography.labelSmall) },
            leadingIcon = { Icon(Icons.Filled.TravelExplore, contentDescription = null) },
            colors = if (webSearchEnabled) {
                AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            } else {
                AssistChipDefaults.assistChipColors()
            }
        )

        // Text input
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text(t("inputPlaceholder")) },
            modifier = Modifier.weight(1f),
            maxLines = 5,
            shape = RoundedCornerShape(24.dp)
        )

        // Send / Stop button
        if (isStreaming) {
            IconButton(onClick = {
                onStop()
            }) {
                Icon(Icons.Filled.Stop, contentDescription = t("stop"), tint = MaterialTheme.colorScheme.error)
            }
        } else {
            IconButton(
                onClick = {
                    if (text.isNotBlank()) {
                        onSend(text.trim())
                        text = ""
                    }
                },
                enabled = text.isNotBlank()
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = t("send"),
                    tint = if (text.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
