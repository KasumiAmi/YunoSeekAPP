package asia.ownbangdream.yunoseek.ui.glass

import androidx.annotation.RequiresApi
import android.graphics.RuntimeShader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * AGSL 圆角矩形 SDF 折射 shader（移植自 lyricon `Lens.kt`，spec 对齐 Kyant0/AndroidLiquidGlass）。
 *
 * 与旧版径向扭曲 shader 的核心区别：用有向距离场（SDF）精确计算像素到圆角矩形边界的距离，
 * 只在边缘折射带（`refractionHeight` 控制的 rim band）内沿形状法线做透镜折射，中心完全保持清晰。
 * 折射方向始终沿圆角边缘法向，而非屏幕中心径向 —— 这是"液态玻璃"区别于"毛玻璃"的关键。
 *
 * 可选 7 光谱色散（`chromaticAberration > 0`）：在折射带外缘分别采样红橙黄绿青蓝紫 7 个偏移点，
 * 按光谱权重混合，模拟棱镜分光，比简单 R/B 通道分离更接近真实玻璃色散。
 */
private const val ROUNDED_RECT_SDF = """
float radiusAt(float2 coord, float4 radii) {
    if (coord.x >= 0.0) {
        if (coord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (coord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * normalize(max(cornerCoord, 0.0));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}
"""

private const val REFRACTION_AGSL = """
uniform shader content;
uniform float2 resolution;       // 组件尺寸 px
uniform float4 cornerRadii;      // [topLeft, topRight, bottomRight, bottomLeft] px
uniform float refractionHeight;  // 边缘折射带宽度 px
uniform float refractionAmount;  // 折射位移量 px（正值向内折射）
uniform float depthEffect;       // 1.0 启用角落凸起立体感
uniform float chromaticAberration; // 色散强度，0 关闭

$ROUNDED_RECT_SDF

float circleMap(float x) {
    return 1.0 - sqrt(1.0 - x * x);
}

// vibrancy：饱和度提升 1.3（lyricon colorControls saturation=1.5 的温和版），让折射内容更鲜活
half3 vibrancy(half3 color) {
    half3 luminanceWeights = half3(0.299, 0.587, 0.114);
    float luminance = dot(color, luminanceWeights);
    return half3(luminance + (color - luminance) * 1.3);
}

half4 main(float2 coord) {
    // resolution 未设置时早退（避免除零/NaN）
    if (resolution.x < 1.0 || resolution.y < 1.0) {
        return content.eval(coord);
    }

    float2 halfSize = resolution * 0.5;
    // coord 已是组件内坐标，居中到原点
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    // 中心区域（距边界 >= refractionHeight）直接返回原内容，保持清晰
    if (-sd >= refractionHeight) {
        return content.eval(coord);
    }
    sd = min(sd, 0.0);

    // 折射带过渡：smoothstep 让折射从边缘向中心衰减更自然（4.1）
    float t = 1.0 - (-sd) / refractionHeight;
    t = t * t * (3.0 - 2.0 * t);
    // circleMap 模拟透镜曲面，乘 smoothstep 后折射强度更柔和
    float d = circleMap(t) * refractionAmount;
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    // 折射方向沿圆角边缘法线；depthEffect 加入向心分量让角落折射更强
    float2 grad = normalize(gradSdRoundedRect(centeredCoord, halfSize, gradRadius) + depthEffect * normalize(centeredCoord));

    float2 refractedCoord = coord + d * grad;

    // 边缘 rim light：折射带越靠外缘（t 越大）越亮，模拟玻璃表面反射高光
    float rim = pow(t, 2.0) * 0.08;

    // 无色散：单次采样 + vibrancy + 压暗 + rim
    if (chromaticAberration <= 0.0) {
        half4 final = content.eval(refractedCoord);
        final.rgb = vibrancy(final.rgb);   // 饱和度提升 1.3
        final.rgb *= 0.85;                 // 强压暗 15%，让前景文字更突出
        final.rgb += half3(rim);
        return final;
    }

    // 7 光谱色散：在折射带外缘按光谱偏移采样并加权混合
    float dispersionIntensity = chromaticAberration * ((centeredCoord.x * centeredCoord.y) / (halfSize.x * halfSize.y));
    float2 dispersedCoord = d * grad * dispersionIntensity;

    half4 color = half4(0.0);

    half4 red = content.eval(refractedCoord + dispersedCoord);
    color.r += red.r / 3.5;
    color.a += red.a / 7.0;

    half4 orange = content.eval(refractedCoord + dispersedCoord * (2.0 / 3.0));
    color.r += orange.r / 3.5;
    color.g += orange.g / 7.0;
    color.a += orange.a / 7.0;

    half4 yellow = content.eval(refractedCoord + dispersedCoord * (1.0 / 3.0));
    color.r += yellow.r / 3.5;
    color.g += yellow.g / 3.5;
    color.a += yellow.a / 7.0;

    half4 green = content.eval(refractedCoord);
    color.g += green.g / 3.5;
    color.a += green.a / 7.0;

    half4 cyan = content.eval(refractedCoord - dispersedCoord * (1.0 / 3.0));
    color.g += cyan.g / 3.5;
    color.b += cyan.b / 3.0;
    color.a += cyan.a / 7.0;

    half4 blue = content.eval(refractedCoord - dispersedCoord * (2.0 / 3.0));
    color.b += blue.b / 3.0;
    color.a += blue.a / 7.0;

    half4 purple = content.eval(refractedCoord - dispersedCoord);
    color.r += purple.r / 7.0;
    color.b += purple.b / 3.0;
    color.a += purple.a / 7.0;

    color.rgb = vibrancy(color.rgb); // 饱和度提升 1.3
    color.rgb *= 0.85;               // 强压暗 15%
    color.rgb += half3(rim);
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

    init {
        // 默认 resolution，避免首次 draw 时 size 为 0 导致早退
        shader.setFloatUniform("resolution", 1080f, 1920f)
        // 默认圆角半径 0（直角矩形）
        shader.setFloatUniform("cornerRadii", 0f, 0f, 0f, 0f)
        shader.setFloatUniform("refractionHeight", 0f)
        shader.setFloatUniform("refractionAmount", 0f)
        shader.setFloatUniform("depthEffect", 0f)
        shader.setFloatUniform("chromaticAberration", 0f)
    }

    /** 设置分辨率（目标宽高 px）。 */
    fun setResolution(width: Float, height: Float) {
        shader.setFloatUniform("resolution", width, height)
    }

    /**
     * 设置圆角半径 px，顺序 [topLeft, topRight, bottomRight, bottomLeft]。
     * 与 lyricon `radiusAt` 的 coord 判定一致。
     */
    fun setCornerRadii(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float) {
        shader.setFloatUniform("cornerRadii", topLeft, topRight, bottomRight, bottomLeft)
    }

    /** 设置折射带高度与位移量 px。 */
    fun setRefraction(height: Float, amount: Float) {
        shader.setFloatUniform("refractionHeight", height)
        shader.setFloatUniform("refractionAmount", amount)
    }

    /** 启用/禁用角落凸起立体感。 */
    fun setDepthEffect(enabled: Boolean) {
        shader.setFloatUniform("depthEffect", if (enabled) 1f else 0f)
    }

    /** 设置色散强度（0 关闭，0.1 微弱，0.2 Apple-pill，0.3+ 明显彩虹）。 */
    fun setChromaticAberration(strength: Float) {
        shader.setFloatUniform("chromaticAberration", strength)
    }

    /** 获取底层 [RuntimeShader] 供 RenderEffect 使用。 */
    fun asShader(): RuntimeShader = shader
}
