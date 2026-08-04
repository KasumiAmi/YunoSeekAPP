package asia.ownbangdream.yunoseek.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop

@Composable
fun Modifier.glassCapsule(
    backdrop: Backdrop,
    agslEnabled: Boolean,
    backdropEnabled: Boolean,
    shape: CornerBasedShape = RoundedCornerShape(23.dp)
): Modifier {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val capsuleBorder = if (isDark) {
        Color.White.copy(alpha = 0.2f)
    } else {
        Color.White.copy(alpha = 0.6f)
    }

    return if (agslEnabled && backdropEnabled) {
        this
            .shadow(2.dp, shape)
            .liquidGlass(
                backdrop = backdrop,
                shape = shape,
                config = LiquidGlassConfig(
                    refractionHeight = 15.dp,
                    refractionAmount = 12.dp,
                    blurRadius = 4.dp,
                    depthEffect = false,
                    chromaticAberration = 0f
                ),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
            .border(1.5.dp, capsuleBorder, shape)
    } else if (backdropEnabled) {
        this
            .shadow(2.dp, shape)
            .blurGlass(
                backdrop = backdrop,
                shape = shape,
                blurRadius = 8.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            )
            .border(1.5.dp, capsuleBorder, shape)
    } else {
        this
            .shadow(2.dp, shape)
            .clip(shape)
            .background(
                MaterialTheme.colorScheme.surface.copy(
                    alpha = if (isDark) 0.75f else 0.85f
                )
            )
            .border(1.5.dp, capsuleBorder, shape)
    }
}
