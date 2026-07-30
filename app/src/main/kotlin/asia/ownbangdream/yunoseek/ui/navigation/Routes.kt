// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/navigation/Routes.kt
package asia.ownbangdream.yunoseek.ui.navigation

/**
 * 导航路由常量（spec 9.1）。
 *
 * Phase 5.3 仅启用 CHAT / ABOUT / LICENSES / SCHEDULE；
 * MIGRATION / SETTINGS / ARCHIVE / HANDOFF 路由占位，待后续 Phase 接入。
 */
object Routes {
    const val MIGRATION = "migration"
    const val CHAT = "chat"
    const val SETTINGS = "settings"
    const val ARCHIVE = "archive"
    const val HANDOFF = "handoff"
    const val SCHEDULE = "schedule"
    const val ABOUT = "about"
    const val LICENSES = "licenses"
}
