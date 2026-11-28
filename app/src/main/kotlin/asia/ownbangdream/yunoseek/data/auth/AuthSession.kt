package asia.ownbangdream.yunoseek.data.auth

import android.net.Uri
import asia.ownbangdream.yunoseek.data.remote.dto.AuthExchangeResponseDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthConfigDto
import asia.ownbangdream.yunoseek.data.remote.dto.AuthProviderDto
import asia.ownbangdream.yunoseek.data.remote.ServiceEndpoint
import kotlinx.serialization.Serializable

/**
 * The token stored here is the YunoSeek server session token returned after
 * mobile ticket exchange. It is not an OAuth provider access token.
 */
@Serializable
data class AuthSession(
    val accountId: String,
    val displayName: String,
    val provider: String,
    val accessToken: String,
    val expiresAt: Long,
    val avatarUrl: String = "",
    val providers: List<String> = emptyList()
)

fun AuthSession.providerDisplayLabel(): String {
    val seen = mutableSetOf<String>()
    val values = providers.ifEmpty { listOf(provider) }
        .map(String::trim)
        .filter(String::isNotEmpty)
        .filter { seen.add(it.lowercase()) }
        .map(::providerDisplayName)
    return values.joinToString("、").ifBlank { "未登录" }
}

private fun providerDisplayName(provider: String): String = when (provider.lowercase()) {
    "github" -> "GitHub"
    "microsoft" -> "Microsoft"
    "qq" -> "QQ"
    else -> provider
}

fun AuthConfigDto.availableProviders(): List<AuthProviderDto> {
    if (!enabled) return emptyList()
    return providers.mapNotNull { provider ->
        val normalized = AuthProviderLaunch.normalizeProvider(provider.id) ?: return@mapNotNull null
        provider.copy(id = normalized)
    }.distinctBy { it.id }
}

fun AuthExchangeResponseDto.toAuthSession(): AuthSession? {
    val account = account ?: return null
    val token = sessionToken.trim()
    val accountId = (account.id.ifBlank { this.accountId }).trim()
    if (token.isBlank() || accountId.isBlank()) return null
    val provider = account.providers.firstOrNull().orEmpty()
    return AuthSession(
        accountId = accountId,
        displayName = account.displayName,
        provider = provider,
        accessToken = token,
        expiresAt = expiresAt,
        avatarUrl = account.avatarUrl,
        providers = account.providers
    )
}

object AuthProviderLaunch {
    const val CALLBACK_URI = "yunoseek://auth/callback"
    const val DEFAULT_BASE_URL = ServiceEndpoint.BASE_URL_WITH_SLASH
    private const val START_CLIENT = "android"
    private val allowed = setOf("github", "microsoft", "qq")

    fun normalizeProvider(id: String): String? = id.trim().lowercase().takeIf(allowed::contains)

    fun buildLoginUrl(baseUrl: String, providerId: String): String? {
        val provider = normalizeProvider(providerId) ?: return null
        val base = baseUrl.trim().ifBlank { return null }
        return Uri.parse(if (base.endsWith('/')) base else "$base/")
            .buildUpon()
            .appendPath("auth")
            .appendPath(provider)
            .appendPath("start")
            .appendQueryParameter("client", START_CLIENT)
            .appendQueryParameter("returnTo", CALLBACK_URI)
            .build()
            .toString()
    }
}
