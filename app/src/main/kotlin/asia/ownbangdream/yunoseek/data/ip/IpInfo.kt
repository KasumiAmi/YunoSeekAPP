package asia.ownbangdream.yunoseek.data.ip

data class IpAttribution(
    val ip: String = "",
    val location: String = "暂不可用",
    val country: String? = null,
    val organization: String? = null,
    val isMainlandChina: Boolean = false
)
