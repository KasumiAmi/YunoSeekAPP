package asia.ownbangdream.yunoseek.ui.screens.chat

/**
 * Formats the server's cumulative model-token count without conflating an
 * unavailable value with a real zero.
 */
internal fun formatTokenUsage(totalTokens: Long?): String {
    val tokens = totalTokens?.coerceAtLeast(0L) ?: return "—"
    return when {
        tokens >= 1_000_000L -> String.format(java.util.Locale.US, "%.1fM", tokens / 1_000_000.0)
        tokens >= 1_000L -> String.format(java.util.Locale.US, "%.1fk", tokens / 1_000.0)
        else -> tokens.toString()
    }
}

internal fun tokenUsageDisplayText(totalTokens: Long?, hasError: Boolean): String =
    if (hasError) formatTokenUsage(null) else formatTokenUsage(totalTokens)
