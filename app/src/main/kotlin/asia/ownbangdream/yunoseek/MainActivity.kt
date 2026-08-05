// app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt
package asia.ownbangdream.yunoseek

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import asia.ownbangdream.yunoseek.BuildConfig
import asia.ownbangdream.yunoseek.data.apk.ApkDownloader
import asia.ownbangdream.yunoseek.data.apk.createApkInstallIntent
import asia.ownbangdream.yunoseek.data.auth.AuthProviderLaunch
import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.AuthSessionRepository
import asia.ownbangdream.yunoseek.data.auth.AuthSyncCoordinator
import asia.ownbangdream.yunoseek.data.auth.availableProviders
import asia.ownbangdream.yunoseek.data.auth.parseAuthCallback
import asia.ownbangdream.yunoseek.data.auth.toAuthSession
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.handoff.HandoffBootstrap
import asia.ownbangdream.yunoseek.data.handoff.HandoffSyncCoordinator
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateInfo
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateRepository
import asia.ownbangdream.yunoseek.data.repository.shouldShowApkUpdate
import asia.ownbangdream.yunoseek.data.repository.shouldShowManualApkUpdate
import asia.ownbangdream.yunoseek.data.repository.ScheduleRepository
import asia.ownbangdream.yunoseek.data.notification.ScheduleNotificationScheduler
import asia.ownbangdream.yunoseek.data.notification.ScheduleNotificationContract
import asia.ownbangdream.yunoseek.data.notification.notificationOpenRoute
import asia.ownbangdream.yunoseek.data.notification.nextScheduleNotificationPlan
import asia.ownbangdream.yunoseek.data.notification.notificationPermissionPrompt
import asia.ownbangdream.yunoseek.data.remote.api.AuthApi
import asia.ownbangdream.yunoseek.data.remote.dto.AuthProviderDto
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.ui.components.AuthAccountDialog
import asia.ownbangdream.yunoseek.ui.components.NotificationPermissionDialog
import asia.ownbangdream.yunoseek.ui.components.UpdateCheckStatus
import asia.ownbangdream.yunoseek.ui.components.UpdateCheckStatusDialog
import asia.ownbangdream.yunoseek.ui.navigation.AppNavHost
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.profile.Profiles
import asia.ownbangdream.yunoseek.ui.screens.Splash
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import asia.ownbangdream.yunoseek.ui.theme.YunoSeekTheme
import asia.ownbangdream.yunoseek.ui.theme.systemBarAppearanceFor
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filterNotNull

