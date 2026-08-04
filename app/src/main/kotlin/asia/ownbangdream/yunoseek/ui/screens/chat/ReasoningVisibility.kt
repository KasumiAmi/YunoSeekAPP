package asia.ownbangdream.yunoseek.ui.screens.chat

internal fun visibleReasoning(reasoningEnabled: Boolean, reasoning: String?): String? {
    return reasoning?.takeIf { reasoningEnabled && it.isNotBlank() }
}
