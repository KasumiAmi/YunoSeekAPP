package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto

internal fun AnnouncementDto.toAnnouncementHistory(): List<AnnouncementDto> {
    val entries = announcements.filter { it.hasAnnouncementContent() }
    val envelopeCurrent = takeIf { it.hasAnnouncementContent() }
    if (entries.isEmpty()) return listOfNotNull(envelopeCurrent)

    return buildList {
        envelopeCurrent
            ?.takeIf { current -> entries.none { it.matchesAnnouncement(current) } }
            ?.let(::add)
        entries.forEach { entry ->
            if (none { it.matchesAnnouncement(entry) }) add(entry)
        }
    }
}

private fun AnnouncementDto.hasAnnouncementContent(): Boolean =
    id.isNotBlank() || title.isNotBlank() || content.isNotBlank()

private fun AnnouncementDto.matchesAnnouncement(other: AnnouncementDto): Boolean {
    if (id.isNotBlank() && other.id.isNotBlank()) return id == other.id
    return title.trim() == other.title.trim() &&
        content.trim() == other.content.trim() &&
        (updatedAt == null || other.updatedAt == null || updatedAt == other.updatedAt)
}
