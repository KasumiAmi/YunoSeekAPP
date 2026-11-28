// app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt
package asia.ownbangdream.yunoseek

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import asia.ownbangdream.yunoseek.data.apk.createApkInstallIntent
import asia.ownbangdream.yunoseek.data.notification.ScheduleNotificationContract
import asia.ownbangdream.yunoseek.data.notification.notificationOpenRoute
import asia.ownbangdream.yunoseek.data.notification.notificationPermissionPrompt
import asia.ownbangdream.yunoseek.ui.app.AppSessionViewModel
import asia.ownbangdream.yunoseek.ui.components.ApkDownloadOverlay
import asia.ownbangdream.yunoseek.ui.components.AuthAccountDialog
import asia.ownbangdream.yunoseek.ui.components.NotificationPermissionDialog
import asia.ownbangdream.yunoseek.ui.components.UpdateCheckStatus
import asia.ownbangdream.yunoseek.ui.components.UpdateCheckStatusDialog
import asia.ownbangdream.yunoseek.ui.components.UpdateDialog
import asia.ownbangdream.yunoseek.ui.navigation.AppNavHost
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.profile.Profiles
import asia.ownbangdream.yunoseek.ui.screens.Splash
import asia.ownbangdream.yunoseek.ui.theme.LocalAppIsDark
import asia.ownbangdream.yunoseek.ui.theme.YunoSeekTheme
import asia.ownbangdream.yunoseek.ui.theme.systemBarAppearanceFor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val sessionViewModel: AppSessionViewModel by viewModels()
    private val pendingNotificationRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractIntentPayloads(intent)
        enableEdgeToEdge()
        setContent {
            val settings by sessionViewModel.settings.collectAsStateWithLifecycle()
            val authSession by sessionViewModel.authSession.collectAsStateWithLifecycle()
            val authProviders by sessionViewModel.authProviders.collectAsStateWithLifecycle()
            val authError by sessionViewModel.authError.collectAsStateWithLifecycle()
            val claimStatus by sessionViewModel.claimStatus.collectAsStateWithLifecycle()
            val updateState by sessionViewModel.updateState.collectAsStateWithLifecycle()
            val scheduleFinished by sessionViewModel.scheduleFinished.collectAsStateWithLifecycle()

            var showAuthDialog by remember { mutableStateOf(false) }
            var notificationPermissionGranted by remember {
                mutableStateOf(hasNotificationPermission())
            }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                notificationPermissionGranted = granted
            }

            LaunchedEffect(settings.locale) {
                sessionViewModel.syncLocale(settings.locale)
            }

            LaunchedEffect(Unit) {
                this@MainActivity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    notificationPermissionGranted = hasNotificationPermission()
                }
            }

            LaunchedEffect(settings.currentProfileKey, settings.locale, notificationPermissionGranted) {
                sessionViewModel.refreshScheduleNotifications(notificationPermissionGranted)
            }

            LaunchedEffect(settings.handoffToken, authSession?.accountId) {
                if (authSession != null) return@LaunchedEffect
                val token = settings.handoffToken?.trim().orEmpty()
                if (token.isBlank()) return@LaunchedEffect
                this@MainActivity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    delay(8_000L)
                    sessionViewModel.syncGuestForeground(token)
                    while (isActive) {
                        delay(60_000L)
                        sessionViewModel.syncGuestForeground(token)
                    }
                }
            }

            LaunchedEffect(authSession?.accountId) {
                if (authSession == null) return@LaunchedEffect
                this@MainActivity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    delay(8_000L)
                    sessionViewModel.syncAccountForeground()
                    while (isActive) {
                        delay(60_000L)
                        sessionViewModel.syncAccountForeground()
                    }
                }
            }

            LaunchedEffect(Unit) {
                delay(5_000L)
                if (!BuildConfig.DEBUG) {
                    val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                    sessionViewModel.runUpdateCheck(manual = false, abi = abi)
                }
            }

            YunoSeekTheme(
                themeMode = settings.themeMode,
                profileKey = settings.currentProfileKey,
                dynamicColor = settings.dynamicColorEnabled
            ) {
                val appIsDark = LocalAppIsDark.current
                val systemBarAppearance = systemBarAppearanceFor(appIsDark)
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = systemBarAppearance.lightStatusBarIcons
                        isAppearanceLightNavigationBars = systemBarAppearance.lightNavigationBarIcons
                    }
                }

                // Keep NavHost and screen drafts intact across theme changes.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    var showSplash by remember { mutableStateOf(true) }
                    var showNotificationPermissionDialog by remember { mutableStateOf(false) }
                    val currentProfile = remember(settings.currentProfileKey) {
                        Profiles.getByKey(settings.currentProfileKey) ?: Profiles.YUNO
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        LaunchedEffect(navController) {
                            pendingNotificationRoute
                                .filterNotNull()
                                .collect { route ->
                                    navController.navigate(route) { launchSingleTop = true }
                                    pendingNotificationRoute.value = null
                                }
                        }

                        LaunchedEffect(
                            showSplash,
                            settings.notificationPermissionPromptShown,
                            notificationPermissionGranted
                        ) {
                            showNotificationPermissionDialog =
                                !showSplash &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !notificationPermissionGranted &&
                                    !settings.notificationPermissionPromptShown
                        }

                        AppNavHost(
                            navController = navController,
                            startDestination = Routes.CHAT,
                            authSession = authSession,
                            scheduleFinished = scheduleFinished,
                            onAuthRequest = { showAuthDialog = true },
                            isCheckingForUpdate = updateState.updateCheckStatus == UpdateCheckStatus.CHECKING,
                            onCheckForUpdate = {
                                val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                                sessionViewModel.runUpdateCheck(manual = true, abi = abi)
                            }
                        )

                        if (showSplash) {
                            Splash(
                                profile = currentProfile,
                                isDark = appIsDark,
                                locale = settings.locale,
                                onDone = { showSplash = false }
                            )
                        }

                        if (showNotificationPermissionDialog) {
                            NotificationPermissionDialog(
                                profile = currentProfile,
                                copy = notificationPermissionPrompt(
                                    profileKey = currentProfile.key,
                                    locale = settings.locale
                                ),
                                onConfirm = {
                                    showNotificationPermissionDialog = false
                                    sessionViewModel.markNotificationPermissionPromptShown()
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    }
                                },
                                onDismiss = {
                                    showNotificationPermissionDialog = false
                                    sessionViewModel.markNotificationPermissionPromptShown()
                                }
                            )
                        }

                        if (showAuthDialog) {
                            AuthAccountDialog(
                                session = authSession,
                                providers = authProviders,
                                error = authError,
                                handoffToken = settings.handoffToken,
                                claimStatus = claimStatus,
                                onLogin = { provider ->
                                    sessionViewModel.buildAuthLoginUrl(provider.id)?.let { url ->
                                        runCatching {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    }
                                },
                                onLogout = sessionViewModel::logout,
                                onRetry = sessionViewModel::refreshAuthAndRetry,
                                onClaimHandoff = sessionViewModel::claimHandoff,
                                onDismiss = {
                                    sessionViewModel.clearClaimStatus()
                                    showAuthDialog = false
                                }
                            )
                        }

                        val updateInfo = updateState.updateInfo
                        if (updateState.showUpdateDialog && updateInfo != null) {
                            UpdateDialog(
                                latestVersion = updateInfo.latestVersion,
                                changelog = updateInfo.changelog,
                                forceUpdate = updateInfo.forceUpdate,
                                releaseUrl = updateInfo.githubReleaseUrl,
                                onDownload = sessionViewModel::startApkDownload,
                                onLater = sessionViewModel::skipUpdateDialog
                            )
                        }

                        if (updateState.showUpdateStatusDialog) {
                            UpdateCheckStatusDialog(
                                status = updateState.updateCheckStatus,
                                onDismiss = sessionViewModel::dismissUpdateStatusDialog,
                                onRetry = {
                                    sessionViewModel.dismissUpdateStatusDialog()
                                    val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                                    sessionViewModel.runUpdateCheck(manual = true, abi = abi)
                                }
                            )
                        }

                        if (updateState.downloading) {
                            val downloader = sessionViewModel.apkDownloader
                            ApkDownloadOverlay(
                                downloader = downloader,
                                onRetry = sessionViewModel::retryApkDownload,
                                onDismiss = sessionViewModel::dismissApkDownload
                            )
                            LaunchedEffect(updateState.downloading, updateState.downloadAttempt) {
                                if (!updateState.downloading) return@LaunchedEffect
                                val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                                val expectedVersionCode = updateInfo?.latestVersionCode
                                if (expectedVersionCode == null) {
                                    downloader.reportError("Missing expected APK version")
                                    return@LaunchedEffect
                                }
                                downloader.download(
                                    url = sessionViewModel.apkDownloadUrl(abi),
                                    expectedVersionCode = expectedVersionCode
                                )
                                if (downloader.state.value.completed) {
                                    try {
                                        val intent = createApkInstallIntent(downloader.getApkUri())
                                        if (intent.resolveActivity(packageManager) == null) {
                                            downloader.reportError("No APK installer is available")
                                        } else {
                                            startActivity(intent)
                                            sessionViewModel.dismissApkDownload()
                                        }
                                    } catch (error: Throwable) {
                                        downloader.reportError(
                                            error.message ?: "Unable to open APK installer"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIntentPayloads(intent)
    }

    private fun extractIntentPayloads(intent: Intent?) {
        notificationOpenRoute(intent)?.let { route ->
            pendingNotificationRoute.value = route
            intent?.removeExtra(ScheduleNotificationContract.EXTRA_OPEN_SCHEDULE)
        }
        val data = intent?.data ?: return
        intent.data = null
        setIntent(intent)
        sessionViewModel.handleAuthCallbackUri(data)
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
}
