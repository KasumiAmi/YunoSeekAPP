package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class GroupedItemPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM
}

internal fun groupedCardShape(position: GroupedItemPosition): RoundedCornerShape = when (position) {
    GroupedItemPosition.SINGLE -> RoundedCornerShape(20.dp)
    GroupedItemPosition.TOP -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    GroupedItemPosition.MIDDLE -> RoundedCornerShape(4.dp)
    GroupedItemPosition.BOTTOM -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
}

internal fun groupedItemPosition(index: Int, count: Int): GroupedItemPosition = when {
    count <= 1 -> GroupedItemPosition.SINGLE
    index <= 0 -> GroupedItemPosition.TOP
    index >= count - 1 -> GroupedItemPosition.BOTTOM
    else -> GroupedItemPosition.MIDDLE
}

@Composable
fun GroupedListRow(
    position: GroupedItemPosition,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = groupedCardShape(position),
        color = containerColor
    ) {
        content()
    }
}
