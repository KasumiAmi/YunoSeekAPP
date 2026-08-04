package asia.ownbangdream.yunoseek.ui.screens.chat

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.markdown.MarkdownRenderer
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.theme.AnimationSpecs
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

    // Only auto-scroll when the user is already near the bottom (not reading history)
    val shouldAutoScroll = remember {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisibleIndex >= messages.size - 2
        }
    }

    // Auto-scroll to bottom when new messages arrive or streaming content grows
    val lastMessageContentLength = messages.lastOrNull()?.message?.content?.length ?: 0
    LaunchedEffect(messages.size, isStreaming, lastMessageContentLength) {
        if (messages.isNotEmpty() && shouldAutoScroll.value) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        // RN: messages have 14dp horizontal padding from screen edge, 4dp vertical margin
        // bottomPadding: 让最后一条消息能滚到 Composer overlay 上方完整可见，消息列表本身延伸到 Composer 下方（透过液态玻璃可见）
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = topPadding + 4.dp, bottom = bottomPadding + 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        itemsIndexed(messages, key = { _, m -> m.message.id }) { index, messageWithAttachments ->
            val message = messageWithAttachments.message
            // flyAndBlur entrance: opacity 0→1, translateY 12px→0, blur 4px→0
            val progress = remember(message.id) { Animatable(0f) }
            LaunchedEffect(message.id) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 480,
                        delayMillis = AnimationSpecs.flyAndBlurDelay(index),
                        easing = CubicBezierEasing(0.07f, 0.85f, 0.4f, 1f)
                    )
                )
            }
            val p = progress.value
            val animModifier = Modifier
                .graphicsLayer {
                    alpha = p
                    translationY = (1f - p) * 12f
                }
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && p < 1f) {
                        Modifier.blur(((1f - p) * 4f).dp)
                    } else {
                        Modifier
                    }
                )

            MessageBubble(
                message = message,
                attachments = messageWithAttachments.attachments,
                maxWidth = maxWidth,
                brandColor = brandColor,
                avatarUrl = avatarUrl,
                reasoningEnabled = reasoningEnabled,
                modifier = animModifier,
                onCopy = onCopy,
                onEdit = onEdit,
                onRetry = onRetry,
                onSwitchVersion = onSwitchVersion
            )
        }

        if (isStreaming && messages.lastOrNull()?.message?.role == MessageRole.USER) {
            item(key = "thinking-indicator") {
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
    onSwitchVersion: (String, Int) -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val onSurface = MaterialTheme.colorScheme.onSurface
    val actionState = messageActionState(message)

    Column(modifier = modifier.fillMaxWidth()) {
        if (isUser) {
            // User: right-aligned column, brand-tinted bubble, asymmetric border radius
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = maxWidth)
                        .clip(
                            RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomEnd = 18.dp,
                                bottomStart = 6.dp
                            )
                        )
                        .background(brandColor.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MessageAttachmentRow(attachments)
                        if (message.content.isBlank() && message.isStreaming) {
                            StreamingSpinner(brandColor)
                        } else if (message.content.isNotBlank()) {
                            MarkdownRenderer(
                                content = message.content,
                                modifier = Modifier.fillMaxWidth()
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
                            onCopy = onCopy,
                            onEdit = { onEdit(MessageWithAttachments(message, attachments)) },
                            onRetry = onRetry,
                            onSwitchVersion = onSwitchVersion
                        )
                    }
                }
            }
        } else {
            // Assistant: Row with avatar + transparent content directly on page background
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
                            modifier = Modifier.fillMaxWidth()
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
                                onCopy = onCopy,
                                onEdit = { onEdit(MessageWithAttachments(message, attachments)) },
                                onRetry = onRetry,
                                onSwitchVersion = onSwitchVersion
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
    onCopy: (String) -> Unit,
    onEdit: () -> Unit,
    onRetry: (String) -> Unit,
    onSwitchVersion: (String, Int) -> Unit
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
    // RN: dark = Color(0x14FFFFFF), light = Color(0x14000000) placeholder behind avatar
    val isDark = isSystemInDarkTheme()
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
    Column(modifier = Modifier.padding(bottom = 6.dp)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable { expanded = !expanded }
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                t("deepThought"),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (expanded) {
            // border-left: 2dp solid rgba(128,128,128,0.2), padding-left: 8dp
            Text(
                reasoning,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .drawBehind {
                        val stroke = 2.dp.toPx()
                        drawLine(
                            color = Color(0.502f, 0.502f, 0.502f, 0.2f),
                            start = Offset(stroke / 2f, 0f),
                            end = Offset(stroke / 2f, size.height),
                            strokeWidth = stroke
                        )
                    }
                    .padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun StreamingSpinner(brandColor: Color, modifier: Modifier = Modifier) {
    // RN: 14dp circle, border 2dp brandColor, border-top transparent, rotating 1s linear infinite
    val transition = rememberInfiniteTransition(label = "spinner")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerRotation"
    )
    Canvas(
        modifier = modifier
            .size(14.dp)
            .graphicsLayer { rotationZ = rotation }
    ) {
        val stroke = 2.dp.toPx()
        val diameter = (size.minDimension - stroke).coerceAtLeast(0f)
        val topLeft = Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f
        )
        drawArc(
            color = brandColor,
            startAngle = -90f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = topLeft,
            size = Size(diameter, diameter),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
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
