package asia.ownbangdream.yunoseek.ui.screens.chat

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable

/**
 * The chat screen is an edge-to-edge surface. System bars should remain
 * visually transparent to the background, while interactive content only
 * reserves the area that can intercept touches.
 */
internal data class ChatEdgeToEdgeConfig(
    val scaffoldConsumesSystemBars: Boolean,
    val bottomProtectionUsesTappableElement: Boolean
)

internal val chatEdgeToEdgeConfig = ChatEdgeToEdgeConfig(
    scaffoldConsumesSystemBars = false,
    bottomProtectionUsesTappableElement = true
)

@Composable
internal fun chatScaffoldWindowInsets(): WindowInsets =
    if (chatEdgeToEdgeConfig.scaffoldConsumesSystemBars) {
        WindowInsets.systemBars
    } else {
        WindowInsets(0, 0, 0, 0)
    }

@Composable
internal fun chatBottomWindowInsets(): WindowInsets =
    if (chatEdgeToEdgeConfig.bottomProtectionUsesTappableElement) {
        WindowInsets.ime.union(WindowInsets.tappableElement)
    } else {
        WindowInsets.ime.union(WindowInsets.navigationBars)
    }

@Composable
internal fun chatSidebarWindowInsets(): WindowInsets =
    if (chatEdgeToEdgeConfig.bottomProtectionUsesTappableElement) {
        WindowInsets.tappableElement
    } else {
        WindowInsets.navigationBars
    }
