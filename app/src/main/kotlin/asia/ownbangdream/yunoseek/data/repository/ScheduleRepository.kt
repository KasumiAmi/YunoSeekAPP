// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ScheduleRepository.kt
package asia.ownbangdream.yunoseek.data.repository

import asia.ownbangdream.yunoseek.data.remote.api.YunoSeekApi
import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import javax.inject.Inject

/**
 * 番剧放送日程 Repository（spec 6.1 / 9.6）。
 */
interface ScheduleRepository {
    suspend fun getAnimeSchedule(): AnimeScheduleDto
}

/**
 * 默认实现：直接委托 [YunoSeekApi.getAnimeSchedule]。
 */
class ScheduleRepositoryImpl @Inject constructor(
    private val api: YunoSeekApi
) : ScheduleRepository {
    override suspend fun getAnimeSchedule(): AnimeScheduleDto = api.getAnimeSchedule()
}
