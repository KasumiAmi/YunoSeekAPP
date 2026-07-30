package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.PathEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// cubic-bezier(0.65, 0, 0.35, 1) — displacement easing
private val displaceEasing = PathEasing(Path().apply { cubicTo(0.65f, 0f, 0.35f, 1f, 1f, 1f) })
// cubic-bezier(0.83, 0, 0.17, 1) — rotation easing
private val rotateEasing = PathEasing(Path().apply { cubicTo(0.83f, 0f, 0.17f, 1f, 1f, 1f) })

/**
 * 汉堡菜单变形动画（对齐 RN HamburgerIcon.tsx）。
 *
 * 两根线条用不同 cubic-bezier 分别控制位移和旋转，
 * 呈现"先收拢再交叉"的层次感。展开时位移先行、旋转延迟 70ms；
 * 收拢时反向——旋转先行、位移延迟 70ms。
 *
 * @param open true=展开成 X，false=收拢成汉堡
 * @param color 线条颜色
 * @param size 整体尺寸（dp）
 */
@Composable
fun HamburgerIcon(
    open: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Int = 22
) {
    val displace = remember { Animatable(0f) }
    val rotate = remember { Animatable(0f) }

    LaunchedEffect(open) {
        if (open) {
            // Open: displace first, rotate delayed 70ms
            launch {
                displace.animateTo(1f, animationSpec = tween(320, easing = displaceEasing))
            }
            launch {
                delay(70)
                rotate.animateTo(1f, animationSpec = tween(320, easing = rotateEasing))
            }
        } else {
            // Close: rotate first, displace delayed 70ms (reverse order)
            launch {
                rotate.animateTo(0f, animationSpec = tween(320, easing = rotateEasing))
            }
            launch {
                delay(70)
                displace.animateTo(0f, animationSpec = tween(320, easing = displaceEasing))
            }
        }
    }

    val density = LocalDensity.current
    val offset = 3.5.dp  // LINE_GAP/2 + LINE_H/2 = 5/2 + 2/2

    Column(
        modifier = modifier.size(size.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top line: translateY +OFFSET, rotate +45°
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
                .graphicsLayer {
                    translationY = with(density) { offset.toPx() } * displace.value
                    rotationZ = 45f * rotate.value
                }
        )
        Box(modifier = Modifier.height(5.dp))
        // Bottom line: translateY -OFFSET, rotate -45°
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
                .graphicsLayer {
                    translationY = -with(density) { offset.toPx() } * displace.value
                    rotationZ = -45f * rotate.value
                }
        )
    }
}
