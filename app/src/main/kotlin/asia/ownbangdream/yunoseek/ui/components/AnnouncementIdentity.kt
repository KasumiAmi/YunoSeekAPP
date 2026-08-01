package asia.ownbangdream.yunoseek.ui.components

import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto

/**
 * Stable identity for the single announcement returned by the server.
 * Content changes are intentionally treated as a new announcement.
 */
fun announcementIdentity(announcement: AnnouncementDto?): String? = announcement?.let {
    buildString {
        append(it.id).append('|')
            .append(it.date).append('|')
            .append(it.title).append('|')
            .append(it.content)
        it.updatedAt?.let { timestamp -> append('|').append(timestamp) }
    }
}
