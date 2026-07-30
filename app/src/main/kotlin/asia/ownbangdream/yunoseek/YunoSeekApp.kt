// app/src/main/kotlin/asia/ownbangdream/yunoseek/YunoSeekApp.kt
package asia.ownbangdream.yunoseek

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * YunoSeek Application 入口。
 *
 * @HiltAndroidApp 触发 Hilt 代码生成，创建依赖注入容器。
 * 后续 Phase 5.2 会在此时初始化 Room / DataStore / i18n。
 */
@HiltAndroidApp
class YunoSeekApp : Application()
