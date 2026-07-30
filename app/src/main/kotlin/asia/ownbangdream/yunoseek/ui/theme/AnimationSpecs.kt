// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/theme/AnimationSpecs.kt
package asia.ownbangdream.yunoseek.ui.theme

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 动画时序参数（spec 8.4）。
 *
 * 统一管理所有动画的持续时间和缓动曲线，
 * 确保全局动画风格一致。
 */
object AnimationSpecs {

    /** 快速动画：320ms */
    val Fast: AnimationSpec<Dp> = tween(durationMillis = 320, easing = androidx.compose.animation.core.FastOutSlowInEasing)

    /** 普通动画：480ms */
    val Normal: AnimationSpec<Dp> = tween(durationMillis = 480, easing = androidx.compose.animation.core.FastOutSlowInEasing)

    /** 慢速动画：640ms */
    val Slow: AnimationSpec<Dp> = tween(durationMillis = 640, easing = androidx.compose.animation.core.FastOutSlowInEasing)

    /**
     * flyAndBlur 错落入场 delay（spec 8.4）。
     *
     * @param index 消息索引
     * @return delay in ms，最大 240ms
     */
    fun flyAndBlurDelay(index: Int): Int = (index * 40).coerceAtMost(240)

    /** 呼吸光斑动画：1500ms 无限循环 */
    val Breathing = infiniteRepeatable(
        animation = tween<Float>(durationMillis = 1500),
        repeatMode = RepeatMode.Reverse
    )

    /** 快速动画 Int 版本（用于 alpha 等 Int 属性） */
    val FastInt: FiniteAnimationSpec<Int> = tween(durationMillis = 320, easing = androidx.compose.animation.core.FastOutSlowInEasing)

    /** 普通动画 Int 版本 */
    val NormalInt: FiniteAnimationSpec<Int> = tween(durationMillis = 480, easing = androidx.compose.animation.core.FastOutSlowInEasing)

    /** 慢速动画 Int 版本 */
    val SlowInt: FiniteAnimationSpec<Int> = tween(durationMillis = 640, easing = androidx.compose.animation.core.FastOutSlowInEasing)
}
