package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

/**
 * 基于 haze 的通用平面毛玻璃面板（spec 4.1，用于 TopBar/FAB/Dialog 等简单面板）。
 *
 * @param backgroundColor 背景色（用于 haze tint 默认值）
 * @param blurRadius 模糊半径，默认 20.dp
 * @param tint 透明度 tint，默认 backgroundColor
 * @param content 面板内容
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.White.copy(alpha = 0.7f),
    blurRadius: Dp = 20.dp,
    tint: Color = backgroundColor,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = remember { HazeState() }
    Box(
        modifier = modifier
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    blurRadius = blurRadius,
                    tint = dev.chrisbanes.haze.HazeTint(tint)
                )
            )
    ) {
        content()
    }
}
