// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/navigation/AppNavHost.kt
package asia.ownbangdream.yunoseek.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import asia.ownbangdream.yunoseek.data.auth.AuthSession

/**
 * 应用导航图（spec 9.1）。
 *
 * Phase 5.5：CHAT(ChatScreen) / ABOUT / LICENSES / SCHEDULE 真实可用；
 * 其余路由暂用占位 Composable，待后续 Phase 接入。
 */
@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: String = Routes.CHAT,
    authSession: AuthSession? = null,
    onAuthRequest: () -> Unit = {},
    isCheckingForUpdate: Boolean = false,
    onCheckForUpdate: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { it / 10 }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(160)) +
                slideOutHorizontally(animationSpec = tween(160)) { -it / 10 }
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { -it / 10 }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(160)) +
                slideOutHorizontally(animationSpec = tween(160)) { it / 10 }
        }
    ) {
        composable(Routes.CHAT) {
            asia.ownbangdream.yunoseek.ui.screens.chat.ChatScreen(
                navController = navController,
                authSession = authSession,
                onAuthRequest = onAuthRequest
            )
        }
        composable(Routes.ABOUT) {
            asia.ownbangdream.yunoseek.ui.screens.about.AboutScreen(
                navController = navController,
                isCheckingForUpdate = isCheckingForUpdate,
                onCheckForUpdate = onCheckForUpdate
            )
        }
        composable(Routes.LICENSES) {
            asia.ownbangdream.yunoseek.ui.screens.licenses.LicensesScreen(navController)
        }
        composable(Routes.SCHEDULE) {
            asia.ownbangdream.yunoseek.ui.screens.schedule.ScheduleScreen(navController)
        }
        composable(Routes.MIGRATION) {
            asia.ownbangdream.yunoseek.ui.screens.migration.MigrationScreen(navController)
        }
        composable(Routes.SETTINGS) {
            asia.ownbangdream.yunoseek.ui.screens.settings.SettingsScreen(navController)
        }
        composable(Routes.ARCHIVE) {
            asia.ownbangdream.yunoseek.ui.screens.archive.ArchiveScreen(navController)
        }
        composable(Routes.HANDOFF) {
            asia.ownbangdream.yunoseek.ui.screens.handoff.HandoffScreen(navController)
        }
    }
}

@Composable
private fun Placeholder(label: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
