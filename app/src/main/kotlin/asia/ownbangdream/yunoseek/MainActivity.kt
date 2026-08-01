// app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt
package asia.ownbangdream.yunoseek

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import asia.ownbangdream.yunoseek.BuildConfig
import asia.ownbangdream.yunoseek.data.apk.ApkDownloader
import asia.ownbangdream.yunoseek.data.datastore.Settings
import asia.ownbangdream.yunoseek.data.datastore.SettingsRepository
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateInfo
import asia.ownbangdream.yunoseek.data.repository.ApkUpdateRepository
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.ui.navigation.AppNavHost
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.profile.Profiles
import asia.ownbangdream.yunoseek.ui.screens.Splash
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import asia.ownbangdream.yunoseek.ui.theme.YunoSeekTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = Settings())

            // 同步 locale 到 i18n 引擎
            LaunchedEffect(settings.locale) {
                I18n.setLocale(settings.locale)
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

            YunoSeekTheme(
                themeMode = settings.themeMode,
                profileKey = settings.currentProfileKey
            ) {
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

                    Box(modifier = Modifier.fillMaxSize()) {
                        val startDestination = if (settings.firstLaunch) Routes.MIGRATION else Routes.CHAT
                        AppNavHost(navController = navController, startDestination = startDestination)
                        if (showSplash) {
                            val systemDark = isSystemInDarkTheme()
                            val isDark = when (settings.themeMode) {
                                ThemeMode.LIGHT -> false
                                ThemeMode.DARK -> true
                                ThemeMode.SYSTEM -> systemDark
                            }
                            val profile = remember(settings.currentProfileKey) {
                                Profiles.getByKey(settings.currentProfileKey) ?: Profiles.YUNO
                            }
                            Splash(
                                profile = profile,
                                isDark = isDark,
                                locale = settings.locale,
                                onDone = { showSplash = false }
                            )
                        }

                        // APK 更新检查
                        var updateInfo by remember { mutableStateOf<ApkUpdateInfo?>(null) }
                        var showUpdateDialog by remember { mutableStateOf(false) }
                        var downloading by remember { mutableStateOf(false) }

                        LaunchedEffect(Unit) {
                            kotlinx.coroutines.delay(5000)
                            if (!BuildConfig.DEBUG) {
                                try {
                                    val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                                    val info = apkUpdateRepository.checkUpdate(BuildConfig.VERSION_CODE, abi)
                                    if (info.hasUpdate) {
                                        updateInfo = info
                                        showUpdateDialog = true
                                    }
                                } catch (_: Exception) {}
                            }
                        }

                        if (showUpdateDialog && updateInfo != null) {
                            asia.ownbangdream.yunoseek.ui.components.UpdateDialog(
                                latestVersion = updateInfo!!.latestVersion,
                                changelog = updateInfo!!.changelog,
                                forceUpdate = updateInfo!!.forceUpdate,
                                onDownload = {
                                    showUpdateDialog = false
                                    downloading = true
                                },
                                onLater = { showUpdateDialog = false }
                            )
                        }

                        if (downloading) {
                            asia.ownbangdream.yunoseek.ui.components.ApkDownloadOverlay(downloader = apkDownloader)
                            LaunchedEffect(Unit) {
                                val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                                apkDownloader.download(apkUpdateRepository.downloadUrl(abi))
                                if (apkDownloader.state.value.completed) {
                                    try {
                                        val uri = apkDownloader.getApkUri()
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/vnd.android.package-archive")
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        startActivity(intent)
                                    } catch (_: Throwable) {}
                                    downloading = false
                                } else if (apkDownloader.state.value.error != null) {
                                    // Download failed — reset downloading so user can dismiss/retry
                                    downloading = false
                                }
                            }
                        }
                    }
                }
                } // key(themeMode)
            }
        }
    }
}
