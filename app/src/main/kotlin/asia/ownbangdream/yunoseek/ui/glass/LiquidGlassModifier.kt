package asia.ownbangdream.yunoseek.ui.glass

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.runtimeShaderEffect

/**
 * 液态玻璃 Modifier（基于 miuix-blur drawBackdrop，复刻 lyricon 架构）。
 *
 * 与旧 haze 版本的根本区别：drawBackdrop 在**同一绘制上下文**采样背景并依次应用
 * vibrancy → blur → lens（SDF 折射），折射直接作用到采样的背景内容上。
 * haze 架构下折射只能作用到子组件，背景不折射。
 *
 * @param backdrop miuix Backdrop（调用方用 rememberLayerBackdrop() 创建，主内容用 layerBackdrop(backdrop) 注册为源）
 * @param shape 面板形状（CornerBasedShape），lens 用其圆角半径做 SDF
 * @param config SDF 折射参数
 * @param containerColor 表面色（onDrawSurface 的 drawRect 颜色，半透明）
 */
@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    shape: CornerBasedShape,
    config: LiquidGlassConfig = LiquidGlassConfig(),
    containerColor: Color = Color.Transparent,
): Modifier {
    val density = this.let { androidx.compose.ui.platform.LocalDensity.current }
    val refractionHeightPx = with(density) { config.refractionHeight.toPx() }
    val refractionAmountPx = with(density) { config.refractionAmount.toPx() }
    // ForceOpaque 填充色用主题 surface 色，深浅色模式都与背景协调（纯黑在浅色模式显暗）。
    val fillColor = MaterialTheme.colorScheme.surface

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            // 修复方块根因：blur shader 的 color.rgb/color.a 除法在半透明边缘（layer padding
            // 区域采样到透明像素 alpha=0）放大 RGB 成文字色方块。lyricon 不受影响是因为其
            // backdrop 内容填满整个 layer（alpha=1.0）。YunoSeekAPP Composer 在屏幕底部，
            // padding 区域采样到导航栏透明区。
            // ForceOpaque：blur 之前强制 alpha=1.0，让 blur 的除法不放大。
            runtimeShaderEffect(
                key = "ForceOpaque",
                shaderString = """
                    uniform shader child;
                    uniform float4 fillColor;
                    half4 main(float2 xy) {
                        half4 c = child.eval(xy);
                        if (c.a < 0.001) return half4(fillColor);
                        return half4(c.rgb / c.a, 1.0);
                    }
                """,
                uniformShaderName = "child",
            ) {
                setFloatUniform("fillColor", fillColor.red, fillColor.green, fillColor.blue, 1f)
            }
            blur(with(density) { config.blurRadius.toPx() }, with(density) { config.blurRadius.toPx() })
            lens(
                refractionHeight = refractionHeightPx,
                refractionAmount = refractionAmountPx,
                depthEffect = config.depthEffect,
                chromaticAberration = config.chromaticAberration,
            )
        },
        onDrawSurface = {
            if (containerColor != Color.Transparent) {
                drawRect(containerColor)
            }
        },
    )
}
