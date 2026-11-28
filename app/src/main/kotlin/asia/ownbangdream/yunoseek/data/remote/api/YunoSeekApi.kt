// app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/api/YunoSeekApi.kt
package asia.ownbangdream.yunoseek.data.remote.api

import asia.ownbangdream.yunoseek.data.remote.dto.AnnouncementDto
import asia.ownbangdream.yunoseek.data.remote.dto.AnimeScheduleDto
import asia.ownbangdream.yunoseek.data.remote.dto.ApkUpdateDto
import asia.ownbangdream.yunoseek.data.remote.dto.ChatRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffCreateResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPullRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffPushRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.HandoffSyncResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.ModelHealthDto
import asia.ownbangdream.yunoseek.data.remote.dto.ServerConfigDto
import asia.ownbangdream.yunoseek.data.remote.dto.SummarizeRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.SummarizeResponseDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Streaming

interface YunoSeekApi {

    @GET("api/config")
    suspend fun getConfig(): ServerConfigDto

    @GET("api/model-health")
    suspend fun getModelHealth(): ModelHealthDto

    @GET("api/connection-ping")
    suspend fun connectionPing(): Response<Unit>

    @Streaming
    @POST("api/chat")
    suspend fun chatStream(@Body request: ChatRequestDto): ResponseBody

    @POST("api/summarize")
    suspend fun summarize(@Body request: SummarizeRequestDto): SummarizeResponseDto

    @POST("api/handoff/create")
    suspend fun createHandoff(): HandoffCreateResponseDto

    @POST("api/handoff/pull")
    suspend fun pullHandoff(@Body request: HandoffPullRequestDto): HandoffSyncResponseDto

    @POST("api/handoff/push")
    suspend fun pushHandoff(@Body request: HandoffPushRequestDto): HandoffSyncResponseDto

    @GET("api/anime-schedule")
    suspend fun getAnimeSchedule(): AnimeScheduleDto

    @GET("api/apk/version")
    suspend fun checkApkUpdate(
        @Query("current") versionCode: Int,
        @Query("abi") abi: String
    ): ApkUpdateDto

    @GET("api/announcement")
    suspend fun getAnnouncement(): AnnouncementDto
}
