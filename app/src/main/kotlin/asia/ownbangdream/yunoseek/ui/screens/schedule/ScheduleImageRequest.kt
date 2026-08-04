package asia.ownbangdream.yunoseek.ui.screens.schedule

private const val OFFICIAL_IMAGE_PREFIX = "https://anime.bang-dream.com/"

internal const val SCHEDULE_IMAGE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

internal const val SCHEDULE_IMAGE_REFERER = "https://anime.bang-dream.com/yumemita/story/"

internal fun scheduleImageRequestHeaders(imageUrl: String): Map<String, String> {
    if (!imageUrl.startsWith(OFFICIAL_IMAGE_PREFIX)) return emptyMap()
    return mapOf(
        "User-Agent" to SCHEDULE_IMAGE_USER_AGENT,
        "Referer" to SCHEDULE_IMAGE_REFERER
    )
}

internal fun scheduleImageFallbackLabel(isJapanese: Boolean): String =
    if (isJapanese) "画像なし" else "暂无图片"
