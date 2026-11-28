package asia.ownbangdream.yunoseek.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.AuthAccountCard
import asia.ownbangdream.yunoseek.ui.components.AuthAccountDialog
import asia.ownbangdream.yunoseek.ui.components.GroupedItemPosition
import asia.ownbangdream.yunoseek.ui.components.GroupedListRow
import asia.ownbangdream.yunoseek.ui.components.OverlayScaffold
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavHostController,
    vm: SettingsViewModel = hiltViewModel()
) {
    val settings by vm.state.collectAsStateWithLifecycle()
    val modelUsage by vm.modelUsage.collectAsStateWithLifecycle()
    val authSession by vm.authSession.collectAsStateWithLifecycle()
    val authProviders by vm.authProviders.collectAsStateWithLifecycle()
    val authError by vm.authError.collectAsStateWithLifecycle()
    val claimStatus by vm.claimStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val dynamicUnsupportedHint = t("dynamicColorUnsupported")
    val lifecycleOwner = LocalLifecycleOwner.current

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLocaleDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var notificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            vm.refreshModelUsage()
            vm.refreshAuth()
            while (isActive) {
                delay(5 * 60 * 1000L)
                vm.refreshModelUsage()
            }
        }
    }

    OverlayScaffold(
        title = t("settings"),
        onBack = { navController.popBackStack() },
        snackbarHostState = snackbarHostState,
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding()),
            contentPadding = PaddingValues(top = padding.calculateTopPadding())
        ) {
            item {
                TokenUsageCard(
                    state = modelUsage,
                    onRefresh = vm::refreshModelUsage,
                    locale = settings.locale,
                    onMeasureLatency = vm::measureLatency,
                    modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                )
            }
            item {
                AuthAccountCard(
                    session = authSession,
                    onClick = { showAuthDialog = true },
                    onLogout = vm::logout,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            // ── 外观 ──
            item { GroupHeader(t(settingsSectionFor(SettingsPreference.THEME).titleKey)) }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = t("theme"),
                        supporting = t("themeDesc"),
                        icon = Icons.Filled.DarkMode,
                        position = GroupedItemPosition.TOP,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    t(themeModeKey(settings.themeMode)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Caret()
                            }
                        },
                        onClick = { showThemeDialog = true }
                    )
                    SettingsRow(
                        title = t("dynamicColor"),
                        supporting = t("dynamicColorDesc"),
                        icon = Icons.Filled.Palette,
                        position = GroupedItemPosition.BOTTOM,
                        trailing = {
                            Switch(
                                checked = settings.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                                onCheckedChange = { enabled ->
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        vm.setDynamicColorEnabled(enabled)
                                    } else {
                                        scope.launch { snackbarHostState.showSnackbar(dynamicUnsupportedHint) }
                                    }
                                }
                            )
                        },
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                vm.toggleDynamicColor()
                            } else {
                                scope.launch { snackbarHostState.showSnackbar(dynamicUnsupportedHint) }
                            }
                        }
                    )
                }
            }

            // ── 通用 ──
            item { GroupHeader(t(settingsSectionFor(SettingsPreference.LANGUAGE).titleKey)) }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = t("language"),
                        supporting = t("languageDesc"),
                        icon = Icons.Filled.Language,
                        position = GroupedItemPosition.TOP,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    t(localeKey(settings.locale)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Caret()
                            }
                        },
                        onClick = { showLocaleDialog = true }
                    )
                    SettingsRow(
                        title = t("schedule"),
                        supporting = t("scheduleDesc"),
                        icon = Icons.Filled.DateRange,
                        position = GroupedItemPosition.BOTTOM,
                        trailing = { Caret() },
                        onClick = { navController.navigate(Routes.SCHEDULE) }
                    )
                }
            }

            // ── 通知 ──
            item { GroupHeader(t(settingsSectionFor(SettingsPreference.NOTIFICATION_PERMISSION).titleKey)) }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = t("notificationPermission"),
                        supporting = t("notificationPermissionDesc"),
                        icon = Icons.Filled.Notifications,
                        position = GroupedItemPosition.SINGLE,
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    t(
                                        if (notificationsEnabled) {
                                            "notificationPermissionEnabled"
                                        } else {
                                            "notificationPermissionDisabled"
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Caret()
                            }
                        },
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                )
                            }
                        }
                    )
                }
            }

            // ── 对话 ──
            item { GroupHeader(t(settingsSectionFor(SettingsPreference.HANDOFF).titleKey)) }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = t("handoff"),
                        supporting = t("handoffDesc"),
                        icon = Icons.Filled.Sync,
                        position = GroupedItemPosition.TOP,
                        trailing = { Caret() },
                        onClick = { navController.navigate(Routes.HANDOFF) }
                    )
                    SettingsRow(
                        title = t("archive"),
                        supporting = t("archiveDesc"),
                        icon = Icons.Filled.Folder,
                        position = GroupedItemPosition.BOTTOM,
                        trailing = { Caret() },
                        onClick = { navController.navigate(Routes.ARCHIVE) }
                    )
                }
            }

            // ── 关于 ──
            item { GroupHeader(t(settingsSectionFor(SettingsPreference.ABOUT).titleKey)) }
            item {
                SettingsGroup {
                    SettingsRow(
                        title = t("about"),
                        supporting = t("aboutDesc"),
                        icon = Icons.Filled.Info,
                        position = GroupedItemPosition.SINGLE,
                        trailing = { Caret() },
                        onClick = { navController.navigate(Routes.ABOUT) }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showThemeDialog) {
        SelectionDialog(
            title = t("theme"),
            options = ThemeMode.entries,
            selected = settings.themeMode,
            optionLabel = { themeModeKey(it) },
            onSelect = { mode ->
                vm.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLocaleDialog) {
        SelectionDialog(
            title = t("language"),
            options = Locale.entries,
            selected = settings.locale,
            optionLabel = { localeKey(it) },
            onSelect = { locale ->
                vm.setLocale(locale)
                showLocaleDialog = false
            },
            onDismiss = { showLocaleDialog = false }
        )
    }

    if (showAuthDialog) {
        AuthAccountDialog(
            session = authSession,
            providers = authProviders,
            error = authError,
            handoffToken = settings.handoffToken,
            claimStatus = claimStatus,
            onLogin = { provider ->
                vm.authLoginUrl(provider.id)?.let { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            },
            onLogout = vm::logout,
            onRetry = {
                vm.clearAuthError()
                vm.refreshAuth()
            },
            onClaimHandoff = vm::claimHandoffToken,
            onDismiss = {
                vm.clearClaimStatus()
                showAuthDialog = false
            }
        )
    }
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        content()
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 28.dp, top = 22.dp, end = 16.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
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
    position: GroupedItemPosition,
    onClick: () -> Unit,
    supporting: String = "",
    trailing: @Composable () -> Unit = {}
) {
    GroupedListRow(
        position = position,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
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
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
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
                            .selectable(
                                selected = option == selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(option) }
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = null
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(t(optionLabel(option)))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t("cancel"))
            }
        }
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
