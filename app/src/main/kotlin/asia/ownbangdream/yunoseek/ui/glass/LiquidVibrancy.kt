package asia.ownbangdream.yunoseek.ui.glass

// 移植自 lyricon `liquid/Vibrancy.kt`（Apache-2.0）。
// 饱和度/对比度提升，让折射内容更鲜艳通透（lyricon colorControls saturation=1.5）。

import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.colorControls

/** Lightweight stand-in for lyricon's `vibrancy()`. */
fun BackdropEffectScope.vibrancy() {
    colorControls(
        brightness = 0f,
        contrast = 1f,
        saturation = 1.5f,
    )
}
