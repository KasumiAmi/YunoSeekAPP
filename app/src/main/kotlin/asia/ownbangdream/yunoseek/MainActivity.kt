// app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt
package asia.ownbangdream.yunoseek

import android.os.Bundle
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

            YunoSeekTheme(
                themeMode = settings.themeMode,
                profileKey = settings.currentProfileKey
            ) {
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
            }
        }
    }
}
