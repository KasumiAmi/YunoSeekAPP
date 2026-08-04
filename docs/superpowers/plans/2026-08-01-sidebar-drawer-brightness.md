# 侧边栏打开亮度跳变修复 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 修复侧边栏打开时因动画期间切换 backdrop/纯色渲染路径而出现的短暂压暗与亮度跳变。

**Architecture:** 保持当前聊天卡片 push drawer 结构不变。侧栏始终使用 `blurGlass`，并通过布局 `offset` 从屏幕外滑入，避免对包含 backdrop 消费者的整棵子树使用 `graphicsLayer` 动画；scrim 亮度由抽屉进度统一驱动。

**Tech Stack:** Kotlin、Jetpack Compose、miuix-blur `drawBackdrop`、JUnit 5、Gradle Android unit tests、ADB。

## Global Constraints

- 只修改当前 `feature/compose-rewrite` 分支，不切换或修改 `main`。
- 不改变后端、数据模型和原版 main 分支实现。
- 先写并运行失败回归测试，再写生产代码。
- 完成后必须运行全量单元测试和 Debug APK 编译。
- 编译成功后必须尝试通过 ADB 安装到已连接测试机。

### Task 1: 抽取抽屉动画纯函数并建立失败回归测试

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotion.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotionTest.kt`

**Interfaces:**
- Produces `drawerProgress(drawerSlide: Float): Float`，将关闭端 `1f` 映射为 `0f`，打开端 `0f` 映射为 `1f`，结果限制在 `[0f, 1f]`。
- Produces `drawerOffsetPx(drawerSlide: Float, sidebarWidthPx: Int): Int`，关闭时返回 `-sidebarWidthPx`，打开时返回 `0`。
- Produces `shouldUseSidebarBackdrop(themeBlocked: Boolean): Boolean`，只由主题保护状态决定，不由抽屉动画进度决定。

- [ ] **Step 1: Write the failing test**

在 `DrawerMotionTest.kt` 中写入以下测试：

```kotlin
class DrawerMotionTest {
    @Test
    fun `sidebar backdrop remains enabled while drawer animates`() {
        assertThat(shouldUseSidebarBackdrop(themeBlocked = false)).isTrue()
    }

    @Test
    fun `drawer progress maps closed and open endpoints`() {
        assertThat(drawerProgress(1f)).isEqualTo(0f)
        assertThat(drawerProgress(0f)).isEqualTo(1f)
        assertThat(drawerProgress(0.5f)).isEqualTo(0.5f)
    }

    @Test
    fun `sidebar starts fully offscreen and ends at zero offset`() {
        assertThat(drawerOffsetPx(1f, 300)).isEqualTo(-300)
        assertThat(drawerOffsetPx(0f, 300)).isEqualTo(0)
    }
}
```

- [ ] **Step 2: Run the focused test and verify it fails for the expected reason**

Run:

```powershell
$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.chat.DrawerMotionTest"
```

Expected: compilation fails because `DrawerMotion.kt` and its functions do not yet exist.

- [ ] **Step 3: Add the minimal pure functions**

Implement the three functions in `DrawerMotion.kt`:

```kotlin
package asia.ownbangdream.yunoseek.ui.screens.chat

import kotlin.math.roundToInt

internal fun drawerProgress(drawerSlide: Float): Float =
    (1f - drawerSlide).coerceIn(0f, 1f)

internal fun drawerOffsetPx(drawerSlide: Float, sidebarWidthPx: Int): Int =
    (-drawerSlide.coerceIn(0f, 1f) * sidebarWidthPx).roundToInt()

internal fun shouldUseSidebarBackdrop(themeBlocked: Boolean): Boolean = !themeBlocked
```

- [ ] **Step 4: Run the focused test and verify it passes**

Run the same focused Gradle test. Expected: all three tests pass.

- [ ] **Step 5: Commit the isolated motion/test unit**

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotion.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotionTest.kt
git commit -m "test(ui): lock drawer motion and backdrop invariants"
```

### Task 2: Remove the animation-time render-path switch

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt:123-148, 314-368`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt:89-117`

**Interfaces:**
- `ChatScreen` consumes `drawerProgress`, `drawerOffsetPx` and `shouldUseSidebarBackdrop`.
- `ConversationSidebar` keeps its existing `backdropEnabled` fallback API; the caller no longer passes an animation-dependent value.

- [ ] **Step 1: Replace dual alpha/slide animation state with progress-derived motion**

Keep `drawerSlide` as the single animated value. Remove `drawerAlpha`, `isDrawerAnimating`, and `sidebarBackdropEnabled`. Derive:

```kotlin
val drawerProgress = drawerProgress(drawerSlide)
val backdropEnabled = shouldUseSidebarBackdrop(themeBlocked)
```

- [ ] **Step 2: Drive scrim opacity from the same progress**

Replace `0.4f * drawerAlpha` with `0.4f * drawerProgress`. Keep the scrim in the same z-order and retain tap/swipe-to-close behavior.

- [ ] **Step 3: Animate the sidebar with layout offset only**

Replace the sidebar modifier's `graphicsLayer { alpha; translationX }` with:

```kotlin
.offset {
    IntOffset(drawerOffsetPx(drawerSlide, sidebarWidthPx.roundToInt()), 0)
}
```

Keep the sidebar composed while `drawerOpen || drawerSlide < 0.999f`, so the close animation can finish.

- [ ] **Step 4: Keep the sidebar on the stable blur path**

Pass `backdropEnabled` to `ConversationSidebar` instead of `sidebarBackdropEnabled`. Do not alter the sidebar's existing light/dark container alpha or shape in this task.

- [ ] **Step 5: Run the focused regression test**

Run `DrawerMotionTest` again. Expected: PASS, with no animation-dependent render-path logic remaining in `ChatScreen`.

### Task 3: Full verification, APK build, installation, and log update

**Files:**
- Modify: `memory/2026-08-01.md`

- [ ] **Step 1: Run the complete unit-test suite**

```powershell
$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest
```

Expected: `BUILD SUCCESSFUL` and zero failed tests.

- [ ] **Step 2: Build the Debug APK**

```powershell
$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat assembleDebug
```

Expected: `app/build/outputs/apk/debug/app-debug.apk` is produced.

- [ ] **Step 3: Install on the connected test device**

```powershell
adb devices
adb install -r "app/build/outputs/apk/debug/app-debug.apk"
```

Expected: one connected device and `Success` from `adb install`.

- [ ] **Step 4: Append evidence to the work log**

Append the exact test/build/install results, changed files, current branch, and the remaining manual check: open and close the sidebar repeatedly in light and dark themes and confirm there is no brightness jump.

- [ ] **Step 5: Review the diff without touching main**

```powershell
git status --short
git branch --show-current
git diff --check
```

Expected: branch is `feature/compose-rewrite`; only the intended experimental-branch files are changed; `git diff --check` reports no whitespace errors.
