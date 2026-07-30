// app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt
package asia.ownbangdream.yunoseek

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import dagger.hilt.android.AndroidEntryPoint

/**
 * 单 Activity 入口。
 *
 * Phase 5.1：空 Compose，仅验证工程可编译可运行。
 * Phase 5.3+：替换为 NavHost + 各页面。
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ScaffoldPlaceholder()
                }
            }
        }
    }
}

@Composable
private fun ScaffoldPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("YunoSeek Compose - Phase 5.1 Scaffold")
    }
}

@Preview(showBackground = true)
@Composable
private fun ScaffoldPlaceholderPreview() {
    MaterialTheme {
        ScaffoldPlaceholder()
    }
}
