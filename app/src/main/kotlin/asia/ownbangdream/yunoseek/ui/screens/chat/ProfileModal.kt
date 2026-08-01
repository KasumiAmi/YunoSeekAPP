package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.profileBio
import asia.ownbangdream.yunoseek.ui.profile.profileDisplayName
import coil.compose.AsyncImage

/**
 * 角色资料弹窗（对齐 RN ProfileModal.tsx）。
 *
 * 点击聊天页头像时展示角色立绘、bio 信息，并在角色照 / 声优照之间切换。
 * 品牌色取自 [Profile.themeColorCompose]。
 */
@Composable
fun ProfileModal(
    profile: Profile,
    visible: Boolean,
    locale: Locale,
    onClose: () -> Unit
) {
    if (!visible) return

    val brandColor = profile.themeColorCompose
    val bio = profileBio(profile, locale)
    val displayName = profileDisplayName(profile, locale)

    var showingSyu by remember { mutableStateOf(false) }
    val photoUrl = if (showingSyu) profile.syu else profile.avatar
    val toggleLabel = if (showingSyu) t("characterPhoto") else t("voiceActorPhoto")

    Dialog(onDismissRequest = onClose) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // Decorative character illustration, bottom-end corner (behind content)
            // 对齐 RN 原版：opacity 0.2
            AsyncImage(
                model = profile.backgroundImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(width = 180.dp, height = 260.dp)
                    .alpha(0.2f)
            )

            // Scrollable content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                // Character / voice-actor photo
                AsyncImage(
                    model = photoUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )

                // Toggle pill (only when voice-actor photo exists)
                if (profile.syu != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(brandColor.copy(alpha = 0.12f))
                            .clickable { showingSyu = !showingSyu }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            tint = brandColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = toggleLabel,
                            color = brandColor,
                            fontSize = 12.sp
                        )
                    }
                }

                // Display name
                Text(
                    text = displayName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                // Bio rows
                BioRow(label = t("bioRole"), value = bio.role, brandColor = brandColor)
                BioRow(label = t("bioTagline"), value = bio.tagline, brandColor = brandColor)
                BioRow(label = t("bioMeta"), value = bio.meta, brandColor = brandColor)
                BioRow(label = t("bioLikes"), value = bio.likes, brandColor = brandColor)
                BioRow(label = t("bioTrivia"), value = bio.trivia, brandColor = brandColor)
            }

            // Close button, top-end corner
            // 声明在 Column 之后，确保 z-order 在最上层（修复点击被 Column 滚动容器拦截的问题）
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 单行 bio：品牌色标签 + 正文。value 为空时整行跳过。
 */
@Composable
private fun BioRow(label: String, value: String, brandColor: Color) {
    if (value.isBlank()) return
    Column {
        Text(
            text = label,
            color = brandColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }
}
