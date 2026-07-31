package asia.ownbangdream.yunoseek.ui.glass

import android.graphics.RenderEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.datastore.PerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * 液态玻璃 Modifier（spec 4.3）。
 *
 * 核心架构（修复"无视觉效果"问题）：
 * RenderEffect 是 post-process，只能折射 graphicsLayer 自身像素，无法"看穿"到 layer 后的屏幕内容。
 * 因此先用 [hazeChild] 把背景内容（来自共享的 [hazeState] source）拉到 layer 中（半透明），
 * 再叠加 [RenderEffect] 进行折射。这样 layer 内有真实背景内容可供折射，效果可见。
 *
 * - API 33+ 且 PerformanceMode 允许：hazeChild（轻量模糊+半透明 tint）→ AGSL [RefractionShader] via [RenderEffect]
 * - 否则（API 29-32 或 LITE 模式）：仅 hazeChild（强模糊 + 不透明 tint），纯毛玻璃无折射
 *
 * @param hazeState 与背景 haze source 共享的 state（调用方需与 `.haze(state = ...)` 使用同一实例）
 * @param config 折射参数（distortion / chromaticAberration / specularStrength / tintColor）
 * @param agslEnabled 是否启用 AGSL 路径（由调用方通过 [isAgslEnabled] 判断后传入）
 */
@Composable
fun Modifier.liquidGlass(
    hazeState: HazeState,
    config: LiquidGlassConfig = LiquidGlassConfig(),
    agslEnabled: Boolean = isAgslEnabled(android.os.Build.VERSION.SDK_INT, currentPerformanceMode())
): Modifier {
    val tintColor = config.tintColor ?: Color.Transparent

    return if (agslEnabled && isRuntimeShaderSupported()) {
        val shader = remember { RefractionShader() }
        val density = LocalDensity.current
        remember(config, density) {
            shader.setConfig(config)
            shader.setLightDir()
            true
        }
        val renderEffect = remember(config) {
            RenderEffect
                .createRuntimeShaderEffect(shader.asShader(), "content")
                .asComposeRenderEffect()
        }
        // 1. 先用 hazeChild 把背景内容画进 layer（极轻 blur，保持背景清晰供折射）
        // 2. 再用 graphicsLayer 应用 RenderEffect 折射 layer 内容
        // 注意：hazeChild 必须在 graphicsLayer 之前应用；blurRadius 极小以突出折射质感
        this
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    blurRadius = 1.dp,
                    tint = HazeTint(tintColor)
                )
            )
            .graphicsLayer {
                shader.setResolution(size.width, size.height)
                clip = true
                this.renderEffect = renderEffect
            }
    } else {
        // 降级：仅 hazeChild 纯毛玻璃，强模糊 + 半透明白 tint（API 29-32 或 LITE）
        this.hazeChild(
            state = hazeState,
            style = HazeStyle(
                blurRadius = 20.dp,
                tint = HazeTint(tintColor.takeIf { it != Color.Transparent } ?: Color.White.copy(alpha = 0.6f))
            )
        )
    }
}

@Composable
private fun currentPerformanceMode(): PerformanceMode {
    // 默认 GLASS；实际集成时由 ChatScreen 通过 Hilt 注入的 Settings 传入 agslEnabled 参数
    return PerformanceMode.GLASS
}
