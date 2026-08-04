package asia.ownbangdream.yunoseek.ui.screens.schedule

import asia.ownbangdream.yunoseek.data.remote.dto.Episode

internal fun Episode.localizedSynopsis(isJa: Boolean): String? {
    val preferred = if (isJa) synopsisJa else synopsisZh
    val fallback = if (isJa) synopsisZh else synopsisJa
    return sequenceOf(preferred, fallback)
        .mapNotNull { it?.trim() }
        .firstOrNull { it.isNotEmpty() }
}

internal fun Episode.safeImageUrls(): List<String> = imageUrls
    .asSequence()
    .map(String::trim)
    .filter { it.startsWith("https://") }
    .distinct()
    .take(3)
    .toList()
