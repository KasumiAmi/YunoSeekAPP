// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/navigation/AppNavHost.kt
package asia.ownbangdream.yunoseek.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import asia.ownbangdream.yunoseek.data.auth.AuthSession

@Composable
fun AppNavHost(
    navController: NavHostController,
    startDestination: String = Routes.CHAT,
    authSession: AuthSession? = null,
    scheduleFinished: Boolean = false,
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
                scheduleFinished = scheduleFinished,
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
