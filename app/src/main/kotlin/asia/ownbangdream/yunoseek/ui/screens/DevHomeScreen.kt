// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/DevHomeScreen.kt
package asia.ownbangdream.yunoseek.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.navigation.Routes

/**
 * 临时开发入口（Phase 5.3）。
 *
 * Phase 5.5 将用真正的 ChatScreen 替换此 Composable。
 * 提供到 About / Licenses / Schedule 的导航按钮以便手测。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevHomeScreen(navController: NavHostController) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(t("appName")) }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Phase 5.3 Dev Home", style = MaterialTheme.typography.titleLarge)
            Button(onClick = { navController.navigate(Routes.ABOUT) }) { Text(t("about")) }
            Button(onClick = { navController.navigate(Routes.LICENSES) }) { Text(t("openSourceLicenses")) }
            Button(onClick = { navController.navigate(Routes.SCHEDULE) }) { Text(t("schedule")) }
            Button(onClick = { navController.navigate(Routes.SETTINGS) }) { Text(t("settings")) }
        }
    }
}
