package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.profileBio
import asia.ownbangdream.yunoseek.ui.theme.LocalAppIsDark
import coil.compose.AsyncImage
import coil.request.ImageRequest

@Composable
internal fun ChatEmptyState(
    profile: Profile?,
    locale: Locale,
    welcomeTitle: String,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppIsDark.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val portraitWidth = minOf(screenWidthDp * 0.82f, 370.dp)
    val portraitHeight = portraitWidth * 1.55f
    val portraitAlpha = if (isDark) 0.22f else 0.18f
    val context = LocalContext.current

    val portraitRequest = remember(profile?.backgroundImage) {
        ImageRequest.Builder(context)
            .data(profile?.backgroundImage)
            .crossfade(300)
            .build()
    }
    val avatarRequest = remember(profile?.avatar) {
        ImageRequest.Builder(context)
            .data(profile?.avatar)
            .crossfade(300)
            .build()
    }

    val washTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.16f else 0.22f)
    val washBottom = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.28f else 0.36f)
    val ringColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        washTop,
                        Color.Transparent,
                        washBottom
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (profile != null) {
            AsyncImage(
                model = portraitRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 34.dp, y = (-142).dp)
                    .size(width = portraitWidth, height = portraitHeight)
                    .alpha(portraitAlpha)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (profile != null) {
                AsyncImage(
                    model = avatarRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(154.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = CircleShape,
                            ambientColor = ringColor,
                            spotColor = ringColor
                        )
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = 2.dp,
                            color = ringColor.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable { onAvatarClick() }
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = welcomeTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                val tagline = profileBio(profile, locale).tagline
                if (tagline.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            } else {
                Text(
                    t("newChat"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    t("noConversations"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
