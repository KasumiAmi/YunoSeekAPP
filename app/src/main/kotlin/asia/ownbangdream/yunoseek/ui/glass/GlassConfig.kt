package asia.ownbangdream.yunoseek.ui.glass

import android.os.Build
import androidx.compose.ui.graphics.Color
import asia.ownbangdream.yunoseek.data.datastore.PerformanceMode

/**
 * 液态玻璃折射参数（lyricon 同款架构，spec 4.2）。
 *
 * @param distortion UV 偏移强度（折射位移），0 = 无折射
 * @param chromaticAberration R/B 通道分离强度（色差），0 = 无色差
 * @param specularStrength 重力高光强度，0 = 无高光
 * @param tintColor 主题色 tint，null = 不 tint
 */
data class LiquidGlassConfig(
    val distortion: Float = 0.15f,
    val chromaticAberration: Float = 0.5f,
    val specularStrength: Float = 0.3f,
    val tintColor: Color? = null
)

/**
 * 运行时判断是否支持 AGSL RuntimeShader（API 33+）。
 */
fun isRuntimeShaderSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * 判断当前是否应启用 AGSL 折射（综合 SDK 版本 + PerformanceMode）。
 *
 * - GLASS：API 33+ 启用，29-32 降级 haze
 * - LITE：始终禁用（仅 haze blur，性能优先）
 * - AUTO：API 33+ 启用（当前等同 GLASS），29-32 降级
 */
fun isAgslEnabled(sdkInt: Int, performanceMode: PerformanceMode): Boolean {
    val sdkSupported = sdkInt >= 33
    return when (performanceMode) {
        PerformanceMode.LITE -> false
        PerformanceMode.GLASS, PerformanceMode.AUTO -> sdkSupported
    }
}
