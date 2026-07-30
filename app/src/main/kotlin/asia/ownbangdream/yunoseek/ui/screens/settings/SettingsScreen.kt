package asia.ownbangdream.yunoseek.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.TopBarWithBack
import asia.ownbangdream.yunoseek.ui.navigation.Routes

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavHostController,
    vm: SettingsViewModel = hiltViewModel()
) {
    val settings by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = { TopBarWithBack(title = t("settings"), onBack = { navController.popBackStack() }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item { SettingsRow(t("theme"), settings.themeMode.name) { vm.cycleThemeMode() } }
            item { HorizontalDivider() }
            item { SettingsRow(t("language"), settings.locale.name) { vm.cycleLocale() } }
            item { HorizontalDivider() }
            item { SwitchRow(t("deepThought"), settings.reasoningEnabled) { vm.toggleReasoning() } }
            item { HorizontalDivider() }
            item { SwitchRow(t("webSearch"), settings.webSearchEnabled) { vm.toggleWebSearch() } }
            item { HorizontalDivider() }
            item { SettingsRow(t("performanceMode"), settings.performanceMode.name) { vm.cyclePerformanceMode() } }
            item { HorizontalDivider() }
            item { SettingsRow(t("handoff"), "") { navController.navigate(Routes.HANDOFF) } }
            item { HorizontalDivider() }
            item { SettingsRow(t("archive"), "") { navController.navigate(Routes.ARCHIVE) } }
            item { HorizontalDivider() }
            item { SettingsRow(t("schedule"), "") { navController.navigate(Routes.SCHEDULE) } }
            item { HorizontalDivider() }
            item { SettingsRow(t("about"), "") { navController.navigate(Routes.ABOUT) } }
        }
    }
}

@Composable
private fun SettingsRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        if (value.isNotBlank()) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}
