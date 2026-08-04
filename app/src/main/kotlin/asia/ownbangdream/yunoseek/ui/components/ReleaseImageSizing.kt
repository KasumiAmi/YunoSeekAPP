package asia.ownbangdream.yunoseek.ui.components

import kotlin.math.roundToInt

internal data class ReleaseImageIntrinsicSize(
    val widthPx: Int,
    val heightPx: Int
)

internal data class ReleaseImageDisplaySize(
    val widthPx: Int,
    val heightPx: Int
)

/** Fits an image inside the dialog bounds without upscaling or changing its aspect ratio. */
internal fun fitReleaseImageSize(
    sourceWidthPx: Int,
    sourceHeightPx: Int,
    maxWidthPx: Int,
    maxHeightPx: Int
): ReleaseImageDisplaySize {
    val safeSourceWidth = sourceWidthPx.coerceAtLeast(1)
    val safeSourceHeight = sourceHeightPx.coerceAtLeast(1)
    val safeMaxWidth = maxWidthPx.coerceAtLeast(1)
    val safeMaxHeight = maxHeightPx.coerceAtLeast(1)
    val scale = minOf(
        1.0,
        safeMaxWidth.toDouble() / safeSourceWidth,
        safeMaxHeight.toDouble() / safeSourceHeight
    )
    return ReleaseImageDisplaySize(
        widthPx = (safeSourceWidth * scale).roundToInt().coerceAtLeast(1),
        heightPx = (safeSourceHeight * scale).roundToInt().coerceAtLeast(1)
    )
}
