// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/splash/AppSplash.kt
package asia.ownbangdream.yunoseek.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.BuildConfig
import asia.ownbangdream.yunoseek.i18n.t
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * AppSplash（spec 9.3）。
 *
 * 时序由 [SplashTimeline] 常量驱动；动画用纯 Compose Animation API。
 * 播完 [SplashTimeline.TOTAL] 后回调 [onFinished]。
 *
 * @param onFinished 整体淡出完成时调用（MainActivity 据此移除 overlay）
 */
@Composable
fun AppSplash(onFinished: () -> Unit) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.8f) }
    val charAlpha = remember { Animatable(0f) }
    val charOffsetY = remember { Animatable(24f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }
    val versionAlpha = remember { Animatable(0f) }
    val containerAlpha = remember { Animatable(1f) }

    // 呼吸光斑（独立无限循环，1500ms）
    val breathing by rememberInfiniteTransition(label = "breathing").animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathingScale"
    )

    LaunchedEffect(Unit) {
        // Logo 缩放入场（480ms easeOut）
        launch { logoScale.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        launch { logoAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }

        // 立绘淡入上移（delay 200, 480ms）
        delay(SplashTimeline.CHARACTER_START)
        launch { charAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        launch { charOffsetY.animateTo(0f, tween(480, easing = FastOutSlowInEasing)) }

        // 文字区淡入上移（delay 600, 480ms）
        delay(SplashTimeline.TEXT_START - SplashTimeline.CHARACTER_START)
        launch { textAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        launch { textOffsetY.animateTo(0f, tween(480, easing = FastOutSlowInEasing)) }

        // 版本号淡入（delay 1000, 480ms）
        delay(SplashTimeline.VERSION_START - SplashTimeline.TEXT_START)
        launch { versionAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }

        // 整体淡出（delay 1800, 640ms）
        delay(SplashTimeline.FADE_OUT_START - SplashTimeline.VERSION_START)
        containerAlpha.animateTo(0f, tween(640, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .alpha(containerAlpha.value),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo（呼吸光斑 + 缩放入场）
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .scale(logoScale.value * breathing)
                    .alpha(logoAlpha.value)
                    .background(MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape)
            )

            androidx.compose.foundation.layout.Spacer(Modifier.size(24.dp))

            // 立绘占位（Phase 5.7 接入真实立绘资源）
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .alpha(charAlpha.value)
                    .offset(y = charOffsetY.value.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                    )
            )

            androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))

            // 文字区
            Column(
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .graphicsLayer { translationY = textOffsetY.value * density },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = t("appName"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))

            // 版本号
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                modifier = Modifier.alpha(versionAlpha.value)
            )
        }
    }
}
