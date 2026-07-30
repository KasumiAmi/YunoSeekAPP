package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 汉堡菜单变形动画（对齐 RN HamburgerIcon.tsx）。
 *
 * 两根线条用不同 cubic-bezier 分别控制位移和旋转，
 * 呈现"先收拢再交叉"的层次感。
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
    val progress by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = tween(
            durationMillis = 320,
            easing = FastOutSlowInEasing
        ),
        label = "hamburger"
    )

    val lineW = 20.dp
    val lineH = 2.dp
    val gap = 5.dp

    Column(
        modifier = modifier.size(size.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 上线：顺时针旋转 45°
        Box(
            modifier = Modifier
                .width(lineW)
                .height(lineH)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
                .rotate(progress * 45f)
        )
        Box(modifier = Modifier.height(gap))
        // 下线：逆时针旋转 -45°
        Box(
            modifier = Modifier
                .width(lineW)
                .height(lineH)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
                .rotate(-progress * 45f)
        )
    }
}
