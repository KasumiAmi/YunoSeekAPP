package asia.ownbangdream.yunoseek.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val degradedHint = t("liquidGlassDegradedHint")
    Scaffold(
        topBar = { TopBarWithBack(title = t("settings"), onBack = { navController.popBackStack() }) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // ── 外观 ──
            item { GroupHeader(t("groupAppearance")) }
            item {
                SettingsRow(
                    title = t("theme"),
                    value = settings.themeMode.name,
                    icon = Icons.Filled.DarkMode,
                    onClick = { vm.cycleThemeMode() }
                )
            }
            item { HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp)) }
            item {
                SettingsRow(
                    title = t("language"),
                    value = settings.locale.name,
                    icon = Icons.Filled.Language,
                    onClick = { vm.cycleLocale() }
                )
            }

            // ── 性能 ──
            item { GroupHeader(t("groupPerformance")) }
            item {
                SwitchRow(
                    title = t("liquidGlass"),
                    icon = Icons.Filled.AutoAwesome,
                    checked = settings.liquidGlassEnabled,
                    onToggle = {
                        val turningOn = !settings.liquidGlassEnabled
                        vm.toggleLiquidGlass()
                        if (turningOn && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            scope.launch {
                                snackbarHostState.showSnackbar(degradedHint)
                            }
                        }
                    }
                )
            }

            // ── 对话 ──
            item { GroupHeader(t("groupConversation")) }
            item {
                SettingsRow(
                    title = t("handoff"),
                    icon = Icons.Filled.Sync,
                    onClick = { navController.navigate(Routes.HANDOFF) }
                )
            }
            item { HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp)) }
            item {
                SettingsRow(
                    title = t("archive"),
                    icon = Icons.Filled.Folder,
                    onClick = { navController.navigate(Routes.ARCHIVE) }
                )
            }
            item { HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp)) }
            item {
                SettingsRow(
                    title = t("schedule"),
                    icon = Icons.Filled.DateRange,
                    onClick = { navController.navigate(Routes.SCHEDULE) }
                )
            }

            // ── 关于 ──
            item { GroupHeader(t("groupAbout")) }
            item {
                SettingsRow(
                    title = t("about"),
                    icon = Icons.Filled.Info,
                    onClick = { navController.navigate(Routes.ABOUT) }
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 8.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    value: String = ""
) {
    ListItem(
        headlineContent = {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
        },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = {
            if (value.isNotBlank()) {
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null)
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
        },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = MaterialTheme.colorScheme.secondaryContainer,
                    checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    )
}
