package asia.ownbangdream.yunoseek.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class AuthProviderDto(
    @SerialName("id") val id: String = "",
    @SerialName("label") val label: String = ""
)

@Serializable
data class AuthConfigDto(
    @SerialName("enabled") val enabled: Boolean = false,
    @SerialName("providers") val providers: List<AuthProviderDto> = emptyList()
)

@Serializable
data class AuthAccountDto(
    @SerialName("id") val id: String = "",
    @SerialName("displayName") val displayName: String = "",
    @SerialName("avatarUrl") val avatarUrl: String = "",
    @SerialName("email") val email: String = "",
    @SerialName("emailVerified") val emailVerified: Boolean = false,
    @SerialName("providers") val providers: List<String> = emptyList()
)

@Serializable
data class AuthMeResponseDto(
    @SerialName("account") val account: AuthAccountDto? = null
)

@Serializable
data class AuthTicketRequestDto(
    @SerialName("ticket") val ticket: String
)

@Serializable
data class AuthExchangeResponseDto(
    @SerialName("accountId") val accountId: String = "",
    @SerialName("account") val account: AuthAccountDto? = null,
    @SerialName("sessionToken") val sessionToken: String = "",
    @SerialName("expiresAt") val expiresAt: Long = 0L
)

@Serializable
data class AuthSnapshotRequestDto(
    @SerialName("snapshot") val snapshot: JsonObject
)

@Serializable
data class AuthSnapshotResponseDto(
    @SerialName("snapshot") val snapshot: JsonObject? = null
)

@Serializable
data class AuthHandoffClaimRequestDto(
    @SerialName("token") val token: String
)

@Serializable
data class AuthHandoffClaimResponseDto(
    @SerialName("token") val token: String = "",
    @SerialName("snapshot") val snapshot: JsonObject? = null
)
