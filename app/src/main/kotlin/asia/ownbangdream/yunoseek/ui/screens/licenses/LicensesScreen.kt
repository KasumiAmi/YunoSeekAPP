// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/licenses/LicensesScreen.kt
package asia.ownbangdream.yunoseek.ui.screens.licenses

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.OverlayScaffold
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.util.withContext

/**
 * 许可页（spec 9.6）。
 *
 * 使用 aboutlibraries Compose 的 [LibrariesContainer]，读取
 * 由 `com.mikepenz.aboutlibraries.plugin.android` 生成的 res/raw/aboutlibraries.json。
 */
@Composable
fun LicensesScreen(navController: NavHostController) {
    OverlayScaffold(
        title = t("openSourceLicenses"),
        onBack = { navController.popBackStack() }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            Text(
                text = t("licensesIntro"),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(
                    start = 16.dp,
                    top = padding.calculateTopPadding() + 12.dp,
                    end = 16.dp,
                    bottom = 12.dp
                )
            )
            val context = LocalContext.current
            val libraries = remember {
                Libs.Builder().withContext(context).build()
            }
            LibrariesContainer(
                libraries = libraries,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}
