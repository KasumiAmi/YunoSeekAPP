package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.activity.compose.BackHandler
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.HamburgerIcon
import asia.ownbangdream.yunoseek.ui.glass.LiquidGlassConfig
import asia.ownbangdream.yunoseek.ui.glass.isAgslEnabled
import asia.ownbangdream.yunoseek.ui.glass.liquidGlass
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.profileBio
import asia.ownbangdream.yunoseek.ui.profile.profileDisplayName
import coil.compose.AsyncImage
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    navController: NavHostController,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backdrop = rememberLayerBackdrop()
    val agslEnabled = isAgslEnabled(Build.VERSION.SDK_INT, uiState.liquidGlassEnabled)
    // TopBar 浮在 content 上方（overlay），content 延伸到 TopBar 下方，透明间隙能看到滚动内容
    val topBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 58.dp
    var drawerOpen by remember { mutableStateOf(false) }
    var profileModalVisible by remember { mutableStateOf(false) }
    var composerText by remember { mutableStateOf("") }

    val profile = uiState.currentProfile
    val brandColor = profile?.themeColorCompose ?: MaterialTheme.colorScheme.primary

    // Back button closes the drawer first, otherwise falls through to system back
    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold { padding ->
            // content 延伸到顶部（TopBar overlay 浮在上方），只用 bottom padding
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding())
                    .layerBackdrop(backdrop)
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

                    // 背景内容区：消息列表/空状态（layerBackdrop 在外层 Box，此处不再标记源）
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (uiState.selectedConversationId == null) {
                            // Empty state — ambient gradient + avatar + welcome
                            // 不加 padding(top)：背景渐变需覆盖全屏（TopBar 间隙能看到渐变而非黑底）
                            EmptyState(
                                profile = profile,
                                welcomeTitle = uiState.welcomeTitle,
                                brandColor = brandColor,
                                onAvatarClick = { profileModalVisible = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            ConversationList(
                                messages = uiState.messages,
                                isStreaming = uiState.isStreaming,
                                profile = profile,
                                modifier = Modifier.fillMaxSize(),
                                topPadding = topBarHeight,
                                bottomPadding = 120.dp
                            )
                        }
                    }
                }
            }
        }

        // 顶栏半透明渐变遮罩（防止滚动文字与状态栏打架）
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(topBarHeight)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            Color.Transparent
                        )
                    )
                )
        ) {}

        // TopBar overlay：浮在 content 上方，liquidGlass 液态玻璃胶囊
        ChatTopBar(
            modifier = Modifier.align(Alignment.TopCenter),
            backdrop = backdrop,
            agslEnabled = agslEnabled,
            hasConversation = uiState.selectedConversationId != null,
            profile = profile,
            brandColor = brandColor,
            drawerIsOpen = drawerOpen,
            onMenuClick = { drawerOpen = true },
            onShuffle = viewModel::shuffleProfile,
            onProfileClick = { profileModalVisible = true }
        )

        // Composer 下方半透明渐变遮罩（与顶栏对称，防止底部系统区与内容打架）
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(40.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        )
                    )
                )
        ) {}

        // Composer 作为根 Box 子级（与 Scaffold 兄弟）overlay 在底部居中。
        // 不在 layerBackdrop 源子树内 → 不会递归崩溃；与 backdrop 源是兄弟关系 → 可采样背景内容折射。
        // imePadding：仅 IME 可见时补偿键盘高度，不与 navBars 叠加（原 union 写法在 IME 弹出时双倍抬高）。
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
            reasoningEnabled = uiState.reasoningEnabled,
            webSearchEnabled = uiState.webSearchEnabled,
            onToggleReasoning = { viewModel.toggleReasoning() },
            onToggleWebSearch = { viewModel.toggleWebSearch() },
            brandColor = brandColor,
            backdrop = backdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
        )

        // Custom drawer overlay — renders in the SAME composable layer as the main content
        // (ModalNavigationDrawer renders drawerContent in an isolated composition layer which
        // prevents hazeEffect from sampling the hazeSource background). Here both share the
        // Box, so the sidebar's liquidGlass can sample the main content behind it.
        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(280)) { fullWidth -> -fullWidth / 3 },
            exit = fadeOut(animationSpec = tween(180)) +
                slideOutHorizontally(animationSpec = tween(220)) { fullWidth -> -fullWidth / 3 }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            // Swipe left (negative dragAmount) to close
                            if (dragAmount < -40f) {
                                drawerOpen = false
                            }
                        }
                    }
            ) {
                ConversationSidebar(
                    conversations = uiState.conversations,
                    selectedConversationId = uiState.selectedConversationId,
                    searchQuery = uiState.searchQuery,
                    onSearch = viewModel::searchConversations,
                    onSelect = { id ->
                        viewModel.selectConversation(id)
                        drawerOpen = false
                    },
                    onNewChat = {
                        viewModel.newConversation()
                        drawerOpen = false
                    },
                    onPin = viewModel::pinConversation,
                    onArchive = viewModel::archiveConversation,
                    onDelete = viewModel::deleteConversation,
                    brandColor = brandColor,
                    profileAvatar = profile?.avatar,
                    profileName = profile?.let { profileDisplayName(it) },
                    onSettings = {
                        drawerOpen = false
                        navController.navigate(Routes.SETTINGS)
                    },
                    onOpenArchive = {
                        drawerOpen = false
                        navController.navigate(Routes.ARCHIVE)
                    },
                    backdrop = backdrop,
                    agslEnabled = agslEnabled,
                    modifier = Modifier.fillMaxHeight()
                )
                // Tap-to-close scrim on the remaining width
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(1f)
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable { drawerOpen = false }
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
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    agslEnabled: Boolean,
    hasConversation: Boolean,
    profile: Profile?,
    brandColor: Color,
    drawerIsOpen: Boolean,
    onMenuClick: () -> Unit,
    onShuffle: () -> Unit,
    onProfileClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val capsuleShape = RoundedCornerShape(23.dp)
    val capsuleBorder = if (isDark) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.6f)
    // 胶囊 modifier：agslEnabled 用 liquidGlass（折射+模糊），否则半透明背景色 fallback；厚边框+阴影做区分
    val capsuleModifier = if (agslEnabled) {
        Modifier
            .shadow(2.dp, capsuleShape)
            .liquidGlass(
                backdrop = backdrop,
                shape = capsuleShape,
                config = LiquidGlassConfig(
                    refractionHeight = 15.dp,
                    refractionAmount = 12.dp,
                    blurRadius = 4.dp,
                    depthEffect = false,
                    chromaticAberration = 0f,
                ),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
            .border(1.5.dp, capsuleBorder, capsuleShape)
    } else {
        Modifier
            .shadow(2.dp, capsuleShape)
            .clip(capsuleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.75f else 0.85f))
            .border(1.5.dp, capsuleBorder, capsuleShape)
    }

    Row(
        modifier = modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左胶囊：hamburger
        Box(
            modifier = Modifier
                .size(46.dp)
                .then(capsuleModifier),
            contentAlignment = Alignment.Center
        ) {
            IconButton(onClick = onMenuClick) {
                HamburgerIcon(
                    open = drawerIsOpen,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        // 中胶囊：标题
        Box(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .then(capsuleModifier)
                .clickable { if (hasConversation && profile != null) onProfileClick() },
            contentAlignment = Alignment.Center
        ) {
            if (hasConversation && profile != null) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = profile.avatar,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = profileDisplayName(profile),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Yuno",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Seek",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = brandColor
                    )
                }
            }
        }
        // 右胶囊：shuffle
        Box(
            modifier = Modifier
                .size(46.dp)
                .then(capsuleModifier),
            contentAlignment = Alignment.Center
        ) {
            IconButton(onClick = onShuffle) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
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

    // 右下角立绘参数（对齐原版 RN EmptyState：width=min(screenW*0.82,370), height=width*1.55,
    // right:-34, bottom:navBar+142, opacity dark 0.22 / light 0.18）
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val portraitWidth = minOf(screenWidthDp * 0.82f, 370.dp)
    val portraitHeight = portraitWidth * 1.55f
    val portraitAlpha = if (isDark) 0.22f else 0.18f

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
        // 右下角角色立绘（装饰性，bottom-end 对齐后向右/向上偏移，部分溢出屏幕外）
        if (profile != null) {
            AsyncImage(
                model = profile.backgroundImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 34.dp, y = -142.dp)
                    .size(width = portraitWidth, height = portraitHeight)
                    .alpha(portraitAlpha)
            )
        }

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
                            color = brandColor.copy(alpha = 0.25f),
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
