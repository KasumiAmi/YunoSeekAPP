package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.theme.AnimationSpecs

@Composable
fun ConversationList(
    messages: List<MessageEntity>,
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val maxWidth = LocalConfiguration.current.screenWidthDp.dp * 0.75f

    // Only auto-scroll when the user is already near the bottom (not reading history)
    val shouldAutoScroll = remember {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisibleIndex >= messages.size - 2
        }
    }

    // Auto-scroll to bottom when new messages arrive or streaming content grows
    val lastMessageContentLength = messages.lastOrNull()?.content?.length ?: 0
    LaunchedEffect(messages.size, isStreaming, lastMessageContentLength) {
        if (messages.isNotEmpty() && shouldAutoScroll.value) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = 480,
                        delayMillis = AnimationSpecs.flyAndBlurDelay(index),
                        easing = FastOutSlowInEasing
                    )
                ) + slideInVertically(
                    animationSpec = tween(
                        durationMillis = 480,
                        delayMillis = AnimationSpecs.flyAndBlurDelay(index),
                        easing = FastOutSlowInEasing
                    ),
                    initialOffsetY = { 24 }
                )
            ) {
                MessageBubble(
                    message = message,
                    maxWidth = maxWidth
                )
            }
        }

        if (isStreaming && messages.lastOrNull()?.role == MessageRole.USER) {
            item(key = "thinking-indicator") {
                Text(
                    t("thinkingEllipsis"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: MessageEntity,
    maxWidth: Dp
) {
    val isUser = message.role == MessageRole.USER
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val bgColor = if (isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val fgColor = if (isUser) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        // Reasoning section (collapsible in future, plain text for now)
        message.reasoning?.takeIf { it.isNotBlank() }?.let { reasoning ->
            Box(
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        t("deepThought"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        reasoning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Main content bubble
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (message.content.isBlank() && message.isStreaming) {
                Text(
                    t("thinkingEllipsis"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = fgColor
                )
            } else {
                Text(
                    message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = fgColor
                )
            }
        }
    }
}
