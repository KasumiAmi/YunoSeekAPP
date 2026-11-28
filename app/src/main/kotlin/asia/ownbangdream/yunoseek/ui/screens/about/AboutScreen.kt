// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt
package asia.ownbangdream.yunoseek.ui.screens.about

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.BuildConfig
import asia.ownbangdream.yunoseek.R
import asia.ownbangdream.yunoseek.data.remote.ServiceEndpoint
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.GroupedItemPosition
import asia.ownbangdream.yunoseek.ui.components.GroupedListRow
import asia.ownbangdream.yunoseek.ui.components.OverlayScaffold
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.screens.settings.SettingsViewModel

private const val BILIBILI_URL = "https://space.bilibili.com/3546872008412039"
internal const val WEB_VERSION_URL = ServiceEndpoint.BASE_URL_WITH_SLASH
private const val BILIBILI_PINK = 0xFFFB7299

/**
 * 关于页：Logo + 应用名 + Tagline / 版本 + 构建时间 / 开源许可 + B站主页 / 版权声明。
 */
@Composable
fun AboutScreen(
    navController: NavHostController,
    vm: SettingsViewModel = hiltViewModel(),
    isCheckingForUpdate: Boolean = false,
    onCheckForUpdate: () -> Unit = {}
) {
    val brandColor = MaterialTheme.colorScheme.primary

    OverlayScaffold(
        title = t("about"),
        onBack = { navController.popBackStack() },
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(top = padding.calculateTopPadding())
                .padding(horizontal = 16.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                        append("Yuno")
                    }
                    withStyle(SpanStyle(color = brandColor)) {
                        append("Seek")
                    }
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            Text(
                text = t("appTagline"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AboutRow(
                    icon = Icons.Filled.Info,
                    iconTint = brandColor,
                    title = t("version"),
                    value = "v${BuildConfig.VERSION_NAME}",
                    position = GroupedItemPosition.TOP
                )
                AboutRow(
                    icon = Icons.Filled.Schedule,
                    iconTint = brandColor,
                    title = t("buildTime"),
                    value = BuildConfig.BUILD_TIME,
                    position = GroupedItemPosition.MIDDLE
                )
                AboutClickRow(
                    icon = Icons.Filled.SystemUpdate,
                    iconTint = brandColor,
                    title = t("checkUpdate"),
                    position = GroupedItemPosition.BOTTOM,
                    trailing = {
                        if (isCheckingForUpdate) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            AboutCaret()
                        }
                    },
                    onClick = onCheckForUpdate
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AboutClickRow(
                    icon = Icons.Filled.Description,
                    iconTint = brandColor,
                    title = t("openSourceLicenses"),
                    position = GroupedItemPosition.TOP,
                    onClick = { navController.navigate(Routes.LICENSES) }
                )
                AboutClickRow(
                    icon = Icons.Outlined.Public,
                    iconTint = brandColor,
                    title = t("webVersion"),
                    position = GroupedItemPosition.MIDDLE,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WEB_VERSION_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching {
                            navController.context.startActivity(intent)
                        }
                    }
                )
                AboutClickRow(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    iconTint = Color(BILIBILI_PINK),
                    title = t("bilibiliHome"),
                    position = GroupedItemPosition.BOTTOM,
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(BILIBILI_URL))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching {
                            navController.context.startActivity(intent)
                        }
                    }
                )
            }

            Text(
                text = "© 2026 YunoSeek\nMade with 滴椎Yuno酱",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp)
            )
        }
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String,
    position: GroupedItemPosition
) {
    GroupedListRow(
        position = position,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(start = 12.dp, end = 12.dp)
                    .weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AboutClickRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    position: GroupedItemPosition,
    trailing: @Composable () -> Unit = { AboutCaret() },
    onClick: () -> Unit
) {
    GroupedListRow(
        position = position,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(start = 12.dp, end = 12.dp)
                    .weight(1f)
            )
            trailing()
        }
    }
}

@Composable
private fun AboutCaret() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
    )
}
