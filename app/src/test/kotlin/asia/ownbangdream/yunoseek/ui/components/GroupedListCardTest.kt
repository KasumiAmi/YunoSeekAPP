package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class GroupedListCardTest {

    @Test
    fun `groupedItemPosition handles single two and multi-item groups`() {
        assertThat(groupedItemPosition(0, 1)).isEqualTo(GroupedItemPosition.SINGLE)
        assertThat(groupedItemPosition(0, 2)).isEqualTo(GroupedItemPosition.TOP)
        assertThat(groupedItemPosition(1, 2)).isEqualTo(GroupedItemPosition.BOTTOM)
        assertThat(groupedItemPosition(0, 3)).isEqualTo(GroupedItemPosition.TOP)
        assertThat(groupedItemPosition(1, 3)).isEqualTo(GroupedItemPosition.MIDDLE)
        assertThat(groupedItemPosition(2, 3)).isEqualTo(GroupedItemPosition.BOTTOM)
    }

    @Test
    fun `groupedCardShape maps expressive outer and inner corner radii`() {
        assertThat(groupedCardShape(GroupedItemPosition.SINGLE))
            .isEqualTo(RoundedCornerShape(20.dp))
        assertThat(groupedCardShape(GroupedItemPosition.TOP))
            .isEqualTo(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
        assertThat(groupedCardShape(GroupedItemPosition.MIDDLE))
            .isEqualTo(RoundedCornerShape(4.dp))
        assertThat(groupedCardShape(GroupedItemPosition.BOTTOM))
            .isEqualTo(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
    }
}
