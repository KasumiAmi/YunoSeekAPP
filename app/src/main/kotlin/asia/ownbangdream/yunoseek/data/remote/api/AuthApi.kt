package asia.ownbangdream.yunoseek.data.remote.api

import asia.ownbangdream.yunoseek.data.remote.dto.AuthConfigDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthExchangeResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthHandoffClaimRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthHandoffClaimResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthMeResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthSnapshotRequestDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthSnapshotResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthTicketRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {

    @GET("api/auth/config")
    suspend fun getConfig(): AuthConfigDto

    @GET("api/auth/me")
    suspend fun getMe(): AuthMeResponseDto

    @POST("api/auth/logout")
    suspend fun logout()

    @GET("api/auth/account/snapshot")
    suspend fun getAccountSnapshot(): AuthSnapshotResponseDto

    @POST("api/auth/account/snapshot")
    suspend fun syncAccountSnapshot(@Body request: AuthSnapshotRequestDto): AuthSnapshotResponseDto

    @POST("api/auth/handoff/claim")
    suspend fun claimHandoff(@Body request: AuthHandoffClaimRequestDto): AuthHandoffClaimResponseDto

    @POST("api/auth/mobile/exchange")
    suspend fun exchangeMobileTicket(@Body request: AuthTicketRequestDto): AuthExchangeResponseDto

    suspend fun exchangeMobileTicket(ticket: String): AuthExchangeResponseDto =
        exchangeMobileTicket(AuthTicketRequestDto(ticket))
}
