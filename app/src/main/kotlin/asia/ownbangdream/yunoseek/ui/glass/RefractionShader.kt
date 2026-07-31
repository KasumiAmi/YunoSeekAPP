package asia.ownbangdream.yunoseek.ui.glass

import androidx.annotation.RequiresApi
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * AGSL 折射 shader 源码（参考 lyricon BgEffectPainter.kt 的 OS3_BG_FRAG 模式，spec 4.2）。
 *
 * 五大要素：
 * 1. 边缘渐变遮罩：smoothstep(0.3, 0.5, dist) — 中心透明，边缘强
 * 2. UV 偏移（折射位移）：distortion * edgeMask * dir
 * 3. 色差（chromatic aberration）：R/B 通道分离偏移
 * 4. 重力高光（方向性 specular）：pow(dot(dir, lightDir), 32.0)
 * 5. 主题色 tint：mix(color, tint, tint.a * edgeMask * 0.3)
 */
private const val REFRACTION_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float distortion;
uniform float chromaticAberration;
uniform float specularStrength;
uniform float4 tintColor;
uniform float3 lightDir;

half4 main(float2 fragCoord) {
    if (resolution.x < 1.0 || resolution.y < 1.0) {
        return content.eval(fragCoord);
    }
    float2 uv = fragCoord / resolution;
    float2 center = float2(0.5, 0.5);
    float2 d = uv - center;
    float dist = length(abs(d) / center);

    // 1. 边缘渐变遮罩：扩大折射范围（0.1-0.6），让更多区域有折射
    float edgeMask = smoothstep(0.1, 0.6, dist);

    // 2. UV 偏移（折射位移）：转换为像素坐标，增大系数让偏移明显
    float2 dir = length(d) > 0.0001 ? normalize(d) : float2(0.0, 0.0);
    float2 offset = dir * distortion * edgeMask * resolution.y * 0.25;

    // 3. 色差：R/B 通道分离偏移，强化透镜感
    half4 colorR = content.eval(fragCoord + offset * chromaticAberration);
    half4 colorG = content.eval(fragCoord);
    half4 colorB = content.eval(fragCoord - offset * chromaticAberration);
    half4 color = half4(colorR.r, colorG.g, colorB.b, 1.0);

    // 4. 重力高光（方向性 specular）：降低指数增强可见度
    float3 dir3 = float3(dir, 0.0);
    float specular = pow(max(dot(dir3, normalize(lightDir)), 0.0), 12.0);
    color.rgb += half3(specular * specularStrength * 2.5);

    // 5. 主题色 tint：mix(color, tint, tint.a * edgeMask * 0.3)
    float tintAmount = tintColor.a * edgeMask * 0.3;
    color.rgb = mix(color.rgb, half3(tintColor.rgb), tintAmount);

    return color;
}
"""

/**
 * AGSL 折射 shader 包装类。
 *
 * 负责创建 [RuntimeShader] 并设置 uniform 参数。
 * 仅在 API 33+ 可用（调用方需先通过 [isRuntimeShaderSupported] 判断）。
 */
@RequiresApi(33)
class RefractionShader {
    private val shader: RuntimeShader = RuntimeShader(REFRACTION_AGSL)

    /** 设置 shader 输入（被折射的内容）。 */
    fun setContentShader(input: android.graphics.Shader) {
        shader.setInputShader("content", input)
    }

    /** 设置分辨率（目标宽高）。 */
    fun setResolution(width: Float, height: Float) {
        shader.setFloatUniform("resolution", width, height)
    }

    /** 设置折射参数。 */
    fun setConfig(config: LiquidGlassConfig) {
        shader.setFloatUniform("distortion", config.distortion)
        shader.setFloatUniform("chromaticAberration", config.chromaticAberration)
        shader.setFloatUniform("specularStrength", config.specularStrength)
        val tint = config.tintColor ?: Color.Transparent
        val argb = tint.toArgb()
        shader.setFloatUniform(
            "tintColor",
            ((argb shr 16) and 0xFF) / 255f,
            ((argb shr 8) and 0xFF) / 255f,
            (argb and 0xFF) / 255f,
            ((argb shr 24) and 0xFF) / 255f
        )
    }

    /** 设置光照方向（归一化向量）。默认从右上 45° 照射。 */
    fun setLightDir(x: Float = 0.5f, y: Float = -0.5f, z: Float = 0.707f) {
        shader.setFloatUniform("lightDir", x, y, z)
    }

    /** 获取底层 [RuntimeShader] 供 RenderEffect 使用。 */
    fun asShader(): RuntimeShader = shader
}
