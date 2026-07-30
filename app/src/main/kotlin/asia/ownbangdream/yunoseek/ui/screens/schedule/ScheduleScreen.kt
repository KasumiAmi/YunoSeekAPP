// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt
package asia.ownbangdream.yunoseek.ui.screens.schedule

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.data.remote.dto.Episode
import asia.ownbangdream.yunoseek.i18n.I18n
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.components.TopBarWithBack
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * 番剧放送日程页（spec 9.6）。
 *
 * 与 main 分支 app/schedule.tsx 对齐：标题 + 剧集列表 + 来源链接。
 * 倒计时卡片留待后续 Phase 接入 anime-schedule-time 工具。
 */
@Composable
fun ScheduleScreen(
    navController: NavHostController,
    vm: ScheduleViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopBarWithBack(title = t("schedule"), onBack = { navController.popBackStack() })
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val s = state) {
                ScheduleUiState.Loading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )

                is ScheduleUiState.Error -> Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = s.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(onClick = { vm.load() }) { Text(t("retry")) }
                }

                is ScheduleUiState.Loaded -> ScheduleContent(data = s.data)
            }
        }
    }
}

@Composable
private fun ScheduleContent(data: AnimeScheduleDto) {
    val context = LocalContext.current
    val isJa = I18n.getLocale() == Locale.JA_JP

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 标题
        val showTitle = data.title ?: data.originalTitle
        if (!showTitle.isNullOrBlank()) {
            item {
                Column {
                    Text(
                        text = showTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    data.originalTitle
                        ?.takeIf { it != showTitle }
                        ?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                            )
                        }
                }
            }
        }

        // 剧集列表
        items(data.episodes, key = { it.number }) { ep ->
            EpisodeRow(episode = ep, isJa = isJa)
        }

        // 来源链接
        if (data.sourceUrls.isNotEmpty()) {
            item {
                val firstUrl = data.sourceUrls.first()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(firstUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "▸ ${t("sourceLink")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode, isJa: Boolean) {
    val now = LocalDate.now()
    val aired = episode.airDate
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?.let { it <= now } ?: false

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (aired) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 集数徽标
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    if (aired) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = episode.number.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (aired) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val title = if (isJa) episode.titleJa ?: episode.titleZh
            else episode.titleZh ?: episode.titleJa
            Text(
                text = title ?: "EP${episode.number}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            episode.airDate?.let {
                val formatted = runCatching {
                    LocalDate.parse(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                }.getOrNull() ?: it
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                )
            }
            episode.staff?.let { staffElement ->
                val staffText = formatStaff(staffElement)
                if (staffText.isNotBlank()) {
                    Text(
                        text = staffText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (aired) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * staff 字段兼容 string 或 object。
 */
private fun formatStaff(element: JsonElement): String = when (element) {
    is JsonPrimitive -> element.content
    is JsonObject -> element.entries
        .filter { (_, v) -> v is JsonPrimitive && v.content.isNotBlank() }
        .joinToString(" / ") { (k, v) -> "$k: ${(v as JsonPrimitive).content}" }
    else -> ""
}
