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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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

internal fun overlayTopBarScrimAlpha(scrolled: Boolean): Float =
    if (scrolled) 0.96f else 0f

@Composable
fun OverlayScaffold(
    title: String,
    onBack: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    var scrollDistance by remember { mutableStateOf(0f) }
    val scrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                scrollDistance = (scrollDistance - available.y).coerceAtLeast(0f)
                return Offset.Zero
            }
        }
    }
    val topBarScrolled = scrollDistance > 0.5f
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
            .nestedScroll(scrollConnection)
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
            scrolled = topBarScrolled,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
