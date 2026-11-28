package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentEntity
import asia.ownbangdream.yunoseek.data.local.entity.AttachmentType
import asia.ownbangdream.yunoseek.data.local.entity.MessageEntity
import asia.ownbangdream.yunoseek.data.local.entity.MessageRole
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.data.remote.dto.TurnUsageBreakdownDto
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.markdown.MarkdownRenderer
import asia.ownbangdream.yunoseek.ui.markdown.rememberMarkdownStyle
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.theme.LocalAppIsDark
import coil.compose.AsyncImage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal data class MessageActionState(
    val showUserActions: Boolean,
    val showAssistantActions: Boolean,
    val versionLabel: String?,
    val canGoPrevious: Boolean,
    val canGoNext: Boolean
)

internal fun messageActionState(message: MessageEntity): MessageActionState {
    val versionCount = maxOf(1, message.versionCount, message.currentVersion + 1)
    val currentVersion = message.currentVersion.coerceIn(0, versionCount - 1)
    val complete = !message.isStreaming
    return MessageActionState(
        showUserActions = message.role == MessageRole.USER && complete,
        showAssistantActions = message.role == MessageRole.ASSISTANT &&
            complete && message.content.isNotBlank(),
        versionLabel = if (message.role == MessageRole.ASSISTANT && versionCount > 1) {
            "${currentVersion + 1}/$versionCount"
        } else {
            null
        },
        canGoPrevious = currentVersion > 0,
        canGoNext = currentVersion < versionCount - 1
    )
}

@Composable
fun ConversationList(
    messages: List<MessageWithAttachments>,
    isStreaming: Boolean,
    profile: Profile?,
    reasoningEnabled: Boolean = false,
    modifier: Modifier = Modifier,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    onCopy: (String) -> Unit = {},
    onEdit: (MessageWithAttachments) -> Unit = {},
    onRetry: (String) -> Unit = {},
    onSwitchVersion: (String, Int) -> Unit = { _, _ -> }
) {
    val listState = rememberLazyListState()
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val maxWidth = screenWidth * 0.78f
    val brandColor = profile?.themeColorCompose ?: MaterialTheme.colorScheme.primary
    val avatarUrl = profile?.avatar
    var selectedTurnUsage by remember { mutableStateOf<TurnUsageBreakdownDto?>(null) }

    val isPinnedToBottom by remember {
        derivedStateOf {
            if (listState.isScrollInProgress && listState.canScrollForward) {
                false
            } else {
                val layoutInfo = listState.layoutInfo
                val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                lastVisibleIndex >= messages.size - 2
            }
        }
    }

    val lastMessageContentLength = messages.lastOrNull()?.message?.content?.length ?: 0
    LaunchedEffect(messages.size, isStreaming, lastMessageContentLength) {
        if (messages.isNotEmpty() && isPinnedToBottom && !listState.isScrollInProgress) {
            if (isStreaming) {
                listState.scrollToItem(messages.size - 1)
            } else {
                listState.animateScrollToItem(messages.size - 1)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = topPadding + 4.dp,
            bottom = bottomPadding + 4.dp
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(
            items = messages,
            key = { it.message.id },
            contentType = { it.message.role }
        ) { messageWithAttachments ->
            val message = messageWithAttachments.message
            MessageBubble(
                message = message,
                attachments = messageWithAttachments.attachments,
                maxWidth = maxWidth,
                brandColor = brandColor,
                avatarUrl = avatarUrl,
                reasoningEnabled = reasoningEnabled,
                onCopy = onCopy,
                onEdit = onEdit,
                onRetry = onRetry,
                onSwitchVersion = onSwitchVersion,
                onShowUsage = { breakdown -> selectedTurnUsage = breakdown }
            )
        }

        if (isStreaming && messages.lastOrNull()?.message?.role == MessageRole.USER) {
            item(key = "thinking-indicator", contentType = "indicator") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistantAvatar(avatarUrl)
                    Spacer(Modifier.width(8.dp))
                    StreamingSpinner(brandColor)
                }
            }
        }
    }

    selectedTurnUsage?.let { usage ->
        TurnUsageSheet(
            breakdown = usage,
            onDismiss = { selectedTurnUsage = null }
        )
    }
}

