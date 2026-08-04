package asia.ownbangdream.yunoseek.ui.theme

internal data class SystemBarAppearance(
    val lightStatusBarIcons: Boolean,
    val lightNavigationBarIcons: Boolean
)

internal fun systemBarAppearanceFor(isDarkTheme: Boolean): SystemBarAppearance =
    SystemBarAppearance(
        lightStatusBarIcons = !isDarkTheme,
        lightNavigationBarIcons = !isDarkTheme
    )
