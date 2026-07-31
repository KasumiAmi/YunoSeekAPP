package asia.ownbangdream.yunoseek.ui.screens.chat

import android.os.Build
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.data.datastore.PerformanceMode
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.HamburgerIcon
import asia.ownbangdream.yunoseek.ui.glass.isAgslEnabled
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.profileBio
import asia.ownbangdream.yunoseek.ui.profile.profileDisplayName
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    navController: NavHostController,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hazeState = remember { HazeState() }
    val performanceMode: PerformanceMode = uiState.performanceMode
    val agslEnabled = isAgslEnabled(Build.VERSION.SDK_INT, performanceMode)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var profileModalVisible by remember { mutableStateOf(false) }
    var composerText by remember { mutableStateOf("") }

    val profile = uiState.currentProfile
    val brandColor = profile?.themeColorCompose ?: MaterialTheme.colorScheme.primary

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConversationSidebar(
                conversations = uiState.conversations,
                selectedConversationId = uiState.selectedConversationId,
                searchQuery = uiState.searchQuery,
                onSearch = viewModel::searchConversations,
                onSelect = { id ->
                    viewModel.selectConversation(id)
                    scope.launch { drawerState.close() }
                },
                onNewChat = {
                    viewModel.newConversation()
                    scope.launch { drawerState.close() }
                },
                onPin = viewModel::pinConversation,
                onArchive = viewModel::archiveConversation,
                onDelete = viewModel::deleteConversation,
                brandColor = brandColor,
                profileAvatar = profile?.avatar,
                profileName = profile?.let { profileDisplayName(it) },
                onSettings = {
                    scope.launch { drawerState.close() }
                    navController.navigate(Routes.SETTINGS)
                },
                onOpenArchive = {
                    scope.launch { drawerState.close() }
                    navController.navigate(Routes.ARCHIVE)
                },
                hazeState = hazeState,
                agslEnabled = agslEnabled
            )
        }
    ) {
        Scaffold(
            topBar = {
                ChatTopBar(
                    modifier = Modifier.hazeChild(
                        state = hazeState,
                        style = HazeStyle(
                            blurRadius = 20.dp,
                            tint = HazeTint(MaterialTheme.colorScheme.surface)
                        )
                    ),
                    hasConversation = uiState.selectedConversationId != null,
                    profile = profile,
                    brandColor = brandColor,
                    drawerIsOpen = drawerState.isOpen,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onShuffle = viewModel::shuffleProfile,
                    onProfileClick = { profileModalVisible = true }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .haze(state = hazeState)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Error banner (clickable to dismiss)
                    uiState.error?.let { err ->
                        Text(
                            err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.clearError() }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    if (uiState.selectedConversationId == null) {
                        // Empty state — ambient gradient + avatar + welcome (takes remaining space)
                        EmptyState(
                            profile = profile,
                            welcomeTitle = uiState.welcomeTitle,
                            brandColor = brandColor,
                            onAvatarClick = { profileModalVisible = true },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        ConversationList(
                            messages = uiState.messages,
                            isStreaming = uiState.isStreaming,
                            profile = profile,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Bottom spacer so the last message is not hidden behind the Composer overlay
                    Spacer(Modifier.height(80.dp))
                }

                // Composer as Box overlay floating at bottom center — sits above the haze source
                // so its graphicsLayer can refract the background pulled in by hazeChild.
                Composer(
                    text = composerText,
                    onTextChange = { composerText = it },
                    onSend = {
                        if (composerText.isNotBlank()) {
                            viewModel.sendMessage(composerText.trim())
                            composerText = ""
                        }
                    },
                    onStop = viewModel::stopStreaming,
                    isStreaming = uiState.isStreaming,
                    reasoningEnabled = false,
                    webSearchEnabled = false,
                    onToggleReasoning = { },
                    onToggleWebSearch = { },
                    brandColor = brandColor,
                    hazeState = hazeState,
                    agslEnabled = agslEnabled,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // ProfileModal — shown when a profile is active and the user requested it
    profile?.let { p ->
        ProfileModal(
            profile = p,
            visible = profileModalVisible,
            onClose = { profileModalVisible = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    modifier: Modifier = Modifier,
    hasConversation: Boolean,
    profile: Profile?,
    brandColor: Color,
    drawerIsOpen: Boolean,
    onMenuClick: () -> Unit,
    onShuffle: () -> Unit,
    onProfileClick: () -> Unit
) {
    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        ),
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                HamburgerIcon(
                    open = drawerIsOpen,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        title = {
            if (hasConversation && profile != null) {
                // Profile button: 32dp avatar + name, tappable to open ProfileModal
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onProfileClick() }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = profile.avatar,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = profileDisplayName(profile),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                // Split-color brand title: "Yuno" (onSurface) + "Seek" (brandColor)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Yuno",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Seek",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = brandColor
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onShuffle) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    )
}

@Composable
private fun EmptyState(
    profile: Profile?,
    welcomeTitle: String,
    brandColor: Color,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Breathing ambient opacity (0.3 ↔ 0.6 over 6s, reversed)
    val transition = rememberInfiniteTransition(label = "ambient")
    val ambientOpacity by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientOpacity"
    )

    // Brand color for alpha blending — built from RGB (no alpha) per spec
    val ambientColor = profile?.themeColorRgb?.let { (r, g, b) ->
        Color(r, g, b)
    } ?: Color(
        (brandColor.red * 255).toInt(),
        (brandColor.green * 255).toInt(),
        (brandColor.blue * 255).toInt()
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ambientColor.copy(alpha = 0.3f * ambientOpacity),
                        Color.Transparent,
                        ambientColor.copy(alpha = 0.15f * ambientOpacity)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (profile != null) {
                // 154dp circular avatar with brand-color border + colored shadow
                AsyncImage(
                    model = profile.avatar,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(154.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = brandColor,
                            spotColor = brandColor
                        )
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = 2.dp,
                            color = brandColor,
                            shape = CircleShape
                        )
                        .clickable { onAvatarClick() }
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = welcomeTitle,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                val tagline = profileBio(profile).tagline
                if (tagline.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tagline,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            } else {
                // Defensive fallback when no profile is set
                Text(
                    t("newChat"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    t("noConversations"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
