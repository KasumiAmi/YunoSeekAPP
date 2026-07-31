package asia.ownbangdream.yunoseek.ui.glass

import android.graphics.RenderEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import asia.ownbangdream.yunoseek.data.datastore.PerformanceMode

/**
 * 液态玻璃 Modifier（spec 4.3）。
 *
 * - API 33+ 且 PerformanceMode 允许：应用 AGSL [RefractionShader] via [RenderEffect]
 * - 否则（API 29-32 或 LITE 模式）：降级为 Compose `blur` 平面模糊
 *
 * @param config 折射参数（distortion / chromaticAberration / specularStrength / tintColor）
 * @param agslEnabled 是否启用 AGSL 路径（由调用方通过 [isAgslEnabled] 判断后传入）
 */
@Composable
fun Modifier.liquidGlass(
    config: LiquidGlassConfig = LiquidGlassConfig(),
    agslEnabled: Boolean = isAgslEnabled(android.os.Build.VERSION.SDK_INT, currentPerformanceMode())
): Modifier {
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
        // 在 graphicsLayer 的 draw 阶段设置 resolution（GraphicsLayerScope.size 是当前 layer 尺寸），
        // 确保 shader uniform 在 renderEffect 应用前已更新，且尺寸变化时自动刷新
        this.graphicsLayer {
            shader.setResolution(size.width, size.height)
            clip = true
            this.renderEffect = renderEffect
        }
    } else {
        // 降级：Compose blur 平面模糊（API 31+ 原生支持，29-30 由 Compose 处理）
        this.blur(20.dp)
    }
}

@Composable
private fun currentPerformanceMode(): PerformanceMode {
    // 默认 GLASS；实际集成时由 ChatScreen 通过 Hilt 注入的 Settings 传入 agslEnabled 参数
    return PerformanceMode.GLASS
}
