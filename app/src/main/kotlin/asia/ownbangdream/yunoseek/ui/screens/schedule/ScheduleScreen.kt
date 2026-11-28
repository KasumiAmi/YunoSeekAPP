package asia.ownbangdream.yunoseek.ui.screens.schedule

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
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
import asia.ownbangdream.yunoseek.ui.components.OverlayScaffold
import asia.ownbangdream.yunoseek.ui.screens.chat.formatBroadcastCountdown
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** 放送日程页面：标题、可展开的剧集列表和来源链接。 */
@Composable
fun ScheduleScreen(
    navController: NavHostController,
    vm: ScheduleViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    OverlayScaffold(
        title = t("schedule"),
        onBack = { navController.popBackStack() }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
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

                is ScheduleUiState.Loaded -> ScheduleContent(
                    data = s.data,
                    nowMs = nowMs,
                    scaffoldPadding = padding
                )
            }
        }
    }
}

@Composable
private fun ScheduleContent(
    data: AnimeScheduleDto,
    nowMs: Long,
    scaffoldPadding: PaddingValues
) {
    val context = LocalContext.current
    val isJa = I18n.getLocale() == Locale.JA_JP
    val countdown = scheduleCountdownStateAt(nowMs, data)
    val nextEpisode = countdown.episodeNumber?.let { number ->
        data.episodes.firstOrNull { it.number == number }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 16.dp,
            end = 16.dp,
            bottom = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val showTitle = data.title ?: data.originalTitle
        if (!showTitle.isNullOrBlank()) {
            item {
                Column {
                    Box(
                        modifier = Modifier.size(width = 280.dp, height = 84.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        SubcomposeAsyncImage(
                            model = remember(SCHEDULE_LOGO_URL) {
                                ImageRequest.Builder(context)
                                    .data(SCHEDULE_LOGO_URL)
                                    .build()
                            },
                            contentDescription = showTitle,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                            loading = {},
                            error = { ScheduleImageFallback(text = showTitle) }
                        )
                    }
                    Spacer(Modifier.size(4.dp))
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

        item {
            ScheduleCountdownCard(
                state = countdown,
                episode = nextEpisode,
                isJa = isJa
            )
        }

        items(data.episodes, key = { it.number }) { ep ->
            EpisodeRow(episode = ep, isJa = isJa)
        }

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
private fun ScheduleCountdownCard(
    state: ScheduleCountdownState,
    episode: Episode?,
    isJa: Boolean
) {
    val isFinished = state.phase == ScheduleCountdownPhase.FINISHED
    val isLive = state.phase == ScheduleCountdownPhase.LIVE
    val episodeTitle = episode?.let {
        if (isJa) it.titleJa ?: it.titleZh else it.titleZh ?: it.titleJa
    }?.takeIf { it.isNotBlank() } ?: t("scheduleEpisodeTitlePending")
    val episodeLabel = state.episodeNumber?.let {
        t("scheduleEpisodeLabel", mapOf("n" to it.toString()))
    } ?: t("scheduleNextEpisode")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLive) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isFinished) {
                Text(
                    text = t("scheduleFinished"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = t("scheduleFinishedDesc"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
                return@Column
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t(if (isLive) "nowAiring" else "airCountdown"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$episodeLabel · $episodeTitle",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Text(
                    text = if (isLive) t("nowAiring") else formatBroadcastCountdown(state.remainingMs),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            Text(
                text = t("scheduleBroadcastTime"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode, isJa: Boolean) {
    val context = LocalContext.current
    val now = LocalDate.now()
    val aired = episode.airDate
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?.let { it <= now } ?: false
    val imageUrls = episode.safeImageUrls()
    val synopsis = episode.localizedSynopsis(isJa)
    val staffText = episode.staff?.let(::formatStaff).orEmpty()
    val hasDetails = imageUrls.isNotEmpty() || synopsis != null
    var expanded by rememberSaveable(episode.number) { mutableStateOf(false) }
    val title = if (isJa) episode.titleJa ?: episode.titleZh
    else episode.titleZh ?: episode.titleJa
    val displayTitle = title ?: "EP${episode.number}"
    val formattedAirDate = episode.airDate?.let {
        runCatching {
            LocalDate.parse(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        }.getOrNull() ?: it
    }
    val expansionLabel = if (expanded) t("collapsed") else t("expanded")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (aired) 1f else 0.5f)
            .animateContentSize()
            .clickable(
                enabled = hasDetails,
                role = if (hasDetails) Role.Button else null,
                onClickLabel = expansionLabel
            ) {
                if (hasDetails) expanded = !expanded
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (aired) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = episode.number.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (aired) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    formattedAirDate?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                        )
                    }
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

                if (imageUrls.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                        ) {
                        SubcomposeAsyncImage(
                            model = remember(imageUrls.first()) {
                                ImageRequest.Builder(context)
                                    .data(imageUrls.first())
                                    .apply {
                                        scheduleImageRequestHeaders(imageUrls.first())
                                            .forEach { (name, value) -> setHeader(name, value) }
                                    }
                                    .build()
                            },
                            contentDescription = displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) { CircularProgressIndicator(modifier = Modifier.size(16.dp)) }
                            },
                            error = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "—",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                    }
                }

                if (aired) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(18.dp)
                    )
                }

                if (hasDetails) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = expansionLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(22.dp)
                    )
                }
            }

            if (expanded) {
                if (imageUrls.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(imageUrls, key = { it }) { imageUrl ->
                            Box(
                                modifier = Modifier
                                    .size(width = 240.dp, height = 135.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                SubcomposeAsyncImage(
                                    model = remember(imageUrl) {
                                        ImageRequest.Builder(context)
                                            .data(imageUrl)
                                            .apply {
                                                scheduleImageRequestHeaders(imageUrl)
                                                    .forEach { (name, value) -> setHeader(name, value) }
                                            }
                                            .build()
                                    },
                                    contentDescription = displayTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    loading = {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) { CircularProgressIndicator(modifier = Modifier.size(20.dp)) }
                                    },
                                    error = {
                                        ScheduleImageFallback(
                                            text = scheduleImageFallbackLabel(isJapanese = isJa)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                synopsis?.let {
                    Text(
                        text = if (isJa) "あらすじ" else "简介",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (staffText.isNotBlank()) {
                    Text(
                        text = if (isJa) "スタッフ" else "Staff",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Text(
                        text = staffText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleImageFallback(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** staff 字段兼容 string 或 object。 */
private fun formatStaff(element: JsonElement): String = when (element) {
    is JsonPrimitive -> element.content
    is JsonObject -> element.entries
        .filter { (_, value) -> value is JsonPrimitive && value.content.isNotBlank() }
        .joinToString(" / ") { (key, value) -> "$key: ${(value as JsonPrimitive).content}" }
    else -> ""
}
