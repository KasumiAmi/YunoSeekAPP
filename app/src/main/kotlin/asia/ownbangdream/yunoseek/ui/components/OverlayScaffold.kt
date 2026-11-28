package asia.ownbangdream.yunoseek.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

internal fun overlayTopBarGradientAlphas(): List<Float> =
    listOf(0.9f, 0.5f, 0f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlayScaffold(
    title: String,
    onBack: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopBarWithBack(
                title = title,
                onBack = onBack,
                containerColor = containerColor,
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(hostState = snackbarHostState)
            }
        },
        content = content
    )
}
