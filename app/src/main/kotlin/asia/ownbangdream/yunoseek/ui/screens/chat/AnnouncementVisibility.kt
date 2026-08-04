package asia.ownbangdream.yunoseek.ui.screens.chat

/**
 * Keeps the announcement capsule useful without covering an active chat:
 * an unchanged announcement belongs to the empty new-chat surface, while a
 * newly arrived identity may interrupt an existing conversation once.
 */
internal object AnnouncementVisibility {
    fun shouldShow(
        isNewConversation: Boolean,
        hasNewArrival: Boolean,
        dismissed: Boolean
    ): Boolean = !dismissed && (isNewConversation || hasNewArrival)
}
