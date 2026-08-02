package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.glass.blurGlass
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun ConversationSidebar(
    conversations: List<ConversationEntity>,
    selectedConversationId: String?,
    searchQuery: String,
    onSearch: (String) -> Unit,
    onSelect: (String) -> Unit,
    onNewChat: () -> Unit,
    onPin: (String, Boolean) -> Unit,
    onArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    brandColor: Color,
    profileAvatar: String?,
    profileName: String?,
    onSettings: () -> Unit,
    onOpenArchive: () -> Unit = {},
    onOpenWebVersion: () -> Unit = {},
    tokenUsage: Long? = null,
    tokenUsageError: Boolean = false,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    backdropEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    // RN: width = min(300, screenWidth * 0.8)
    val sidebarWidth = minOf(300.dp, screenWidth * 0.8f)

    val isDark = isSystemInDarkTheme()
    val sidebarShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
    // 边框：深色用白色微透明，浅色用黑色微透明（不用阴影，靠边框 + scrim 做视觉区分）。
    val sidebarBorder = if (isDark) Color(0x1FFFFFFF) else Color(0x1F000000)
    // 透明度：拉高避免与背景打架（dark 0.92 接近不透明，light 0.55 通透但清晰）
    val containerAlpha = if (isDark) 0.92f else 0.55f

    // 不使用阴影（Modifier.shadow 对非对称 RoundedCornerShape 不工作，自定义阴影也不够贴合）。
    // 改用边框 + push drawer 的 scrim 做视觉区分。
    val glassModifier = if (backdropEnabled) {
        Modifier
            .clip(sidebarShape)
            .blurGlass(
                backdrop = backdrop,
                shape = sidebarShape,
                blurRadius = 8.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = containerAlpha)
            )
            .border(1.5.dp, sidebarBorder, sidebarShape)
    } else {
        Modifier
            .clip(sidebarShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = containerAlpha))
            .border(1.5.dp, sidebarBorder, sidebarShape)
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(sidebarWidth)
            .then(glassModifier)
    ) {
        // ── Header ───────────────────────────────────────────
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = t("history"),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium
            )
            // New chat capsule button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(brandColor.copy(alpha = 0.15f))
                    .clickable(onClick = onNewChat)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = brandColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = t("newChat"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = brandColor
                )
            }
        }

        // ── Search bar ───────────────────────────────────────
        SearchBar(
            query = searchQuery,
            onQueryChange = onSearch,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        // ── Function bar ─────────────────────────────────────
        FunctionBar(
            brandColor = brandColor,
            tokenUsage = tokenUsage,
            tokenUsageError = tokenUsageError,
            onOpenArchive = onOpenArchive,
            onOpenWebVersion = onOpenWebVersion,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )

        // ── Conversation list / empty state ──────────────────
        if (conversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = t("noConversations"),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val grouped = groupByTime(conversations)
            val flatItems = buildFlatItems(grouped)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(flatItems, key = { _, item -> item.key }) { index, item ->
                    when (item) {
                        is SidebarItem.Header -> {
                            Text(
                                text = item.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 16.dp,
                                    top = 14.dp,
                                    bottom = 4.dp
                                )
                            )
                        }
                        is SidebarItem.Conversation -> {
                            ConversationRow(
                                conversation = item.conv,
                                isSelected = item.conv.id == selectedConversationId,
                                brandColor = brandColor,
                                animDelayMs = (index * 40).coerceAtMost(320),
                                onClick = { onSelect(item.conv.id) },
                                onPin = { onPin(item.conv.id, !item.conv.pinned) },
                                onArchive = { onArchive(item.conv.id) },
                                onDelete = { onDelete(item.conv.id) }
                            )
                        }
                    }
                }
            }
        }

        // ── Bottom nav ───────────────────────────────────────
        BottomNav(
            avatarUrl = profileAvatar,
            name = profileName,
            onSettings = onSettings,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val bgColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(fontSize = 14.sp, color = onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            decorationBox = { innerTextField ->
                if (query.isEmpty()) {
                    Text(
                        text = t("searchConversationPlaceholder"),
                        fontSize = 14.sp,
                        color = onSurfaceVariant
                    )
                }
                innerTextField()
            }
        )
        if (query.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.Cancel,
                contentDescription = null,
                tint = onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@Composable
private fun FunctionBar(
    brandColor: Color,
    tokenUsage: Long?,
    tokenUsageError: Boolean,
    onOpenArchive: () -> Unit,
    onOpenWebVersion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val tokenBg = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Archive
        Row(
            modifier = Modifier.clickable(onClick = onOpenArchive),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoLibrary,
                contentDescription = null,
                tint = onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = t("archiveShort"),
                fontSize = 13.sp,
                color = onSurfaceVariant
            )
        }
        // Web version
        Row(
            modifier = Modifier.clickable(onClick = onOpenWebVersion),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Public,
                contentDescription = null,
                tint = onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = t("webVersion"),
                fontSize = 13.sp,
                color = onSurfaceVariant
            )
        }
        Spacer(Modifier.weight(1f))
        // Token display
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(tokenBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = brandColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = t(
                    "chatTokenCount",
                    mapOf("count" to tokenUsageDisplayText(tokenUsage, tokenUsageError))
                ),
                fontSize = 12.sp,
                color = brandColor
            )
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: ConversationEntity,
    isSelected: Boolean,
    brandColor: Color,
    animDelayMs: Int,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    // MotiView-like entrance: opacity 0→1, translateY 8→0, 320ms
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = 320,
                delayMillis = animDelayMs,
                easing = FastOutSlowInEasing
            )
        ) + slideInVertically(
            animationSpec = tween(
                durationMillis = 320,
                delayMillis = animDelayMs,
                easing = FastOutSlowInEasing
            ),
            initialOffsetY = { 8 }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSelected) brandColor.copy(alpha = 0.1f) else Color.Transparent)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true }
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (conversation.pinned) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = brandColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = conversation.title,
                    fontSize = 15.sp,
                    color = if (isSelected) brandColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(if (conversation.pinned) t("unpin") else t("pin")) },
                    onClick = { menuExpanded = false; onPin() }
                )
                DropdownMenuItem(
                    text = { Text(t("archiveShort")) },
                    onClick = { menuExpanded = false; onArchive() }
                )
                DropdownMenuItem(
                    text = { Text(t("delete")) },
                    onClick = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}

