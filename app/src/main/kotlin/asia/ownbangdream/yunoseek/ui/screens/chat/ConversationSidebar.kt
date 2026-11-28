package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.local.entity.ConversationEntity
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.AuthAvatar
import coil.compose.AsyncImage
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun ConversationSidebar(
    conversations: List<ConversationEntity>,
    selectedConversationId: String?,
    searchQuery: String,
    locale: Locale = Locale.ZH_CN,
    onSearch: (String) -> Unit,
    onSelect: (String) -> Unit,
    onNewChat: () -> Unit,
    onPin: (String, Boolean) -> Unit,
    onArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    profileAvatar: String?,
    profileName: String?,
    authSession: AuthSession? = null,
    onSettings: () -> Unit,
    onHandoff: () -> Unit = {},
    onAuth: () -> Unit = {},
    drawerOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val sidebarWidth = minOf(310.dp, screenWidth * 0.82f)

    val groupLabels = SidebarGroupLabels(
        today = t("groupToday"),
        week = t("groupWeek"),
        month = t("groupMonth"),
        older = t("groupOlder")
    )
    val flatItems = remember(conversations, locale, groupLabels) {
        buildFlatItems(groupByTime(conversations, groupLabels))
    }

    ModalDrawerSheet(
        modifier = modifier
            .fillMaxHeight()
            .width(sidebarWidth),
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        drawerContentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(chatSidebarWindowInsets())
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t("history"),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge
                )
                FilledTonalButton(
                    onClick = onNewChat,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = t("newChat"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            SearchBar(
                query = searchQuery,
                onQueryChange = onSearch,
                drawerOpen = drawerOpen,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(6.dp))

            if (conversations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t("noConversations"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(
                        items = flatItems,
                        key = { it.key },
                        contentType = { it::class }
                    ) { item ->
                        when (item) {
                            is SidebarItem.Header -> {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        start = 20.dp,
                                        top = 14.dp,
                                        bottom = 6.dp
                                    )
                                )
                            }
                            is SidebarItem.Conversation -> {
                                ConversationRow(
                                    conversation = item.conv,
                                    isSelected = item.conv.id == selectedConversationId,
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

            SidebarAuthEntryRow(
                session = authSession,
                onClick = onAuth,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            BottomNav(
                avatarUrl = profileAvatar,
                name = profileName,
                onSettings = onSettings,
                onHandoff = onHandoff,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SidebarAuthEntryRow(
    session: AuthSession?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = sidebarAuthEntry(session)
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuthAvatar(
                url = session?.avatarUrl,
                contentDescription = entry.title,
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = entry.supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    drawerOpen: Boolean,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    var searchFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    androidx.compose.runtime.LaunchedEffect(drawerOpen) {
        if (!drawerOpen) {
            searchFocused = false
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    androidx.compose.runtime.LaunchedEffect(searchFocused) {
        if (searchFocused && drawerOpen) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable { searchFocused = true },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .focusProperties { canFocus = searchFocused },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = t("searchConversationPlaceholder"),
                            style = MaterialTheme.typography.bodyMedium,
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
                        .size(18.dp)
                        .clickable { onQueryChange("") }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conversation: ConversationEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        NavigationDrawerItem(
            selected = isSelected,
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unselectedTextColor = MaterialTheme.colorScheme.onSurface,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            icon = if (conversation.pinned) {
                {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            } else {
                null
            },
            label = {
                Text(
                    text = conversation.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = onClick,
                            onLongClick = { menuExpanded = true }
                        )
                )
            }
        )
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

@Composable
private fun BottomNav(
    avatarUrl: String?,
    name: String?,
    onSettings: () -> Unit,
    onHandoff: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onHandoff)
                .padding(start = 12.dp, end = sidebarSettingsEndInsetDp.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (avatarUrl != null) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = name ?: "",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = onSettings,
                modifier = Modifier.size(sidebarSettingsTouchTargetDp.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = t("settings"),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private data class SidebarGroupLabels(
    val today: String,
    val week: String,
    val month: String,
    val older: String
)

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

private fun groupByTime(
    conversations: List<ConversationEntity>,
    labels: SidebarGroupLabels
): List<Pair<String, List<ConversationEntity>>> {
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
        labels.today to today,
        labels.week to week,
        labels.month to month,
        labels.older to older
    ).filter { it.second.isNotEmpty() }
}
