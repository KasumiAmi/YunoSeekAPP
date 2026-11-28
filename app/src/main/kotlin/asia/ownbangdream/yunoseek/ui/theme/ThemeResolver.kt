package asia.ownbangdream.yunoseek.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import asia.ownbangdream.yunoseek.ui.profile.Profiles
import asia.ownbangdream.yunoseek.ui.profile.colorContrastRatio
import kotlin.math.abs

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Resolves a character-seeded Material 3 Expressive tonal palette with full surface container roles
 * and WCAG AA (>= 4.5:1) primary/container contrast across Light and Dark modes.
 */
object ThemeResolver {

    internal const val MIN_CONTRAST_AA = 4.5f

    private data class SeedSpec(
        val key: String,
        val seed: Color,
        val secondarySeed: Color,
        val tertiarySeed: Color,
        val lightPrimaryOverride: Color? = null,
        val darkPrimaryOverride: Color? = null,
    )

    private val specs: Map<String, SeedSpec> = mapOf(
        Profiles.MIYAKO.key to SeedSpec(
            key = Profiles.MIYAKO.key,
            seed = Color(0xFF9977CC),
            secondarySeed = Color(0xFF6B5B8E),
            tertiarySeed = Color(0xFF8C5374),
        ),
        Profiles.YUNO.key to SeedSpec(
            key = Profiles.YUNO.key,
            seed = Color(0xFFEE5577),
            secondarySeed = Color(0xFF7B545F),
            tertiarySeed = Color(0xFF7D5836),
        ),
        Profiles.RITSU.key to SeedSpec(
            key = Profiles.RITSU.key,
            seed = Color(0xFF4477CC),
            secondarySeed = Color(0xFF565F73),
            tertiarySeed = Color(0xFF705574),
        ),
        Profiles.ARALE.key to SeedSpec(
            key = Profiles.ARALE.key,
            seed = Color(0xFFFFEE55),
            secondarySeed = Color(0xFF676040),
            tertiarySeed = Color(0xFF426652),
            lightPrimaryOverride = Color(0xFF6B5F00),
            darkPrimaryOverride = Color(0xFFE0CD36),
        ),
        Profiles.NONOKA.key to SeedSpec(
            key = Profiles.NONOKA.key,
            seed = Color(0xFFFFBBCC),
            secondarySeed = Color(0xFF77565F),
            tertiarySeed = Color(0xFF7C5939),
            lightPrimaryOverride = Color(0xFF984061),
            darkPrimaryOverride = Color(0xFFFFB0C8),
        ),
    )

    fun resolve(themeMode: ThemeMode, profileKey: String, systemDark: Boolean): ColorScheme {
        val useDark = when (themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> systemDark
        }
        val spec = specs[profileKey] ?: specs.getValue(Profiles.MIYAKO.key)
        return if (useDark) buildDarkScheme(spec) else buildLightScheme(spec)
    }