@Composable
private fun MessageBubble(
    message: MessageEntity,
    attachments: List<AttachmentEntity>,
    maxWidth: Dp,
    brandColor: Color,
    avatarUrl: String?,
    reasoningEnabled: Boolean,
    modifier: Modifier = Modifier,
    onCopy: (String) -> Unit,
    onEdit: (MessageWithAttachments) -> Unit,
    onRetry: (String) -> Unit,
    onSwitchVersion: (String, Int) -> Unit,
    onShowUsage: (TurnUsageBreakdownDto) -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val actionState = messageActionState(message)
    val parsedUsage = remember(message.usageJson) {
        parseTurnUsageBreakdown(message.usageJson)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (isUser) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                val bubbleStyle = rememberMarkdownStyle().copy(
                    textColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Surface(
                    modifier = Modifier.widthIn(max = maxWidth),
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomEnd = 6.dp,
                        bottomStart = 20.dp
                    ),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MessageAttachmentRow(attachments)
                        if (message.content.isBlank() && message.isStreaming) {
                            StreamingSpinner(MaterialTheme.colorScheme.onPrimaryContainer)
                        } else if (message.content.isNotBlank()) {
                            MarkdownRenderer(
                                content = message.content,
                                style = bubbleStyle,
                                modifier = Modifier.fillMaxWidth(),
                                isStreaming = message.isStreaming
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TimestampText(message.createdAt)
                    if (actionState.showUserActions) {
                        MessageActionButtons(
                            message = message,
                            actionState = actionState,
                            hasUsage = false,
                            onCopy = onCopy,
                            onEdit = { onEdit(MessageWithAttachments(message, attachments)) },
                            onRetry = onRetry,
                            onSwitchVersion = onSwitchVersion,
                            onShowUsage = {}
                        )
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.Top) {
                AssistantAvatar(avatarUrl)
                Spacer(Modifier.width(8.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    MessageAttachmentRow(attachments)
                    visibleReasoning(reasoningEnabled, message.reasoning)?.let { reasoning ->
                        ReasoningBox(reasoning)
                    }
                    if (message.content.isBlank() && message.isStreaming) {
                        StreamingSpinner(brandColor)
                    } else {
                        MarkdownRenderer(
                            content = message.content,
                            modifier = Modifier.fillMaxWidth(),
                            isStreaming = message.isStreaming
                        )
                    }
                    SearchResultsCard(
                        messageId = message.id,
                        rawJson = message.searchResults
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TimestampText(message.createdAt)
                        if (actionState.showAssistantActions) {
                            MessageActionButtons(
                                message = message,
                                actionState = actionState,
                                hasUsage = parsedUsage != null,
                                onCopy = onCopy,
                                onEdit = { onEdit(MessageWithAttachments(message, attachments)) },
                                onRetry = onRetry,
                                onSwitchVersion = onSwitchVersion,
                                onShowUsage = { parsedUsage?.let(onShowUsage) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageActionButtons(
    message: MessageEntity,
    actionState: MessageActionState,
    hasUsage: Boolean,
    onCopy: (String) -> Unit,
    onEdit: () -> Unit,
    onRetry: (String) -> Unit,
    onSwitchVersion: (String, Int) -> Unit,
    onShowUsage: () -> Unit
) {
    val actionTint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        IconButton(
            onClick = { onCopy(message.content) },
            modifier = Modifier.size(30.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = t("copy"),
                tint = actionTint,
                modifier = Modifier.size(15.dp)
            )
        }
        if (message.role == MessageRole.USER) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = t("editDraft"),
                    tint = actionTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            IconButton(
                onClick = { onRetry(message.id) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = t("retry"),
                    tint = actionTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (hasUsage) {
                IconButton(
                    onClick = onShowUsage,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = t("turnUsageTitle"),
                        tint = actionTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            actionState.versionLabel?.let { label ->
                IconButton(
                    onClick = { onSwitchVersion(message.id, message.currentVersion - 1) },
                    enabled = actionState.canGoPrevious,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = t("previousAnswer"),
                        tint = actionTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = label,
                    color = actionTint,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                IconButton(
                    onClick = { onSwitchVersion(message.id, message.currentVersion + 1) },
                    enabled = actionState.canGoNext,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = t("nextAnswer"),
                        tint = actionTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageAttachmentRow(attachments: List<AttachmentEntity>) {
    val imageAttachments = attachments
        .filter { it.type == AttachmentType.IMAGE }
        .take(4)
    if (imageAttachments.isEmpty()) return

    val thumbnailSize = when (imageAttachments.size) {
        1 -> 128.dp
        2 -> 72.dp
        3 -> 60.dp
        else -> 48.dp
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        imageAttachments.forEach { attachment ->
            AttachmentImage(
                localPath = attachment.localPath,
                base64String = attachment.base64String,
                contentDescription = attachment.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(thumbnailSize)
                    .clip(RoundedCornerShape(10.dp))
            )
        }
    }
}

@Composable
private fun AssistantAvatar(avatarUrl: String?, size: Dp = 32.dp) {
    val isDark = LocalAppIsDark.current
    val placeholderColor = if (isDark) Color(0x14FFFFFF) else Color(0x14000000)
    if (avatarUrl != null) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(placeholderColor)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(placeholderColor)
        )
    }
}

@Composable
private fun ReasoningBox(reasoning: String) {
    var expanded by remember { mutableStateOf(true) }
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { expanded = !expanded }
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    t("deepThought"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Text(
                    reasoning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .drawBehind {
                            val stroke = 2.dp.toPx()
                            drawLine(
                                color = borderColor,
                                start = Offset(stroke / 2f, 0f),
                                end = Offset(stroke / 2f, size.height),
                                strokeWidth = stroke
                            )
                        }
                        .padding(start = 10.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StreamingSpinner(brandColor: Color, modifier: Modifier = Modifier) {
    LoadingIndicator(
        modifier = modifier.size(22.dp),
        color = brandColor
    )
}

@Composable
private fun TimestampText(createdAt: Instant) {
    val formatter = remember {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault())
    }
    Text(
        text = formatter.format(createdAt),
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp, start = 4.dp)
    )
}
