// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt
package asia.ownbangdream.yunoseek.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import asia.ownbangdream.yunoseek.BuildConfig
import asia.ownbangdream.yunoseek.R
import asia.ownbangdream.yunoseek.ui.profile.Profile
import asia.ownbangdream.yunoseek.ui.profile.profileBio
import asia.ownbangdream.yunoseek.ui.profile.profileDisplayName
import asia.ownbangdream.yunoseek.ui.splash.SplashTimeline
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash 启动画面（对齐 RN AppSplash.tsx）。
 *
 * 总时长 [SplashTimeline.TOTAL]（2440ms）：Logo / 立绘 / 文字区 / 版本号
 * 依次入场（easeOut），最后整体淡出（easeInOut）。呼吸光斑为无限循环，
 * 与入场并行，驱动主题色光斑叠加层的透明度（ambientOpacity 0.2 ↔ 0.5）。
 *
 * @param profile 当前角色（用于立绘与副标题 displayName · role）
 * @param isDark 是否暗色模式（决定背景渐变中段色）
 * @param onDone 整体淡出完成时回调（MainActivity 据此移除 overlay）
 */
@Composable
fun Splash(
    profile: Profile,
    isDark: Boolean,
    onDone: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.8f) }
    val charAlpha = remember { Animatable(0f) }
    val charOffsetY = remember { Animatable(24f) }   // dp
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(12f) }   // dp
    val versionAlpha = remember { Animatable(0f) }
    val containerAlpha = remember { Animatable(1f) }

    // 呼吸光斑：ambientOpacity 0.2 ↔ 0.5，1500ms easeInOut
    val ambientOpacity by rememberInfiniteTransition(label = "ambient").animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientOpacity"
    )

    val density = LocalDensity.current.density
    val brand = profile.themeColorCompose
    val bio = profileBio(profile)
    val displayName = profileDisplayName(profile)

    // 背景渐变：light [page, #e8e9ec, page] / dark [#1d1f24, #2a2d35, #1d1f24]
    val backgroundBrush = remember(isDark) {
        val top = if (isDark) Color(0xFF1D1F24) else Color(0xFFF5F6F8)
        val mid = if (isDark) Color(0xFF2A2D35) else Color(0xFFE8E9EC)
        val bottom = if (isDark) Color(0xFF1D1F24) else Color(0xFFF5F6F8)
        Brush.verticalGradient(listOf(top, mid, bottom))
    }

    // 主题色光斑叠加：[brand 0.3, transparent, brand 0.15]，alpha 由 ambientOpacity 驱动
    val brandSpotBrush = remember(brand) {
        Brush.verticalGradient(
            listOf(brand.copy(alpha = 0.3f), Color.Transparent, brand.copy(alpha = 0.15f))
        )
    }

    LaunchedEffect(Unit) {
        // Logo：delay 0，480ms，opacity 0→1 + scale 0.8→1，easeOut
        launch { logoAlpha.animateTo(1f, tween(480, easing = LinearOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, tween(480, easing = LinearOutSlowInEasing)) }

        // 立绘：delay 200，480ms，opacity 0→1 + translateY 24→0，easeOut
        delay(SplashTimeline.CHARACTER_START)
        launch { charAlpha.animateTo(1f, tween(480, easing = LinearOutSlowInEasing)) }
        launch { charOffsetY.animateTo(0f, tween(480, easing = LinearOutSlowInEasing)) }

        // 文字区：delay 600，480ms，opacity 0→1 + translateY 12→0，easeOut
        delay(SplashTimeline.TEXT_START - SplashTimeline.CHARACTER_START)
        launch { textAlpha.animateTo(1f, tween(480, easing = LinearOutSlowInEasing)) }
        launch { textOffsetY.animateTo(0f, tween(480, easing = LinearOutSlowInEasing)) }

        // 版本号：delay 1000，480ms，opacity 0→1
        delay(SplashTimeline.VERSION_START - SplashTimeline.TEXT_START)
        launch { versionAlpha.animateTo(1f, tween(480, easing = LinearOutSlowInEasing)) }

        // 整体淡出：delay 1800，640ms，opacity 1→0，easeInOut
        delay(SplashTimeline.FADE_OUT_START - SplashTimeline.VERSION_START)
        containerAlpha.animateTo(0f, tween(640, easing = FastOutSlowInEasing))
        onDone()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .alpha(containerAlpha.value)
    ) {
        val screenWidthDp = maxWidth.value
        val screenHeightDp = maxHeight.value

        // 主题色光斑叠加（呼吸驱动）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brandSpotBrush)
                .alpha(ambientOpacity)
        )

        // Logo：88×88，borderRadius 22，top:60 center
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 60.dp)
                .size(88.dp)
                .scale(logoScale.value)
                .alpha(logoAlpha.value)
                .clip(RoundedCornerShape(22.dp))
                .background(brand)
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
        }

        // 角色立绘：width=screenW*0.7, height=screenH*0.5，top:170 center
        AsyncImage(
            model = profile.backgroundImage,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 170.dp)
                .size(width = (screenWidthDp * 0.7f).dp, height = (screenHeightDp * 0.5f).dp)
                .alpha(charAlpha.value)
                .graphicsLayer { translationY = charOffsetY.value * density }
        )

        // 文字区：app name + 副标题，bottom:130 center
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-130).dp)
                .alpha(textAlpha.value)
                .graphicsLayer { translationY = textOffsetY.value * density },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val appName = buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground)) {
                    append("Yuno")
                }
                withStyle(SpanStyle(color = brand)) {
                    append("Seek")
                }
            }
            Text(
                text = appName,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$displayName · ${bio.role}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 版本号：bottom:32 center
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-32).dp)
                .alpha(versionAlpha.value)
        )
    }
}
