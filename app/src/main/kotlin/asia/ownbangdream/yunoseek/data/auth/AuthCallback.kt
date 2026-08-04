package asia.ownbangdream.yunoseek.data.auth

import android.net.Uri

/** Strict callback parser shared by the Activity and JVM tests. */
data class AuthCallback(val ticket: String)

fun parseAuthCallback(uri: Uri?): AuthCallback? {
    if (uri == null || uri.scheme != AUTH_SCHEME || uri.host != AUTH_HOST || uri.path != AUTH_PATH) {
        return null
    }
    val ticket = uri.getQueryParameter("ticket")?.trim().orEmpty()
    return ticket.takeIf { it.isNotEmpty() }?.let(::AuthCallback)
}

private const val AUTH_SCHEME = "yunoseek"
private const val AUTH_HOST = "auth"
private const val AUTH_PATH = "/callback"
