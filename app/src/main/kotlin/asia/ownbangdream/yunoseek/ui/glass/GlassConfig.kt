package asia.ownbangdream.yunoseek.ui.glass

import android.os.Build
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 液态玻璃 SDF 折射参数（对齐 lyricon `Lens.kt` 语义）。
 *
 * @param refractionHeight 边缘折射带宽度（rim band）。越宽折射影响的边缘区域越大。
 * @param refractionAmount 折射位移量。越大透镜扭曲越强。
 * @param blurRadius 背景模糊半径（drawBackdrop 的 blur）。
 * @param depthEffect 启用角落凸起立体感（向心法线分量，让四角折射更强）。
 * @param chromaticAberration 色散强度。0 关闭，0.1 微弱，0.2 Apple-pill 风，0.3+ 明显彩虹。
 */
data class LiquidGlassConfig(
    val refractionHeight: Dp = 24.dp,
    val refractionAmount: Dp = 24.dp,
    val blurRadius: Dp = 4.dp,
    val depthEffect: Boolean = true,
    val chromaticAberration: Float = 0.15f,
)

/**
 * 运行时判断是否支持 AGSL RuntimeShader（API 33+）。
 */
fun isRuntimeShaderSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * 判断当前是否应启用 AGSL 折射（综合液态玻璃开关 + SDK 版本）。
 *
 * - 液态玻璃开关关闭：始终禁用（降级为 miuix blur-only，无折射，调用方用 Modifier.blurGlass）
 * - 液态玻璃开关开启：API 33+ 启用 AGSL 折射，API < 33 降级为 blur-only（无折射）
 */
fun isAgslEnabled(sdk: Int, liquidGlassEnabled: Boolean): Boolean {
    if (!liquidGlassEnabled) return false
    return sdk >= 33
}
