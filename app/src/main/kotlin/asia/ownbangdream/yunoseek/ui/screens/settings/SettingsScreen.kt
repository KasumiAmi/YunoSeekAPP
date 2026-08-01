package asia.ownbangdream.yunoseek.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavHostController,
    vm: SettingsViewModel = hiltViewModel()
) {
    val settings by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val degradedHint = t("liquidGlassDegradedHint")

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLocaleDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("settings")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t("back")
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // ── 外观 ──
            item { GroupHeader(t("groupAppearance")) }
            item {
                SettingsRow(
                    title = t("theme"),
                    supporting = t("themeDesc"),
                    icon = Icons.Filled.DarkMode,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                t(themeModeKey(settings.themeMode)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = { showThemeDialog = true }
                )
            }
            item { Divider() }
            item {
                SettingsRow(
                    title = t("language"),
                    supporting = t("languageDesc"),
                    icon = Icons.Filled.Language,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                t(localeKey(settings.locale)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = { showLocaleDialog = true }
                )
            }

            // ── 性能 ──
            item { GroupHeader(t("groupPerformance")) }
            item {
                SwitchRow(
                    title = t("liquidGlass"),
                    supporting = t("liquidGlassDesc"),
                    icon = Icons.Filled.AutoAwesome,
                    checked = settings.liquidGlassEnabled,
                    onToggle = {
                        val turningOn = !settings.liquidGlassEnabled
                        vm.toggleLiquidGlass()
                        if (turningOn && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            scope.launch { snackbarHostState.showSnackbar(degradedHint) }
                        }
                    }
                )
            }

            // ── 对话 ──
            item { GroupHeader(t("groupConversation")) }
            item {
                SettingsRow(
                    title = t("handoff"),
                    supporting = t("handoffDesc"),
                    icon = Icons.Filled.Sync,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.HANDOFF) }
                )
            }
            item { Divider() }
            item {
                SettingsRow(
                    title = t("archive"),
                    supporting = t("archiveDesc"),
                    icon = Icons.Filled.Folder,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.ARCHIVE) }
                )
            }
            item { Divider() }
            item {
                SettingsRow(
                    title = t("schedule"),
                    supporting = t("scheduleDesc"),
                    icon = Icons.Filled.DateRange,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.SCHEDULE) }
                )
            }

            // ── 关于 ──
            item { GroupHeader(t("groupAbout")) }
            item {
                SettingsRow(
                    title = t("about"),
                    supporting = t("aboutDesc"),
                    icon = Icons.Filled.Info,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.ABOUT) }
                )
            }
        }
    }

    // ── 主题选择 Dialog ──
    if (showThemeDialog) {
        SelectionDialog(
            title = t("theme"),
            options = ThemeMode.values().toList(),
            selected = settings.themeMode,
            optionLabel = { themeModeKey(it) },
            onSelect = { mode ->
                vm.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    // ── 语言选择 Dialog ──
    if (showLocaleDialog) {
        SelectionDialog(
            title = t("language"),
            options = Locale.values().toList(),
            selected = settings.locale,
            optionLabel = { localeKey(it) },
            onSelect = { locale ->
                vm.setLocale(locale)
                showLocaleDialog = false
            },
            onDismiss = { showLocaleDialog = false }
        )
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, end = 8.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Divider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun Caret() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    supporting: String = "",
    trailing: @Composable () -> Unit = {}
) {
    ListItem(
        headlineContent = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = if (supporting.isNotBlank()) {
            { Text(supporting, style = MaterialTheme.typography.bodyMedium) }
        } else null,
        leadingContent = {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        },
        trailingContent = trailing,
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit,
    supporting: String = ""
) {
    ListItem(
        headlineContent = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = if (supporting.isNotBlank()) {
            { Text(supporting, style = MaterialTheme.typography.bodyMedium) }
        } else null,
        leadingContent = {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
    )
}

@Composable
private fun <T> SelectionDialog(
    title: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) }
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(t(optionLabel(option)))
                    }
                }
            }
        },
        confirmButton = {}
    )
}

private fun themeModeKey(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "themeSystem"
    ThemeMode.LIGHT -> "themeLight"
    ThemeMode.DARK -> "themeDark"
}

private fun localeKey(locale: Locale): String = when (locale) {
    Locale.ZH_CN -> "langZhCn"
    Locale.ZH_HK -> "langZhHk"
    Locale.ZH_TW -> "langZhTw"
    Locale.JA_JP -> "langJaJp"
}
