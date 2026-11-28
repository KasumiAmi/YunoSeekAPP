package asia.ownbangdream.yunoseek.data.repository

import asia.ownbangdream.yunoseek.data.remote.RetryPolicy
import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnnouncementRepository @Inject constructor(
    private val api: YunoSeekApi
) {
    suspend fun getAnnouncement(): AnnouncementDto =
        RetryPolicy.execute(maxAttempts = 2) { api.getAnnouncement() }
}
