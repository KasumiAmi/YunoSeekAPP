package asia.ownbangdream.yunoseek.ui.screens.chat

internal const val CHAT_TOP_BAR_SIDE_WIDTH_DP = 46
internal const val CHAT_TOP_BAR_SCHEDULE_WIDTH_DP = CHAT_TOP_BAR_SIDE_WIDTH_DP
internal const val CHAT_TOP_BAR_GAP_DP = 6
internal const val CHAT_TOP_BAR_HORIZONTAL_PADDING_DP = 6
internal const val CHAT_TOP_BAR_SCHEDULE_LABEL = ""

internal data class ChatTopBarSlotWidths(
    val title: Int,
    val schedule: Int
)

internal fun chatTopBarSlotWidths(screenWidthDp: Int): ChatTopBarSlotWidths {
    val fixedWidth =
        CHAT_TOP_BAR_SIDE_WIDTH_DP * 2 +
            CHAT_TOP_BAR_SCHEDULE_WIDTH_DP +
            CHAT_TOP_BAR_GAP_DP * 3 +
            CHAT_TOP_BAR_HORIZONTAL_PADDING_DP * 2
    return ChatTopBarSlotWidths(
        title = (screenWidthDp - fixedWidth).coerceAtLeast(0),
        schedule = CHAT_TOP_BAR_SCHEDULE_WIDTH_DP
    )
}
