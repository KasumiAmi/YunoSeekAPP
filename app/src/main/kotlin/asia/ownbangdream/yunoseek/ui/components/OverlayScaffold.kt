package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

internal data class OverlayContentInsets(
    val top: Dp,
    val bottom: Dp
)

internal fun overlayContentInsets(
    topBar: Dp,
    tappableElement: Dp
): OverlayContentInsets = OverlayContentInsets(
    top = topBar,
    bottom = tappableElement
)

internal fun overlayTopBarGradientAlphas(): List<Float> =
    listOf(0.9f, 0.5f, 0f)

@Composable
fun OverlayScaffold(
    title: String,
    onBack: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val topBarHeight = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding() + TopBarWithBackContentHeight
    val tappableElementBottom = WindowInsets.tappableElement
        .asPaddingValues()
        .calculateBottomPadding()
    val insets = overlayContentInsets(
        topBar = topBarHeight,
        tappableElement = tappableElementBottom
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(containerColor)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                if (snackbarHostState != null) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.tappableElement)
                    )
                }
            }
        ) {
            content(
                PaddingValues(
                    top = insets.top,
                    bottom = insets.bottom
                )
            )
        }

        TopBarWithBack(
            title = title,
            onBack = onBack,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
