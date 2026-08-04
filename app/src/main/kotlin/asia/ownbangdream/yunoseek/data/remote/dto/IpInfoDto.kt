package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IpInfoDto(
    @SerialName("ip") val ip: String? = null,
    @SerialName("country") val country: String? = null,
    @SerialName("region") val region: String? = null,
    @SerialName("city") val city: String? = null,
    @SerialName("organization") val organization: String? = null
)