/**
 * 单 Activity 入口（spec 9.1）。
 *
 * 观察 SettingsRepository.settingsFlow，应用主题与 i18n，
 * 承载 AppSplash overlay + AppNavHost。
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var apkUpdateRepository: ApkUpdateRepository

    @Inject
    lateinit var apkDownloader: ApkDownloader

    @Inject
    lateinit var handoffBootstrap: HandoffBootstrap

    @Inject
    lateinit var handoffSyncCoordinator: HandoffSyncCoordinator

    @Inject
    lateinit var authApi: AuthApi

    @Inject
    lateinit var authSessionRepository: AuthSessionRepository

    @Inject
    lateinit var authSyncCoordinator: AuthSyncCoordinator

    @Inject
    lateinit var scheduleRepository: ScheduleRepository

    @Inject
    lateinit var scheduleNotificationScheduler: ScheduleNotificationScheduler

    private val consumedAuthTickets = mutableSetOf<String>()
    private val pendingNotificationRoute = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notificationOpenRoute(intent)?.let { route ->
            pendingNotificationRoute.value = route
            intent?.removeExtra(ScheduleNotificationContract.EXTRA_OPEN_SCHEDULE)
        }
        consumeAuthCallbackIntent(intent)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = Settings())
            val authSession by authSessionRepository.session
                .collectAsStateWithLifecycle(initialValue = null)
            val authError by authSessionRepository.lastError.collectAsStateWithLifecycle()
            var authProviders by remember { mutableStateOf<List<AuthProviderDto>>(emptyList()) }
            var showAuthDialog by remember { mutableStateOf(false) }
            var notificationPermissionGranted by remember {
                mutableStateOf(hasNotificationPermission())
            }
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                notificationPermissionGranted = granted
            }

            LaunchedEffect(Unit) {
                authProviders = runCatching { authApi.getConfig().availableProviders() }
                    .getOrDefault(emptyList())
            }

            // 同步 locale 到 i18n 引擎
            LaunchedEffect(settings.locale) {
                I18n.setLocale(settings.locale)
            }

            LaunchedEffect(Unit) {
                this@MainActivity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    notificationPermissionGranted = hasNotificationPermission()
                }
            }

            LaunchedEffect(
                settings.currentProfileKey,
                settings.locale,
                notificationPermissionGranted
            ) {
                if (!notificationPermissionGranted) return@LaunchedEffect
                val schedule = try {
                    scheduleRepository.getAnimeSchedule()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    return@LaunchedEffect
                }
                nextScheduleNotificationPlan(
                    nowMs = System.currentTimeMillis(),
                    schedule = schedule,
                    profileKey = settings.currentProfileKey,
                    locale = settings.locale
                )?.let { plan ->
                    runCatching { scheduleNotificationScheduler.schedule(plan) }
                }
            }

            LaunchedEffect(Unit) {
                if (settings.firstLaunch || settings.handoffToken.isNullOrBlank()) {
                    if (settings.firstLaunch) {
                        settingsRepository.setFirstLaunch(false)
                    }
                    handoffBootstrap.ensureToken()
                }
            }

            // Keep cross-device chat state synchronized while the app is in
            // the foreground. The first attempt is delayed so startup and
            // splash rendering are not competing with the initial network
            // requests; repeatOnLifecycle cancels the loop when backgrounded.
            LaunchedEffect(settings.handoffToken, authSession?.accountId) {
                if (authSession != null) return@LaunchedEffect
                val token = settings.handoffToken?.trim().orEmpty()
                if (token.isBlank()) return@LaunchedEffect
                val effectScope = this
                val resumeObserver = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        effectScope.launch {
                            handoffSyncCoordinator.syncIfReady(token)
                        }
                    }
                }
                lifecycle.addObserver(resumeObserver)
                try {
                    this@MainActivity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        delay(8_000L)
                        handoffSyncCoordinator.syncIfReady(token)
                        while (isActive) {
                            delay(60_000L)
                            handoffSyncCoordinator.syncIfReady(token)
                        }
                    }
                } finally {
                    lifecycle.removeObserver(resumeObserver)
                }
            }

            // Authenticated users use the same account snapshot merge endpoint
            // as the Web client; guest users keep the existing handoff loop.
            LaunchedEffect(authSession?.accountId) {
                if (authSession == null) return@LaunchedEffect
                this@MainActivity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    delay(8_000L)
                    authSyncCoordinator.syncIfReady()
                    while (isActive) {
                        delay(60_000L)
                        authSyncCoordinator.syncIfReady()
                    }
                }
            }

            // 主题切换提示：themeMode 变化时 Toast 提示用户 UI 正在重启
            // （key(themeMode) 会丢弃整个 Compose subtree 重建，视觉上有闪烁，提示用户属于预期）
            // 注意：collectAsStateWithLifecycle 的 initialValue=Settings() 会在首次组合后
            // 被真实 flow 值替换，因此首次发射必须跳过，否则用户每次冷启动都会看到提示。
            var prevThemeMode by remember { mutableStateOf<ThemeMode?>(null) }
            LaunchedEffect(settings.themeMode) {
                val prev = prevThemeMode
                prevThemeMode = settings.themeMode
                if (prev != null && prev != settings.themeMode) {
                    // 此处处于 LaunchedEffect 协程，不可调用 @Composable 的 t()，
                    // 直接用非 Composable 的 I18n.t()（locale 已由上面的 LaunchedEffect(settings.locale) 同步）
                    Toast.makeText(
                        this@MainActivity,
                        I18n.t("themeApplying"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            val appIsDark = when (settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val systemBarAppearance = systemBarAppearanceFor(appIsDark)

            YunoSeekTheme(
                themeMode = settings.themeMode,
                profileKey = settings.currentProfileKey
            ) {
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = systemBarAppearance.lightStatusBarIcons
                        isAppearanceLightNavigationBars = systemBarAppearance.lightNavigationBarIcons
                    }
                }
                // 主题切换防御：HWUI 在 RenderEffect 活跃时重建渲染管线会导致
                // SkiaOpenGLPipeline::setSurface: surface=NULL → 永久黑屏（OPPO ColorOS HWUI bug）。
                // 用 key(themeMode) 强制主题切换时丢弃整个 Compose subtree（含所有 RenderNode/RenderEffect），
                // 让 HWUI 干净重建，避免旧 RenderEffect 残留导致新 pipeline 无法 attach surface。
                androidx.compose.runtime.key(settings.themeMode) {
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
                                    navController.navigate(route) {
                                        launchSingleTop = true
                                    }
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

                        var updateInfo by remember { mutableStateOf<ApkUpdateInfo?>(null) }
                        var showUpdateDialog by remember { mutableStateOf(false) }
                        var showUpdateStatusDialog by remember { mutableStateOf(false) }
                        var downloading by remember { mutableStateOf(false) }
                        var downloadAttempt by remember { mutableStateOf(0) }
                        var updateCheckStatus by remember { mutableStateOf(UpdateCheckStatus.IDLE) }

                        val runUpdateCheck: (Boolean) -> Unit = { manual ->
                            if (updateCheckStatus != UpdateCheckStatus.CHECKING) {
                                updateCheckStatus = UpdateCheckStatus.CHECKING
                                showUpdateStatusDialog = false
                                showUpdateDialog = false
                                updateInfo = null
                                lifecycleScope.launch {
                                    try {
                                        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                                        val info = apkUpdateRepository.checkUpdate(BuildConfig.VERSION_CODE, abi)
                                        val shouldShow = if (manual) {
                                            shouldShowManualApkUpdate(info)
                                        } else {
                                            shouldShowApkUpdate(info, settings.skippedApkVersionCode)
                                        }
                                        if (shouldShow) {
                                            updateInfo = info
                                            updateCheckStatus = UpdateCheckStatus.IDLE
                                            showUpdateDialog = true
                                        } else if (manual) {
                                            updateCheckStatus = UpdateCheckStatus.UP_TO_DATE
                                            showUpdateStatusDialog = true
                                        } else {
                                            updateCheckStatus = UpdateCheckStatus.IDLE
                                        }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        updateCheckStatus = if (manual) {
                                            UpdateCheckStatus.FAILED
                                        } else {
                                            UpdateCheckStatus.IDLE
                                        }
                                        showUpdateStatusDialog = manual
                                    }
                                }
                            }
                        }

                        val startDestination = Routes.CHAT
                        AppNavHost(
                            navController = navController,
                            startDestination = startDestination,
                            authSession = authSession,
                            onAuthRequest = { showAuthDialog = true },
                            isCheckingForUpdate = updateCheckStatus == UpdateCheckStatus.CHECKING,
                            onCheckForUpdate = { runUpdateCheck(true) }
                        )
                        if (showSplash) {
                            val systemDark = isSystemInDarkTheme()
                            val isDark = when (settings.themeMode) {
                                ThemeMode.LIGHT -> false
                                ThemeMode.DARK -> true
                                ThemeMode.SYSTEM -> systemDark
                            }
                            Splash(
                                profile = currentProfile,
                                isDark = isDark,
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
                                    lifecycleScope.launch {
                                        settingsRepository.setNotificationPermissionPromptShown(true)
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    }
                                },
                                onDismiss = {
                                    showNotificationPermissionDialog = false
                                    lifecycleScope.launch {
                                        settingsRepository.setNotificationPermissionPromptShown(true)
                                    }
                                }
                            )
                        }

                        if (showAuthDialog) {
                            AuthAccountDialog(
                                session = authSession,
                                providers = authProviders,
                                error = authError,
                                onLogin = { provider ->
                                    AuthProviderLaunch
                                        .buildLoginUrl(AuthProviderLaunch.DEFAULT_BASE_URL, provider.id)
                                        ?.let { url ->
                                            runCatching {
                                                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                                            }
                                        }
                                },
                                onLogout = {
                                    lifecycleScope.launch {
                                        runCatching { authApi.logout() }
                                        authSessionRepository.clear()
                                        authSessionRepository.clearError()
                                    }
                                },
                                onRetry = {
                                    authSessionRepository.clearError()
                                    lifecycleScope.launch {
                                        authProviders = runCatching { authApi.getConfig().availableProviders() }
                                            .getOrDefault(emptyList())
                                        if (authSession != null) {
                                            runCatching { authApi.getMe().account }
                                                .getOrNull()
                                                ?.let { authSessionRepository.updateAccount(it) }
                                        }
                                    }
                                },
                                onDismiss = { showAuthDialog = false }
                            )
                        }

                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(5000)
                            if (!BuildConfig.DEBUG) {
                                runUpdateCheck(false)
                            }
                        }

                        if (showUpdateDialog && updateInfo != null) {
                            asia.ownbangdream.yunoseek.ui.components.UpdateDialog(
                                latestVersion = updateInfo!!.latestVersion,
                                changelog = updateInfo!!.changelog,
                                forceUpdate = updateInfo!!.forceUpdate,
                                releaseUrl = updateInfo!!.githubReleaseUrl,
                                onDownload = {
                                    showUpdateDialog = false
                                    downloading = true
                                    downloadAttempt += 1
                                },
                                onLater = {
                                    updateInfo?.latestVersionCode?.let { versionCode ->
                                        lifecycleScope.launch {
                                            settingsRepository.setSkippedApkVersionCode(versionCode)
                                        }
                                    }
                                    showUpdateDialog = false
                                }
                            )
                        }

                        if (showUpdateStatusDialog) {
                            UpdateCheckStatusDialog(
                                status = updateCheckStatus,
                                onDismiss = {
                                    showUpdateStatusDialog = false
                                    updateCheckStatus = UpdateCheckStatus.IDLE
                                },
                                onRetry = {
                                    showUpdateStatusDialog = false
                                    runUpdateCheck(true)
                                }
                            )
                        }

                        if (downloading) {
                            asia.ownbangdream.yunoseek.ui.components.ApkDownloadOverlay(
                                downloader = apkDownloader,
                                onRetry = { downloadAttempt += 1 },
                                onDismiss = { downloading = false }
                            )
                            LaunchedEffect(downloading, downloadAttempt) {
                                if (!downloading) return@LaunchedEffect
                                val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                                val expectedVersionCode = updateInfo?.latestVersionCode
                                if (expectedVersionCode == null) {
                                    apkDownloader.reportError("Missing expected APK version")
                                    return@LaunchedEffect
                                }
                                apkDownloader.download(
                                    url = apkUpdateRepository.downloadUrl(abi),
                                    expectedVersionCode = expectedVersionCode
                                )
                                if (apkDownloader.state.value.completed) {
                                    try {
                                        val uri = apkDownloader.getApkUri()
                                        val intent = createApkInstallIntent(uri)
                                        if (intent.resolveActivity(packageManager) == null) {
                                            apkDownloader.reportError("No APK installer is available")
                                        } else {
                                            startActivity(intent)
                                            downloading = false
                                        }
                                    } catch (error: Throwable) {
                                        apkDownloader.reportError(
                                            error.message ?: "Unable to open APK installer"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                } // key(themeMode)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notificationOpenRoute(intent)?.let { route ->
            intent.removeExtra(ScheduleNotificationContract.EXTRA_OPEN_SCHEDULE)
            pendingNotificationRoute.value = route
        }
        consumeAuthCallbackIntent(intent)
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    private fun consumeAuthCallbackIntent(intent: Intent?) {
        val data = intent?.data ?: return
        // Clear the one-use ticket from the Activity intent before starting
        // asynchronous work so recreation/onNewIntent cannot replay it.
        intent.data = null
        setIntent(intent)
        val callback = parseAuthCallback(data) ?: return
        if (!consumedAuthTickets.add(callback.ticket)) return

        lifecycleScope.launch {
            try {
                val response = authApi.exchangeMobileTicket(callback.ticket)
                val session: AuthSession = response.toAuthSession()
                    ?: throw IllegalStateException("Authentication response is incomplete")
                authSessionRepository.save(session)
                authSessionRepository.clearError()
                authSyncCoordinator.syncIfReady()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // Keep the error in memory for the optional settings dialog and
                // allow a newly issued ticket to be tried again.
                consumedAuthTickets.remove(callback.ticket)
                authSessionRepository.setError("登录失败，请返回设置后重试。")
            }
        }
    }
}
