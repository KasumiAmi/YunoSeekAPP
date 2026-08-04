package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.glass.InnerShadow
import asia.ownbangdream.yunoseek.ui.glass.LiquidGlassConfig
import asia.ownbangdream.yunoseek.ui.glass.blurGlass
import asia.ownbangdream.yunoseek.ui.glass.innerShadow
import asia.ownbangdream.yunoseek.ui.glass.liquidGlass

@Composable
fun Composer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    isStreaming: Boolean,
    reasoningEnabled: Boolean,
    webSearchEnabled: Boolean,
    onToggleReasoning: () -> Unit,
    onToggleWebSearch: () -> Unit,
    brandColor: Color,
    brandContrast: Color = Color.White,
    modifier: Modifier = Modifier,
    agslEnabled: Boolean,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    backdropEnabled: Boolean = true,
    attachments: List<AttachmentDraft> = emptyList(),
    onRemoveAttachment: (String) -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val haptic = LocalHapticFeedback.current

    var sheetVisible by remember { mutableStateOf(false) }
    // Hide the attachment sheet whenever a stream starts.
    LaunchedEffect(isStreaming) {
        if (isStreaming) sheetVisible = false
    }

    // Card background / border — translucent (alpha 0.3) so the refracted background
    // pulled in by hazeChild remains visible through the liquid glass layer.
    val cardBg = if (isDark) {
        Color(0x1E1E24).copy(alpha = 0.3f)
    } else {
        Color(0xFFFFFF).copy(alpha = 0.3f)
    }
    val cardBorder = if (isDark) Color(0x14FFFFFF) else Color(0x14000000)

    val cardShape = RoundedCornerShape(20.dp)

    // backdropEnabled=false（主题切换窗口期或 drawer 打开）时停用 liquidGlass/blurGlass：
    // 主题切换触发 HWUI createSurface 重建，drawBackdrop 屏幕捕获遇 invalid layer → 全屏黑。
    val cardModifier = if (agslEnabled && backdropEnabled) {
        Modifier
            .shadow(2.dp, cardShape)
            // miuix drawBackdrop + SDF lens 折射：背景内容在同一上下文被折射
            .liquidGlass(
                backdrop = backdrop,
                shape = cardShape,
                config = LiquidGlassConfig(
                    refractionHeight = 20.dp,
                    refractionAmount = 16.dp,
                    blurRadius = 4.dp,        // 回退到 4dp（8dp 闪烁+折射异常）
                    depthEffect = false,
                    chromaticAberration = 0f,
                ),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
    } else if (backdropEnabled) {
        Modifier
            .shadow(2.dp, cardShape)
            .blurGlass(
                backdrop = backdrop,
                shape = cardShape,
                blurRadius = 8.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            )
    } else {
        // 主题切换窗口期或 drawer 打开：纯色背景，停用所有 backdrop 消费
        Modifier
            .shadow(2.dp, cardShape)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .then(cardModifier)
            .border(1.5.dp, cardBorder, cardShape)
    ) {
        // ----- Input card -----
        // liquidGlass 在外层 Column 提供折射背景；border 也由外层 Column 统一绘制（避免与附件菜单形成双线）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
        ) {
            Column {
                if (attachments.isNotEmpty()) {
                    AttachmentDraftRow(
                        attachments = attachments,
                        onRemove = onRemoveAttachment
                    )
                }

            // ----- Text input (plain, no outline) -----
            val scrollState = rememberScrollState()
            BasicTextField(
                value = text,
                onValueChange = { if (it.length <= 8000) onTextChange(it) },
                modifier = Modifier
                    .fillMaxWidth()
                        .heightIn(max = 120.dp)
                        .verticalScroll(scrollState)
                        .padding(vertical = 2.dp),
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    decorationBox = { innerTextField ->
                        Box {
                            if (text.isEmpty()) {
                                Text(
                                    text = t("inputPlaceholder"),
                                    fontSize = 16.sp,
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                // ----- Bottom row: pills (left) + action buttons (right) -----
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: toggle pills
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TogglePill(
                            label = t("deepThought"),
                            icon = Icons.Outlined.Lightbulb,
                            active = reasoningEnabled,
                            isDark = isDark,
                            brandColor = brandColor,
                            brandContentColor = brandContrast,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleReasoning()
                            },
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TogglePill(
                            label = t("webSearch"),
                            icon = Icons.Outlined.Public,
                            active = webSearchEnabled,
                            isDark = isDark,
                            brandColor = brandColor,
                            brandContentColor = brandContrast,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleWebSearch()
                            },
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    // Right: action buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Attach (+ / close crossfade)
                        val addIconColor = when {
                            isStreaming -> MaterialTheme.colorScheme.onSurfaceVariant
                            isDark -> Color(0xFFE8E8E8)
                            else -> Color(0xFF1A1A1A)
                        }
                        val attachBorder = when {
                            sheetVisible -> brandColor
                            isStreaming -> MaterialTheme.colorScheme.onSurfaceVariant
                            isDark -> Color.White.copy(alpha = 0.2f)
                            else -> Color.Black.copy(alpha = 0.15f)
                        }
                        CircleActionButton(
                            backgroundColor = if (sheetVisible) brandColor.copy(alpha = 0.14f) else Color.Transparent,
                            borderColor = attachBorder,
                            enabled = !isStreaming,
                            onClick = { sheetVisible = !sheetVisible }
                        ) {
                            Crossfade(
                                targetState = sheetVisible,
                                animationSpec = tween(durationMillis = 200),
                                label = "attachIcon"
                            ) { visible ->
                                if (visible) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = t("attach"),
                                        tint = brandContrast,
                                        modifier = Modifier.size(17.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = t("attach"),
                                        tint = addIconColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        if (isStreaming) {
                            // Stop button
                            CircleActionButton(
                                backgroundColor = Color(0xFFEF4444),
                                borderColor = Color.Transparent,
                                onClick = onStop
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = t("stop"),
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else {
                            // Send button
                            val canSend = text.isNotBlank() || attachments.isNotEmpty()
                            CircleActionButton(
                                backgroundColor = if (canSend) brandColor else Color.Transparent,
                                borderColor = if (canSend) {
                                    Color.Transparent
                                } else if (isDark) {
                                    Color.White.copy(alpha = 0.2f)
                                } else {
                                    Color.Black.copy(alpha = 0.15f)
                                },
                                enabled = canSend,
                                onClick = onSend
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = t("send"),
                                    tint = if (canSend) brandContrast
                                    else if (isDark) Color(0xFFE8E8E8)
                                    else Color(0xFF1A1A1A),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ----- Attachment sheet (placeholder: camera + gallery) -----
        AnimatedVisibility(
            visible = sheetVisible && !isStreaming,
            enter = fadeIn(animationSpec = tween(200)) +
                slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(200)),
            exit = fadeOut(animationSpec = tween(200)) +
                slideOutVertically(targetOffsetY = { it / 4 }, animationSpec = tween(200))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AttachOption(
                    label = t("camera"),
                    icon = Icons.Outlined.PhotoCamera,
                    isDark = isDark,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        sheetVisible = false
                        onOpenCamera()
                    },
                    modifier = Modifier.weight(1f)
                )
                AttachOption(
                    label = t("gallery"),
                    icon = Icons.Outlined.PhotoLibrary,
                    isDark = isDark,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        sheetVisible = false
                        onOpenGallery()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AttachmentDraftRow(
    attachments: List<AttachmentDraft>,
    onRemove: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        attachments.take(4).forEach { attachment ->
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        RoundedCornerShape(10.dp)
                    )
            ) {
                AttachmentImage(
                    base64String = attachment.base64String,
                    contentDescription = attachment.fileName,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .clickable { onRemove(attachment.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = t("close"),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TogglePill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    isDark: Boolean,
    brandColor: Color,
    brandContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        active -> brandColor.copy(alpha = 0.14f)
        isDark -> Color.White.copy(alpha = 0.05f)
        else -> Color.Black.copy(alpha = 0.03f)
    }
    val borderColor = when {
        active -> Color.Transparent
        isDark -> Color.White.copy(alpha = 0.12f)
        else -> Color.Black.copy(alpha = 0.08f)
    }
    val contentColor = when {
        active -> brandContentColor
        isDark -> Color(0xFFE8E8E8)
        else -> Color(0xFF1A1A1A)
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Box(modifier = Modifier.size(6.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AttachOption(
    label: String,
    icon: ImageVector,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (isDark) Color(0xFFE8E8E8) else Color(0xFF1A1A1A)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 14.sp,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CircleActionButton(
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    borderWidth: Dp = 1.5.dp,
    backgroundColor: Color = Color.Transparent,
    borderColor: Color = Color.Transparent,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