    private fun buildLightScheme(spec: SeedSpec): ColorScheme {
        val neutralTint = blendToward(Color(0xFFFCF8FB), spec.seed, 0.03f)
        val surface = blendToward(Color(0xFFFFFFFF), spec.seed, 0.025f)
        val primaryCandidate = spec.lightPrimaryOverride ?: ensureContrastOnBackground(
            base = darkenForLight(spec.seed),
            background = surface,
            preferDarker = true
        )
        val primary = ensureContrastOnBackground(
            base = primaryCandidate,
            background = surface,
            preferDarker = true
        )
        val onPrimary = Color.White.takeIf { colorContrastRatio(Color.White, primary) >= MIN_CONTRAST_AA }
            ?: Color(0xFF1A161F)

        val primaryContainer = blendToward(Color.White, spec.seed, 0.24f)
        val onPrimaryContainer = ensureContrastOnBackground(
            base = shiftLuminance(spec.seed, 0.14f),
            background = primaryContainer,
            preferDarker = true
        )

        val secondary = ensureContrastOnBackground(
            base = spec.secondarySeed,
            background = surface,
            preferDarker = true
        )
        val onSecondary = Color.White
        val secondaryContainer = blendToward(Color(0xFFF3EFF6), spec.secondarySeed, 0.20f)
        val onSecondaryContainer = ensureContrastOnBackground(
            base = shiftLuminance(spec.secondarySeed, 0.14f),
            background = secondaryContainer,
            preferDarker = true
        )

        val tertiary = ensureContrastOnBackground(
            base = spec.tertiarySeed,
            background = surface,
            preferDarker = true
        )
        val onTertiary = Color.White
        val tertiaryContainer = blendToward(Color(0xFFF7EEF2), spec.tertiarySeed, 0.22f)
        val onTertiaryContainer = ensureContrastOnBackground(
            base = shiftLuminance(spec.tertiarySeed, 0.14f),
            background = tertiaryContainer,
            preferDarker = true
        )

        val surfaceContainerLowest = Color.White
        val surfaceContainerLow = blendToward(Color(0xFFF8F6FA), spec.seed, 0.035f)
        val surfaceContainer = blendToward(Color(0xFFF3F0F6), spec.seed, 0.050f)
        val surfaceContainerHigh = blendToward(Color(0xFFECE9F0), spec.seed, 0.065f)
        val surfaceContainerHighest = blendToward(Color(0xFFE6E2EB), spec.seed, 0.080f)
        val surfaceVariant = blendToward(Color(0xFFE7E2EC), spec.seed, 0.070f)

        val onSurface = Color(0xFF1C1B1F)
        val onSurfaceVariant = ensureContrastOnBackground(
            base = Color(0xFF49454F),
            background = surfaceContainer,
            preferDarker = true
        )

        return lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = blendToward(Color.White, spec.seed, 0.60f),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = neutralTint,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = Color(0xFF313033),
            inverseOnSurface = Color(0xFFF4EFF4),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002),
            outline = Color(0xFF79747E),
            outlineVariant = blendToward(Color(0xFFCAC4D0), spec.seed, 0.08f),
            scrim = Color(0xFF000000),
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
        )
    }

    private fun buildDarkScheme(spec: SeedSpec): ColorScheme {
        val surface = blendToward(Color(0xFF131316), spec.seed, 0.035f)
        val surfaceContainerLowest = blendToward(Color(0xFF0E0E11), spec.seed, 0.025f)
        val surfaceContainerLow = blendToward(Color(0xFF1B1A1F), spec.seed, 0.045f)
        val surfaceContainer = blendToward(Color(0xFF201F25), spec.seed, 0.055f)
        val surfaceContainerHigh = blendToward(Color(0xFF2B2930), spec.seed, 0.068f)
        val surfaceContainerHighest = blendToward(Color(0xFF36343B), spec.seed, 0.082f)
        val surfaceVariant = blendToward(Color(0xFF2D2B33), spec.seed, 0.075f)

        val primaryBase = spec.darkPrimaryOverride ?: lightenForDark(spec.seed)
        val primary = ensureContrastOnBackground(
            base = primaryBase,
            background = surface,
            preferDarker = false
        )
        val onPrimary = ensureContrastOnBackground(
            base = shiftLuminance(spec.seed, 0.10f),
            background = primary,
            preferDarker = true
        )

        val primaryContainer = blendToward(Color(0xFF2D2735), spec.seed, 0.36f)
        val onPrimaryContainer = ensureContrastOnBackground(
            base = blendToward(Color.White, spec.seed, 0.22f),
            background = primaryContainer,
            preferDarker = false
        )

        val secondary = ensureContrastOnBackground(
            base = blendToward(Color.White, spec.secondarySeed, 0.36f),
            background = surface,
            preferDarker = false
        )
        val secondaryContainer = blendToward(Color(0xFF332D3B), spec.secondarySeed, 0.34f)
        val onSecondary = ensureContrastOnBackground(
            base = shiftLuminance(spec.secondarySeed, 0.10f),
            background = secondary,
            preferDarker = true
        )
        val onSecondaryContainer = ensureContrastOnBackground(
            base = blendToward(Color.White, spec.secondarySeed, 0.18f),
            background = secondaryContainer,
            preferDarker = false
        )

        val tertiary = ensureContrastOnBackground(
            base = blendToward(Color.White, spec.tertiarySeed, 0.36f),
            background = surface,
            preferDarker = false
        )
        val tertiaryContainer = blendToward(Color(0xFF2C252A), spec.tertiarySeed, 0.24f)
        val onTertiary = ensureContrastOnBackground(
            base = shiftLuminance(spec.tertiarySeed, 0.10f),
            background = tertiary,
            preferDarker = true
        )
        val onTertiaryContainer = ensureContrastOnBackground(
            base = blendToward(Color.White, spec.tertiarySeed, 0.18f),
            background = tertiaryContainer,
            preferDarker = false
        )

        val onSurface = Color(0xFFE6E1E6)
        val onSurfaceVariant = ensureContrastOnBackground(
            base = Color(0xFFCAC4D0),
            background = surfaceContainer,
            preferDarker = false
        )

        return darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = spec.lightPrimaryOverride ?: darkenForLight(spec.seed),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = surface,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = Color(0xFFE6E1E5),
            inverseOnSurface = Color(0xFF313033),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            outline = Color(0xFF938F99),
            outlineVariant = blendToward(Color(0xFF49454F), spec.seed, 0.08f),
            scrim = Color(0xFF000000),
            surfaceContainerLowest = surfaceContainerLowest,
            surfaceContainerLow = surfaceContainerLow,
            surfaceContainer = surfaceContainer,
            surfaceContainerHigh = surfaceContainerHigh,
            surfaceContainerHighest = surfaceContainerHighest,
        )
    }

    private fun darkenForLight(seed: Color): Color = Color(
        red = (seed.red * 0.62f).coerceIn(0f, 1f),
        green = (seed.green * 0.62f).coerceIn(0f, 1f),
        blue = (seed.blue * 0.62f).coerceIn(0f, 1f),
        alpha = 1f
    )

    private fun lightenForDark(seed: Color): Color = blendToward(seed, Color.White, 0.42f)

    private fun blendToward(base: Color, target: Color, ratio: Float): Color {
        val clamped = ratio.coerceIn(0f, 1f)
        return Color(
            red = base.red + (target.red - base.red) * clamped,
            green = base.green + (target.green - base.green) * clamped,
            blue = base.blue + (target.blue - base.blue) * clamped,
            alpha = 1f
        )
    }

    private fun shiftLuminance(color: Color, factor: Float): Color = Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = 1f
    )

    private fun ensureContrastOnBackground(
        base: Color,
        background: Color,
        preferDarker: Boolean
    ): Color {
        if (colorContrastRatio(base, background) >= MIN_CONTRAST_AA) return base
        val target = if (preferDarker) Color.Black else Color.White
        var low = 0f
        var high = 1f
        var best = base
        repeat(16) {
            val mid = (low + high) / 2f
            val candidate = blendToward(base, target, mid)
            if (colorContrastRatio(candidate, background) >= MIN_CONTRAST_AA) {
                best = candidate
                high = mid
            } else {
                low = mid
            }
            if (abs(high - low) < 0.002f) return@repeat
        }
        return if (colorContrastRatio(best, background) >= MIN_CONTRAST_AA) best else target
    }
}
