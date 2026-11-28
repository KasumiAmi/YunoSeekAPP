// app/src/main/kotlin/asia/ownbangdream/yunoseek/YunoSeekApp.kt
package asia.ownbangdream.yunoseek

import android.app.Application
import asia.ownbangdream.yunoseek.ui.markdown.MarkdownCache
import asia.ownbangdream.yunoseek.ui.markdown.MathWebViewPool
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class YunoSeekApp : Application() {

    override fun onLowMemory() {
        super.onLowMemory()
        MarkdownCache.clear()
        MathWebViewPool.clear()
    }
}
