// app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/splash/SplashTimeline.kt
package asia.ownbangdream.yunoseek.ui.splash

/**
 * Splash 阶段（spec 9.3）。
 */
enum class SplashPhase { LOGO, CHARACTER, TEXT, VERSION, FADE_OUT, DONE }

/**
 * Splash 时序状态机（spec 9.3）。
 *
 * 时序（ms）：
 * - 0     → LOGO（logo 缩放入场，480ms easeOut）
 * - 200   → CHARACTER（立绘淡入上移，480ms）
 * - 600   → TEXT（文字区淡入上移，480ms）
 * - 1000  → VERSION（版本号淡入，480ms）
 * - 1800  → FADE_OUT（整体淡出，640ms）
 * - 2440  → DONE
 *
 * 呼吸光斑为独立无限循环，不参与阶段切换。
 */
object SplashTimeline {
    const val CHARACTER_START = 200L
    const val TEXT_START = 600L
    const val VERSION_START = 1000L
    const val FADE_OUT_START = 1800L
    const val FADE_OUT_DURATION = 640L
    const val TOTAL: Long = FADE_OUT_START + FADE_OUT_DURATION // 2440

    fun phaseAt(elapsedMs: Long): SplashPhase = when {
        elapsedMs < CHARACTER_START -> SplashPhase.LOGO
        elapsedMs < TEXT_START -> SplashPhase.CHARACTER
        elapsedMs < VERSION_START -> SplashPhase.TEXT
        elapsedMs < FADE_OUT_START -> SplashPhase.VERSION
        elapsedMs < TOTAL -> SplashPhase.FADE_OUT
        else -> SplashPhase.DONE
    }
}
