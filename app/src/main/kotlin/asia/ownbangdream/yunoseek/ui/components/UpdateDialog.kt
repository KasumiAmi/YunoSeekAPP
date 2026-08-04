package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import asia.ownbangdream.yunoseek.data.repository.ReleaseImage
import asia.ownbangdream.yunoseek.data.repository.parseReleaseNotes
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.markdown.MarkdownRenderer

@Composable
fun UpdateDialog(
    latestVersion: String?,
    changelog: String?,
    forceUpdate: Boolean,
    releaseUrl: String? = null,
    onDownload: () -> Unit,
    onLater: () -> Unit
) {
    val notes = remember(changelog) {
        parseReleaseNotes(changelog.orEmpty())
    }
    val configuration = LocalConfiguration.current
    val maxDialogHeight = (configuration.screenHeightDp * 0.8f).dp
    val maxContentHeight = maxOf(160.dp, maxDialogHeight - 132.dp)
    val fallback = t("newVersionMessage", mapOf("v" to (latestVersion ?: "")))

    Dialog(
        onDismissRequest = { if (!forceUpdate) onLater() },
        properties = DialogProperties(
            dismissOnBackPress = !forceUpdate,
            dismissOnClickOutside = !forceUpdate,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .heightIn(min = 220.dp, max = maxDialogHeight),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = t("newVersionFound"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxContentHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        if (notes.markdown.isNotBlank()) {
                            MarkdownRenderer(content = notes.markdown)
                        } else {
                            Text(
                                text = fallback,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    items(notes.images, key = { it.url }) { image ->
                        ReleaseImagePreview(image)
                    }
                    if (!releaseUrl.isNullOrBlank()) {
                        item {
                            val uriHandler = LocalUriHandler.current
                            TextButton(
                                onClick = {
                                    runCatching { uriHandler.openUri(releaseUrl) }
                                },
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(t("viewRelease"))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!forceUpdate) {
                        TextButton(onClick = onLater) { Text(t("later")) }
                    }
                    Button(onClick = onDownload) { Text(t("downloadNow")) }
                }
            }
        }
    }
}

@Composable
private fun ReleaseImagePreview(image: ReleaseImage) {
    val uriHandler = LocalUriHandler.current
    val density = LocalDensity.current
    var intrinsicSize by remember(image.url) {
        mutableStateOf<ReleaseImageIntrinsicSize?>(null)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable { runCatching { uriHandler.openUri(image.url) } }
    ) {
        val maxWidthPx = with(density) { maxWidth.roundToPx() }
        val maxHeightPx = with(density) { 240.dp.roundToPx() }
        val displaySize = intrinsicSize?.let {
            fitReleaseImageSize(
                sourceWidthPx = it.widthPx,
                sourceHeightPx = it.heightPx,
                maxWidthPx = maxWidthPx,
                maxHeightPx = maxHeightPx
            )
        }
        val imageModifier = if (displaySize == null) {
            Modifier
                .fillMaxWidth()
                .height(160.dp)
        } else {
            Modifier
                .align(Alignment.Center)
                .width(with(density) { displaySize.widthPx.toDp() })
                .height(with(density) { displaySize.heightPx.toDp() })
        }

        AsyncImage(
            model = image.url,
            contentDescription = image.alt,
            contentScale = ContentScale.Fit,
            modifier = imageModifier,
            onSuccess = { state ->
                val drawable = state.result.drawable
                if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                    intrinsicSize = ReleaseImageIntrinsicSize(
                        widthPx = drawable.intrinsicWidth,
                        heightPx = drawable.intrinsicHeight
                    )
                }
            }
        )
    }
}
