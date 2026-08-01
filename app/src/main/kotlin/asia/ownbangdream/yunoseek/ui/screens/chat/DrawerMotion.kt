package asia.ownbangdream.yunoseek.ui.screens.chat

import kotlin.math.roundToInt

internal const val sidebarSettingsTouchTargetDp = 48
internal const val sidebarSettingsEndInsetDp = 8

internal fun drawerProgress(drawerSlide: Float): Float =
    (1f - drawerSlide).coerceIn(0f, 1f)

internal fun drawerSlideForBackProgress(progress: Float): Float =
    progress.coerceIn(0f, 1f)

internal fun drawerOffsetPx(drawerSlide: Float, sidebarWidthPx: Int): Int =
    (-drawerSlide.coerceIn(0f, 1f) * sidebarWidthPx).roundToInt()

internal fun shouldUseSidebarBackdrop(themeBlocked: Boolean): Boolean = !themeBlocked
