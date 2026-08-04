package asia.ownbangdream.yunoseek.ui.screens.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.attachment.ImageAttachmentLoader
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.ui.components.AnnouncementBanner
import asia.ownbangdream.yunoseek.ui.components.HamburgerIcon
import asia.ownbangdream.yunoseek.ui.glass.glassCapsule
import asia.ownbangdream.yunoseek.ui.glass.isAgslEnabled
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.profileAccentContentColor
import asia.ownbangdream.yunoseek.ui.profile.profileBio
import asia.ownbangdream.yunoseek.ui.profile.profileDisplayName
import asia.ownbangdream.yunoseek.ui.screens.handoff.HandoffSummaryDialog
import asia.ownbangdream.yunoseek.ui.screens.handoff.HandoffViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.transition.CrossfadeTransition
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    navController: NavHostController,
    viewModel: ChatViewModel = hiltViewModel(),
    authSession: AuthSession? = null,
    onAuthRequest: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val announcementViewModel: AnnouncementViewModel = hiltViewModel()
    val announcementState by announcementViewModel.state.collectAsStateWithLifecycle()
    val handoffViewModel: HandoffViewModel = hiltViewModel()
    val handoffState by handoffViewModel.state.collectAsStateWithLifecycle()
    val backdrop = rememberLayerBackdrop()
    val agslEnabledBase = isAgslEnabled(Build.VERSION.SDK_INT, uiState.liquidGlassEnabled)
    // TopBar 浮在 content 上方（overlay），content 延伸到 TopBar 下方，透明间隙能看到滚动内容
    val topBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 58.dp
    var drawerOpen by remember { mutableStateOf(false) }
    var handoffSummaryVisible by remember { mutableStateOf(false) }
    val scrimInteractionSource = remember { MutableInteractionSource() }
    var profileModalVisible by remember { mutableStateOf(false) }
    var composerText by remember { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf(emptyList<AttachmentDraft>()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val attachmentScope = rememberCoroutineScope()

    LaunchedEffect(handoffSummaryVisible) {
        if (handoffSummaryVisible) {
            handoffViewModel.refreshIp()
        }
    }

    fun appendAttachment(draft: AttachmentDraft?) {
        if (draft == null) {
            Toast.makeText(context, I18n.t("attachmentLoadFailed"), Toast.LENGTH_SHORT).show()
            return
        }
        if (pendingAttachments.size >= ImageAttachmentLoader.MAX_ATTACHMENTS) {
            Toast.makeText(context, I18n.t("attachmentLimit"), Toast.LENGTH_SHORT).show()
            return
        }
        if (pendingAttachments.none { it.id == draft.id }) {
            pendingAttachments = pendingAttachments + draft
        }
    }

    fun copyMessage(text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(I18n.t("copy"), text))
        Toast.makeText(context, I18n.t("copied"), Toast.LENGTH_SHORT).show()
    }

    fun editMessage(message: MessageWithAttachments) {
        composerText = message.message.content
        pendingAttachments = message.attachments.map { attachment ->
            AttachmentDraft(
                id = attachment.id,
                type = attachment.type,
                base64String = attachment.base64String,
                fileName = attachment.fileName,
                mimeType = attachment.mimeType,
                sizeBytes = attachment.sizeBytes
            )
        }
        viewModel.editMessage(message.message.id)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            attachmentScope.launch {
                try {
                    val draft = withContext(Dispatchers.Default) {
                        ImageAttachmentLoader.fromBitmap(bitmap)
                    }
                    appendAttachment(draft)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    appendAttachment(null)
                } finally {
                    bitmap.recycle()
                }
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else Toast.makeText(context, I18n.t("cameraPermissionHint"), Toast.LENGTH_SHORT).show()
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            attachmentScope.launch {
                appendAttachment(ImageAttachmentLoader.fromUri(context, uri))
            }
        }
    }

    fun openCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            cameraLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Announcement polling is tied to the visible ChatScreen lifecycle. This
    // avoids keeping a timer alive after navigation while the ViewModel still
    // owns the data, read state, and request mutex.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                announcementViewModel.refresh()
                delay(30_000L)
            }
        }
    }

    // 主题切换防御：仅 themeMode 切换（light↔dark）会触发 HWUI SkiaOpenGLPipeline::setSurface
    // surface=NULL → 整屏纯黑。根因是 surface/background 大幅变化导致 HWUI 渲染管线剧烈重组。
    //
    // 角色切换（profileKey 变化）只改 primary/secondary/tertiary（衍生自 brandColor HSL），
    // surface/background 是固定常量（ThemeResolver 不随角色变），HWUI 重组程度轻，不触发纯黑 bug。
    //
    // 因此 themeBlocked 仅在 surface 变化时触发（themeMode 切换会改 surface，profileKey 不会），
    // 避免角色切换误伤导致丢主题色/白色矩形/压暗闪烁。
    val surfaceColor = MaterialTheme.colorScheme.surface
    var lastSurfaceColor by remember { mutableStateOf(surfaceColor) }
    var themeBlocked by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(surfaceColor) {
        if (surfaceColor != lastSurfaceColor) {
            themeBlocked = true
            kotlinx.coroutines.delay(800)
            themeBlocked = false
        }
        lastSurfaceColor = surfaceColor
    }
    val agslEnabled = agslEnabledBase && !themeBlocked

    // Push drawer 动画状态（需在 backdropEnabled 之前定义）
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val sidebarWidth = minOf(300.dp, screenWidthDp * 0.8f)
    val sidebarWidthPx = with(LocalDensity.current) { sidebarWidth.toPx() }
    val drawerSlideAnimatable = remember { Animatable(1f) }
    var drawerBackGestureActive by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(drawerOpen, drawerBackGestureActive) {
        if (!drawerBackGestureActive) {
            drawerSlideAnimatable.animateTo(
                targetValue = if (drawerOpen) 0f else 1f,
                animationSpec = tween(if (drawerOpen) 300 else 240)
            )
        }
    }
    val drawerSlide = drawerSlideAnimatable.value
    // 侧栏整个进出动画期间保持同一套 blurGlass 渲染路径。
    // 之前在动画期间切换到半透明纯色，结束后再切回 blurGlass，会造成亮度跳变；
    // 外层 graphicsLayer 还会缓存包含 backdrop 的内容。现在只改变布局 offset，
    // 让侧栏从屏幕外完整滑入，避免 alpha/translationX 包裹 backdrop 消费者。
    val drawerProgressValue = drawerProgress(drawerSlide)
    val backdropEnabled = shouldUseSidebarBackdrop(themeBlocked)

    val profile = uiState.currentProfile
    val brandColor = profile?.themeColorCompose ?: MaterialTheme.colorScheme.primary
    // Compare against the character accent itself. A light pink/yellow can
    // pass a page-level contrast check and still fade into its own capsule.
    val brandContentColor = profileAccentContentColor(
        profile = profile,
        isDark = surfaceColor.luminance() < 0.5f,
        surface = brandColor,
        fallback = MaterialTheme.colorScheme.onSurface
    )
    val isNewConversation = uiState.selectedConversationId == null && uiState.messages.isEmpty()
    val showAnnouncementBanner = AnnouncementVisibility.shouldShow(
        isNewConversation = isNewConversation,
        hasNewArrival = announcementState.hasNewArrival,
        dismissed = announcementState.bannerDismissed
    )
    val announcementBannerHeight = if (
        showAnnouncementBanner && announcementState.announcement != null
    ) {
        48.dp
    } else {
        0.dp
    }

    // Predictive back closes the drawer in sync with the system gesture. On
    // older Android versions this still behaves as a regular back handler.
    PredictiveBackHandler(enabled = drawerOpen) { progress ->
        drawerBackGestureActive = true
        try {
            progress.collect { event ->
                drawerSlideAnimatable.snapTo(drawerSlideForBackProgress(event.progress))
            }
            drawerOpen = false
            drawerSlideAnimatable.snapTo(1f)
        } catch (_: CancellationException) {
            drawerSlideAnimatable.animateTo(0f, animationSpec = tween(180))
        } finally {
            drawerBackGestureActive = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Chat card：drawer 打开时整体右移 sidebarWidth，像多任务卡片一样滑至右侧。
        // 用 Modifier.offset 而非 graphicsLayer.translationX：
        // - offset 改变实际布局位置，layerBackdrop(backdrop) 的 layerCoordinates 同步更新，
        //   TopBar/Composer（与渐变源同在 offset 包裹内，相对位置恒定）采样正确 ✓
        // - graphicsLayer.translationX 只平移渲染输出，不触发 onGloballyPositioned，
        //   layerCoordinates 停留在原始位置，采样到陈旧内容 → 尾影 ✗
        // 侧栏同样使用 offset，避免对包含 backdrop 消费者的整棵子树创建动画 layer。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset {
                    IntOffset(
                        x = ((1f - drawerSlide) * sidebarWidthPx).toInt(),
                        y = 0
                    )
                }
        ) {
        Scaffold(
            // The chat background and overlays must extend behind both system
            // bars. Interactive children apply their own tappableElement/IME
            // protection below.
            contentWindowInsets = chatScaffoldWindowInsets()
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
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
                                locale = uiState.locale,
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
                                reasoningEnabled = uiState.reasoningEnabled,
                                modifier = Modifier.fillMaxSize(),
                                topPadding = topBarHeight + announcementBannerHeight,
                                bottomPadding = 120.dp,
                                onCopy = ::copyMessage,
                                onEdit = ::editMessage,
                                onRetry = viewModel::retryMessage,
                                onSwitchVersion = viewModel::switchMessageVersion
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
            locale = uiState.locale,
            brandColor = brandColor,
            brandContentColor = brandContentColor,
            drawerIsOpen = drawerOpen,
            backdropEnabled = backdropEnabled,
            onMenuClick = { drawerOpen = true },
            onShuffle = viewModel::shuffleProfile,
            onProfileClick = { profileModalVisible = true },
            onScheduleClick = { navController.navigate(Routes.SCHEDULE) }
        )

        if (showAnnouncementBanner) {
            AnnouncementBanner(
                state = announcementState,
                onOpenDetails = announcementViewModel::openDetails,
                onCloseDetails = announcementViewModel::closeDetails,
                onDismiss = announcementViewModel::dismissBanner,
                backdrop = backdrop,
                agslEnabled = agslEnabled,
                backdropEnabled = backdropEnabled,
                accentColor = brandContentColor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topBarHeight)
            )
        }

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
        // windowInsetsPadding(ime)：仅 IME 可见时补偿键盘高度（imePadding + adjustResize 在某些版本双倍消费 IME insets，改用 windowInsetsPadding 规避）。
        Composer(
            text = composerText,
            onTextChange = { composerText = it },
            onSend = {
                if (composerText.isNotBlank() || pendingAttachments.isNotEmpty()) {
                    announcementViewModel.onConversationStarted()
                    viewModel.sendMessage(composerText.trim(), pendingAttachments)
                    composerText = ""
                    pendingAttachments = emptyList()
                }
            },
            onStop = viewModel::stopStreaming,
            isStreaming = uiState.isStreaming,
            reasoningEnabled = uiState.reasoningEnabled,
            webSearchEnabled = uiState.webSearchEnabled,
            onToggleReasoning = { viewModel.toggleReasoning() },
            onToggleWebSearch = { viewModel.toggleWebSearch() },
            brandColor = brandColor,
            brandContrast = brandContentColor,
            agslEnabled = agslEnabled,
            backdrop = backdrop,
            backdropEnabled = backdropEnabled,
            attachments = pendingAttachments,
            onRemoveAttachment = { id ->
                pendingAttachments = pendingAttachments.filterNot { it.id == id }
            },
            onOpenCamera = ::openCamera,
            onOpenGallery = { galleryLauncher.launch("image/*") },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Keep the composer above either the IME or the area where
                // system navigation can intercept touches. In gesture mode
                // tappableElement is zero, so the composer remains immersive.
                .windowInsetsPadding(chatBottomWindowInsets())
        )

        } // close chat card Box

        // 半透明遮罩：盖住聊天窗口做区分，点击或左滑关闭 drawer
        if (drawerOpen || drawerSlide < 0.999f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f * drawerProgressValue))
                    .clickable(
                        enabled = drawerOpen,
                        interactionSource = scrimInteractionSource,
                        indication = null
                    ) { drawerOpen = false }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            if (dragAmount < -40f) {
                                drawerOpen = false
                            }
                        }
                    }
            )
        }

        // 侧边栏：左侧滑入。始终保留在 composition（size 稳定=full）保证 drawBackdrop layer 有效。
        if (drawerOpen || drawerSlide < 0.999f) {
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
                brandContentColor = brandContentColor,
                profileAvatar = profile?.avatar,
                profileName = profile?.let { profileDisplayName(it, uiState.locale) },
                authSession = authSession,
                onSettings = {
                    drawerOpen = false
                    navController.navigate(Routes.SETTINGS)
                },
                onHandoff = {
                    drawerOpen = false
                    handoffSummaryVisible = true
                },
                onAuth = {
                    drawerOpen = false
                    onAuthRequest()
                },
                backdrop = backdrop,
                backdropEnabled = backdropEnabled,
                modifier = Modifier
                    .fillMaxHeight()
                    .offset {
                        IntOffset(
                            drawerOffsetPx(drawerSlide, sidebarWidthPx.roundToInt()),
                            0
                        )
                    }
            )
        }
    }

    // ProfileModal — shown when a profile is active and the user requested it
    profile?.let { p ->
        ProfileModal(
            profile = p,
            visible = profileModalVisible,
            locale = uiState.locale,
            onClose = { profileModalVisible = false }
        )
    }

    if (handoffSummaryVisible) {
        HandoffSummaryDialog(
            state = handoffState,
            onRefreshIp = handoffViewModel::refreshIp,
            onManage = {
                handoffSummaryVisible = false
                navController.navigate(Routes.HANDOFF)
            },
            onDismiss = { handoffSummaryVisible = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    modifier: Modifier = Modifier,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    agslEnabled: Boolean,
    backdropEnabled: Boolean,
    hasConversation: Boolean,
    profile: Profile?,
    locale: Locale,
    brandColor: Color,
    brandContentColor: Color,
    drawerIsOpen: Boolean,
    onMenuClick: () -> Unit,
    onShuffle: () -> Unit,
    onProfileClick: () -> Unit,
    onScheduleClick: () -> Unit
) {
    val capsuleShape = RoundedCornerShape(23.dp)
    val capsuleModifier = Modifier.glassCapsule(
        backdrop = backdrop,
        agslEnabled = agslEnabled,
        backdropEnabled = backdropEnabled,
        shape = capsuleShape
    )

    Row(
        modifier = modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = CHAT_TOP_BAR_HORIZONTAL_PADDING_DP.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(CHAT_TOP_BAR_GAP_DP.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 左胶囊：hamburger
        Box(
            modifier = Modifier
                .size(CHAT_TOP_BAR_SIDE_WIDTH_DP.dp)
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
                        text = profileDisplayName(profile, locale),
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
                        color = brandContentColor
                    )
                }
            }
        }
        // 放送日程胶囊：仅保留图标，位于切换角色按钮左侧
        Box(
            modifier = Modifier
                .size(CHAT_TOP_BAR_SCHEDULE_WIDTH_DP.dp)
                .then(capsuleModifier)
                .clickable(onClick = onScheduleClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = t("schedule"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        // 右胶囊：shuffle
        Box(
            modifier = Modifier
                .size(CHAT_TOP_BAR_SIDE_WIDTH_DP.dp)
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
    locale: Locale,
    welcomeTitle: String,
    brandColor: Color,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 右下角立绘参数（对齐原版 RN EmptyState：width=min(screenW*0.82,370), height=width*1.55,
    // right:-34, bottom:navBar+142, opacity dark 0.22 / light 0.18）
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val portraitWidth = minOf(screenWidthDp * 0.82f, 370.dp)
    val portraitHeight = portraitWidth * 1.55f
    val portraitAlpha = if (isDark) 0.22f else 0.18f
    val context = LocalContext.current
    // 角色切换时立绘/头像 crossfade，避免旧图消失→新图加载之间的空白导致视觉压暗
    val portraitRequest = remember(profile?.backgroundImage) {
        ImageRequest.Builder(context)
            .data(profile?.backgroundImage)
            .crossfade(300)
            .build()
    }
    val avatarRequest = remember(profile?.avatar) {
        ImageRequest.Builder(context)
            .data(profile?.avatar)
            .crossfade(300)
            .build()
    }

    // 主题色背景渐变：对角线（左上 → 右下），用 brandColor 营造与角色立绘呼应的氛围。
    // 之前用 surfaceColor alpha 0.08~0.15 视觉上几乎不可见，改为 brandColor + 更高 alpha 让渐变可感知。
    // 深色模式 alpha 略低（避免压暗立绘），浅色模式略高（避免与背景打架）。
    val gradientAlphaTop = if (isDark) 0.10f else 0.14f
    val gradientAlphaBottom = if (isDark) 0.22f else 0.30f
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        brandColor.copy(alpha = gradientAlphaTop),
                        Color.Transparent,
                        brandColor.copy(alpha = gradientAlphaBottom)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // 右下角角色立绘（装饰性，bottom-end 对齐后向右/向上偏移，部分溢出屏幕外）
        if (profile != null) {
            AsyncImage(
                model = portraitRequest,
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
                    model = avatarRequest,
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
                val tagline = profileBio(profile, locale).tagline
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
