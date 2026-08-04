# Three-Button Navigation Insets Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Keep the existing edge-to-edge design while ensuring bottom floating content stays above Android's three-button navigation bar, gesture navigation area, or IME.

**Architecture:** Consume bottom system insets at the boundaries of the two floating surfaces that currently ignore them: `ConversationSidebar` and `Composer`. Keep the full-screen background, scrim, and top bar unchanged. Use the union of IME and navigation-bar insets for the composer so the larger active inset wins without double padding.

**Tech Stack:** Native Android, Jetpack Compose, Material 3, Gradle/JUnit 5, ADB emulator validation.

## Global Constraints

- This branch is native Android; do not introduce Expo or web dependencies.
- Preserve `enableEdgeToEdge()` and the existing top-bar/background composition.
- Do not modify unrelated worktree changes from other agents.
- Verify three-button navigation (`navigation_mode=0`) and keep gesture/IME behavior intact.

---

### Task 1: Add the inset regression contract

**Files:**
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffoldTest.kt`
- Existing implementation: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffold.kt`

**Interfaces:** Preserve `overlayContentInsets(navigationBar: Dp): OverlayContentInsets`; it must continue returning `top = 0.dp` and `bottom = navigationBar`.

- [x] **Step 1: Add the focused regression test**

```kotlin
@Test
fun `three button navigation inset is reserved at the content boundary`() {
    val result = overlayContentInsets(navigationBar = 48.dp)

    assertThat(result.bottom).isEqualTo(48.dp)
}
```

- [x] **Step 2: Run the focused test**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*OverlayScaffoldTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: all `OverlayScaffoldTest` cases pass. If this contract already passes, retain it as the documented regression guard and do not change the helper.

### Task 2: Protect the conversation drawer

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotionTest.kt`

**Interfaces:** Keep `ConversationSidebar` parameters and drawer animation unchanged. Apply the navigation inset after the glass/background modifier so the sidebar background can extend behind the system bar while the account row and `BottomNav` are laid out above it.

- [x] **Step 1: Add the import**

```kotlin
import androidx.compose.foundation.layout.navigationBarsPadding
```

- [x] **Step 2: Apply the content inset to the root column**

```kotlin
Column(
    modifier = modifier
        .fillMaxHeight()
        .width(sidebarWidth)
        .then(glassModifier)
        .navigationBarsPadding()
) {
```

- [x] **Step 3: Run drawer tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*DrawerMotionTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: all drawer animation and touch-target tests pass.

### Task 3: Protect the chat composer from navigation bars and IME

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotionTest.kt`

**Interfaces:** Keep the composer anchored to `Alignment.BottomCenter`. Replace the current IME-only conditional with the union of `WindowInsets.ime` and `WindowInsets.navigationBars`.

- [x] **Step 1: Replace only the composer inset modifier**

Replace:

```kotlin
.then(
    if (drawerOpen) Modifier
    else Modifier.windowInsetsPadding(WindowInsets.ime)
)
```

with:

```kotlin
.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
```

This keeps the composer above the nav bar while the drawer is open and uses the larger IME inset when the keyboard is visible.

- [x] **Step 2: Run the focused compile/test cycle**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*OverlayScaffoldTest' --tests '*DrawerMotionTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: compilation succeeds and all focused tests pass.

### Task 4: Full verification on the three-button emulator

**Files:**
- Build: `app/build/outputs/apk/debug/app-debug.apk`
- Evidence: `artifacts/adb/three-button-drawer-after.png`
- Evidence: `artifacts/adb/three-button-composer-after.png`

- [x] **Step 1: Run the complete unit suite**

```powershell
.\gradlew.bat :app:testDebugUnitTest --no-daemon --no-configuration-cache --console=plain
```

Expected: failures, errors, and skipped tests are all zero.

- [x] **Step 2: Install the debug APK**

```powershell
.\gradlew.bat :app:installDebug --no-daemon --no-configuration-cache --console=plain
```

- [x] **Step 3: Verify the drawer**

```powershell
adb shell settings get secure navigation_mode
adb shell am force-stop asia.ownbangdream.yunoseek
adb shell monkey -p asia.ownbangdream.yunoseek 1
```

After the splash completes, open the drawer and capture `three-button-drawer-after.png`. The bottom settings/profile row must be entirely above the navigation bar frame; no icon may be hidden behind the triangle/circle/square buttons.

- [x] **Step 4: Verify the composer**

Close the drawer, focus the message input, and capture `three-button-composer-after.png`. The composer card and send/action buttons must remain above the navigation bar; when the IME is shown, the card must move above the IME without an extra blank gap.

- [x] **Step 5: Check the final diff**

```powershell
git diff --check -- app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffold.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffoldTest.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotionTest.kt
```

Expected: no whitespace errors and no unrelated files changed.