@Composable
private fun BottomNav(
    avatarUrl: String?,
    name: String?,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (avatarUrl != null) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = name ?: "",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .padding(end = sidebarSettingsEndInsetDp.dp)
                .size(sidebarSettingsTouchTargetDp.dp),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onSettings,
                modifier = Modifier.size(sidebarSettingsTouchTargetDp.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = t("settings"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private sealed interface SidebarItem {
    val key: String

    data class Header(val label: String) : SidebarItem {
        override val key: String = "header-$label"
    }

    data class Conversation(val conv: ConversationEntity) : SidebarItem {
        override val key: String = "conv-${conv.id}"
    }
}

private fun buildFlatItems(
    grouped: List<Pair<String, List<ConversationEntity>>>
): List<SidebarItem> {
    val result = mutableListOf<SidebarItem>()
    grouped.forEach { (label, items) ->
        result.add(SidebarItem.Header(label))
        items.forEach { result.add(SidebarItem.Conversation(it)) }
    }
    return result
}

@Composable
private fun groupByTime(conversations: List<ConversationEntity>): List<Pair<String, List<ConversationEntity>>> {
    val now = LocalDate.now(ZoneId.systemDefault())
    val today = mutableListOf<ConversationEntity>()
    val week = mutableListOf<ConversationEntity>()
    val month = mutableListOf<ConversationEntity>()
    val older = mutableListOf<ConversationEntity>()

    val sorted = conversations.sortedWith(
        compareByDescending<ConversationEntity> { it.pinned }
            .thenByDescending { it.updatedAt }
    )

    for (conv in sorted) {
        val date = conv.updatedAt.atZone(ZoneId.systemDefault()).toLocalDate()
        val days = ChronoUnit.DAYS.between(date, now)
        when {
            days == 0L -> today
            days <= 7 -> week
            days <= 30 -> month
            else -> older
        }.add(conv)
    }

    return listOf(
        t("groupToday") to today,
        t("groupWeek") to week,
        t("groupMonth") to month,
        t("groupOlder") to older
    ).filter { it.second.isNotEmpty() }
}
