package asia.ownbangdream.yunoseek.ui.screens.chat

import asia.ownbangdream.yunoseek.data.auth.AuthSession
import asia.ownbangdream.yunoseek.data.auth.providerDisplayLabel

internal data class SidebarAuthEntry(
    val title: String,
    val supporting: String
)

internal fun sidebarAuthEntry(session: AuthSession?): SidebarAuthEntry {
    if (session == null) {
        return SidebarAuthEntry(
            title = "登录与同步",
            supporting = "匿名模式 · 登录后同步账户数据"
        )
    }

    return SidebarAuthEntry(
        title = session.displayName.ifBlank { session.accountId },
        supporting = "登录渠道：${session.providerDisplayLabel()}"
    )
}
