// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt
package asia.ownbangdream.yunoseek.ui.screens.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.BuildConfig
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.TopBarWithBack
import asia.ownbangdream.yunoseek.ui.navigation.Routes

private const val GITHUB_URL = "https://github.com/ownbangdream/yunoseek"
private const val DEVELOPER = "ownbangdream"

/**
 * 关于页（spec 9.6）：应用名 + 版本号 + 开发者信息 + GitHub 链接 + 跳转许可页。
 */
@Composable
fun AboutScreen(navController: NavHostController) {
    Scaffold(
        topBar = {
            TopBarWithBack(title = t("about"), onBack = { navController.popBackStack() })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Text(text = t("appName"), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "${t("version")}: ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
            Text(
                text = "© 2026 $DEVELOPER",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )

            val context = LocalContext.current
            Button(onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }) {
                Text("GitHub")
            }

            Button(onClick = { navController.navigate(Routes.LICENSES) }) {
                Text(t("openSourceLicenses"))
            }
        }
    }
}
