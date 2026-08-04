package asia.ownbangdream.yunoseek.data.remote.api

import asia.ownbangdream.yunoseek.data.remote.dto.IpInfoDto
import retrofit2.http.GET

interface IpInfoApi {

    @GET("geoip")
    suspend fun getIpInfo(): IpInfoDto
}
