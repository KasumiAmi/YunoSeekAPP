package asia.ownbangdream.yunoseek.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

/** Expressive Material 3 motion constants for micro-interactions where custom specs are needed. */
object AnimationSpecs {
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> expressiveSpatial() = spring<T>(
        dampingRatio = 0.8f,
        stiffness = 380f
    )

    fun <T> expressiveEffects() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 800f
    )
}
