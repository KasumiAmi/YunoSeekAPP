package asia.ownbangdream.yunoseek.ui.screens.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.data.attachment.AttachmentDraft
import asia.ownbangdream.yunoseek.data.attachment.AttachmentFileStore
import asia.ownbangdream.yunoseek.data.attachment.ImageAttachmentLoader
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.local.entity.MessageWithAttachments
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.ui.components.AnnouncementBanner
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.profile.profileDisplayName
import asia.ownbangdream.yunoseek.ui.screens.handoff.HandoffSummaryDialog
import asia.ownbangdream.yunoseek.ui.screens.handoff.HandoffViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatScreen(
    navController: NavHostController,
    viewModel: ChatViewModel = hiltViewModel(),
    authSession: AuthSession? = null,
    scheduleFinished: Boolean = false,
    onAuthRequest: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val announcementViewModel: AnnouncementViewModel = hiltViewModel()
    val announcementState by announcementViewModel.state.collectAsStateWithLifecycle()
    val handoffViewModel: HandoffViewModel = hiltViewModel()
    val handoffState by handoffViewModel.state.collectAsStateWithLifecycle()

    val topBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 58.dp
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var handoffSummaryVisible by remember { mutableStateOf(false) }
    var profileModalVisible by remember { mutableStateOf(false) }
    var composerText by remember { mutableStateOf("") }
    var pendingAttachments by remember { mutableStateOf(emptyList<AttachmentDraft>()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val attachmentScope = rememberCoroutineScope()
    val attachmentFileStore = remember(context) { AttachmentFileStore(context.applicationContext) }

    LaunchedEffect(drawerState.isOpen) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(handoffSummaryVisible) {
        if (handoffSummaryVisible) {
            handoffViewModel.refreshIp()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        drawerScope.launch { drawerState.close() }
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
                sizeBytes = attachment.sizeBytes,
                localPath = attachment.localPath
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
                    val draft = withContext(Dispatchers.IO) {
                        ImageAttachmentLoader.fromBitmapToStore(
                            bitmap = bitmap,
                            fileStore = attachmentFileStore
                        )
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
                appendAttachment(
                    ImageAttachmentLoader.fromUri(
                        context = context,
                        uri = uri,
                        fileStore = attachmentFileStore
                    )
                )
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

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                announcementViewModel.refresh()
                delay(30_000L)
            }
        }
    }

    val profile = uiState.currentProfile
    val isNewConversation = uiState.selectedConversationId == null && uiState.messages.isEmpty()
    val showAnnouncementBanner = AnnouncementVisibility.shouldShow(
        isNewConversation = isNewConversation,
        hasNewArrival = announcementState.hasNewArrival,
        dismissed = announcementState.bannerDismissed
    )
    val announcementBannerHeight = if (
        showAnnouncementBanner && announcementState.announcement != null
    ) {
        50.dp
    } else {
        0.dp
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ConversationSidebar(
                conversations = uiState.conversations,
                selectedConversationId = uiState.selectedConversationId,
                searchQuery = uiState.searchQuery,
                locale = uiState.locale,
                onSearch = viewModel::searchConversations,
                onSelect = { id ->
                    viewModel.selectConversation(id)
                    drawerScope.launch { drawerState.close() }
                },
                onNewChat = {
                    viewModel.newConversation()
                    drawerScope.launch { drawerState.close() }
                },
                onPin = viewModel::pinConversation,
                onArchive = viewModel::archiveConversation,
                onDelete = viewModel::deleteConversation,
                profileAvatar = profile?.avatar,
                profileName = profile?.let { profileDisplayName(it, uiState.locale) },
                authSession = authSession,
                onSettings = {
                    drawerScope.launch { drawerState.close() }
                    navController.navigate(Routes.SETTINGS)
                },
                onHandoff = {
                    drawerScope.launch { drawerState.close() }
                    handoffSummaryVisible = true
                },
                onAuth = {
                    drawerScope.launch { drawerState.close() }
                    onAuthRequest()
                },
                drawerOpen = drawerState.isOpen
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Scaffold(
                contentWindowInsets = chatScaffoldWindowInsets(),
                containerColor = MaterialTheme.colorScheme.surface
            ) { _ ->
                Column(modifier = Modifier.fillMaxSize()) {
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

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (uiState.selectedConversationId == null) {
                            ChatEmptyState(
                                profile = profile,
                                locale = uiState.locale,
                                welcomeTitle = uiState.welcomeTitle,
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
                                bottomPadding = 124.dp,
                                onCopy = ::copyMessage,
                                onEdit = ::editMessage,
                                onRetry = viewModel::retryMessage,
                                onSwitchVersion = viewModel::switchMessageVersion
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topBarHeight)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                Color.Transparent
                            )
                        )
                    )
            )

            ChatTopBar(
                modifier = Modifier.align(Alignment.TopCenter),
                hasConversation = uiState.selectedConversationId != null,
                profile = profile,
                locale = uiState.locale,
                drawerIsOpen = drawerState.isOpen,
                showScheduleButton = !scheduleFinished,
                onMenuClick = { drawerScope.launch { drawerState.open() } },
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
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = topBarHeight)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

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
                reasoningEffort = uiState.reasoningEffort,
                webSearchEnabled = uiState.webSearchEnabled,
                onToggleReasoning = { viewModel.toggleReasoning() },
                onSelectReasoningEffort = viewModel::setReasoningEffort,
                onToggleWebSearch = { viewModel.toggleWebSearch() },
                attachments = pendingAttachments,
                onRemoveAttachment = { id ->
                    pendingAttachments = pendingAttachments.filterNot { it.id == id }
                },
                onOpenCamera = ::openCamera,
                onOpenGallery = { galleryLauncher.launch("image/*") },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(chatBottomWindowInsets())
            )
        }
    }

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
