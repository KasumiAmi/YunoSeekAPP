# 二级页面沉浸式系统栏与滚动顶栏实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让二级页面在手势导航下延伸到手势条下方，同时让固定顶栏只遮罩滚动经过的内容，并保留三键导航的底部安全区。

**Architecture:** `OverlayScaffold` 继续负责全屏背景和固定 `TopBarWithBack`。状态栏/顶栏高度作为滚动内容内部的顶部 padding，使首屏不重叠且后续滚动能经过顶栏；`WindowInsets.tappableElement` 则作为外层滚动视口的底部安全 padding，仅在三键导航下占用底部空间，手势导航下保持 0dp。

**Tech Stack:** Native Android, Jetpack Compose, Material 3, Gradle/JUnit 5, ADB emulator.

## Global Constraints

- 保留 `MainActivity.enableEdgeToEdge()`，不引入 Expo、Web 依赖或新的导航框架。
- 手势导航使用 `WindowInsets.tappableElement`，不能重新使用 `WindowInsets.navigationBars` 作为页面底部 padding。
- 不修改聊天页已完成的 Composer/侧边栏 inset 修复、导航动画、业务数据或其他 agent 的未关联改动。
- 共享顶栏内容高度必须只有一个定义，避免 `OverlayScaffold` 和 `TopBarWithBack` 发生高度漂移。
- 每个源码改动都要先补对应的纯函数/布局契约测试或最小回归证据，再运行测试和 ADB 验证。

---

### Task 1: 固化顶栏和系统栏 inset 契约

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/TopBarWithBack.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffold.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffoldTest.kt`

**Interfaces:**
- `TopBarWithBack.kt` exposes one internal `TopBarWithBackContentHeight = 58.dp` value used by both the top-bar layout and scaffold inset calculation.
- `overlayContentInsets(topBar: Dp, tappableElement: Dp): OverlayContentInsets` returns exactly the supplied top and bottom values.

- [x] **Step 1: Add failing inset contract tests**

```kotlin
@Test
fun `gesture navigation leaves content under the gesture handle`() {
    val result = overlayContentInsets(topBar = 82.dp, tappableElement = 0.dp)

    assertThat(result.top).isEqualTo(82.dp)
    assertThat(result.bottom).isEqualTo(0.dp)
}

@Test
fun `three button navigation reserves the tappable navigation bar`() {
    val result = overlayContentInsets(topBar = 82.dp, tappableElement = 48.dp)

    assertThat(result.top).isEqualTo(82.dp)
    assertThat(result.bottom).isEqualTo(48.dp)
}
```

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*OverlayScaffoldTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: the new tests fail because the current helper accepts only a navigation-bar value and always returns `top = 0.dp`.

- [x] **Step 2: Introduce the shared top-bar height**

In `TopBarWithBack.kt`, define:

```kotlin
internal val TopBarWithBackContentHeight = 58.dp
```

Use it in the row height and outer box height instead of repeating `58.dp`.

- [x] **Step 3: Switch the scaffold contract to tappable-element inset**

Update `OverlayScaffold.kt` to import `WindowInsets.statusBars`, `WindowInsets.tappableElement`, and calculate:

```kotlin
val topBarHeight = WindowInsets.statusBars
    .asPaddingValues()
    .calculateTopPadding() + TopBarWithBackContentHeight
val tappableElementBottom = WindowInsets.tappableElement
    .asPaddingValues()
    .calculateBottomPadding()
```

Pass both values to `overlayContentInsets`. Keep the full-screen background and fixed `TopBarWithBack` layering unchanged. Replace the snackbar’s `.navigationBarsPadding()` with:

```kotlin
.windowInsetsPadding(WindowInsets.tappableElement)
```

- [x] **Step 4: Run the focused contract test**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*OverlayScaffoldTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: all `OverlayScaffoldTest` cases pass.

### Task 2: Move direct scroll containers inside the overlay contract

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt`

**Interfaces:** `OverlayScaffold` keeps the existing content lambda and supplies `PaddingValues` representing internal scroll-content padding.

- [x] **Step 1: Make Settings’ LazyColumn full-screen with internal padding**

Replace:

```kotlin
LazyColumn(
    modifier = Modifier.fillMaxSize().padding(padding)
)
```

with:

```kotlin
LazyColumn(
    modifier = Modifier
        .fillMaxSize()
        .padding(bottom = padding.calculateBottomPadding()),
    contentPadding = PaddingValues(top = padding.calculateTopPadding())
)
```

The first token card then starts below the fixed top bar, while scrolling can carry it beneath the top-bar gradient.

- [x] **Step 2: Move About and Handoff padding after `verticalScroll`**

For both screens, change the modifier order from:

```kotlin
Modifier
    .fillMaxSize()
    .padding(padding)
    .verticalScroll(rememberScrollState())
```

to:

```kotlin
Modifier
    .fillMaxSize()
    .padding(bottom = padding.calculateBottomPadding())
    .verticalScroll(rememberScrollState())
    .padding(top = padding.calculateTopPadding())
```

Keep the existing horizontal and visual padding after the scaffold padding.

- [x] **Step 3: Give ScheduleContent the scaffold padding**

Keep the loading/error `Box` full-screen. Change the loaded branch to pass the padding into `ScheduleContent`:

```kotlin
is ScheduleUiState.Loaded -> ScheduleContent(
    data = s.data,
    nowMs = nowMs,
    scaffoldPadding = padding
)
```

Change `ScheduleContent` to accept `scaffoldPadding: PaddingValues` and combine it with the existing 16dp list padding:

```kotlin
contentPadding = PaddingValues(
    start = 16.dp,
    top = scaffoldPadding.calculateTopPadding() + 16.dp,
    end = 16.dp,
    bottom = 16.dp
)
```

The list remains full-screen so its logo/episode cards can pass under the top bar after scrolling.
The outer loading/content `Box` supplies `.padding(bottom = scaffoldPadding.calculateBottomPadding())` so three-button navigation reduces the viewport rather than merely adding unreachable list padding.

- [x] **Step 4: Run direct-scroll tests and compile**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*OverlayScaffoldTest' --tests '*Schedule*' --no-daemon --no-configuration-cache --console=plain
```

Expected: compilation succeeds and all selected tests pass.

### Task 3: Adapt structured secondary pages without reintroducing top overlap

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/archive/ArchiveScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/licenses/LicensesScreen.kt`

**Interfaces:** Preserve search, library loading, restore/delete actions, and route behavior.

- [x] **Step 1: Keep Archive’s fixed search field below the top bar**

Make the root `Column` full-screen. Use the following layout so the search field remains below the top bar and the list gets the bottom system inset:

```kotlin
Column(
    modifier = Modifier
        .fillMaxSize()
        .padding(bottom = padding.calculateBottomPadding())
) {
    OutlinedTextField(
        value = state.searchQuery,
        onValueChange = { vm.search(it) },
        placeholder = { Text(t("search")) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                top = padding.calculateTopPadding() + 16.dp,
                end = 16.dp,
                bottom = 16.dp
            ),
        singleLine = true
    )
    if (state.conversations.isEmpty()) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                text = "—",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.conversations, key = { it.id }) { conv ->
                ArchiveRow(
                    conv = conv,
                    onRestore = { vm.restore(conv.id) },
                    onDelete = { vm.delete(conv.id) }
                )
            }
        }
    }
}
```

The empty-state branch must use the same remaining content area and must not place text under the top-bar title.

- [x] **Step 2: Keep Licenses’ intro below the top bar and preserve bottom safety**

Keep the outer root full-screen and use the existing library container without replacing it:

```kotlin
Column(
    modifier = Modifier
        .fillMaxSize()
        .padding(bottom = padding.calculateBottomPadding())
) {
    Text(
        text = t("licensesIntro"),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(
            start = 16.dp,
            top = padding.calculateTopPadding() + 12.dp,
            end = 16.dp,
            bottom = 12.dp
        )
    )
    LibrariesContainer(
        libraries = libraries,
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
    )
}
```

- [x] **Step 3: Run the full unit suite after structured-page changes**

```powershell
.\gradlew.bat :app:testDebugUnitTest --no-daemon --no-configuration-cache --console=plain
```

Expected: failures, errors, and skipped tests are zero.

### Task 4: Build and verify both navigation modes and scroll behavior

**Files:**
- Build: `app/build/outputs/apk/debug/app-debug.apk`
- Evidence: `artifacts/adb/secondary-pages-gesture-top.png`
- Evidence: `artifacts/adb/secondary-pages-gesture-scrolled.png`
- Evidence: `artifacts/adb/secondary-pages-three-button.png`

- [x] **Step 1: Assemble and install the debug APK**

```powershell
.\gradlew.bat :app:assembleDebug :app:installDebug --no-daemon --no-configuration-cache --console=plain
```

- [x] **Step 2: Verify gesture navigation**

With `adb shell settings get secure navigation_mode` reporting `2`, launch Settings/About. Capture the initial page and confirm the first card begins below the title. Scroll upward and capture again; content must visibly pass behind the top-bar gradient. Confirm the final card/background extends to the gesture handle instead of stopping above it.

- [x] **Step 3: Verify three-button navigation**

Switch the emulator to `navigation_mode=0` if supported by the configured image, relaunch the same pages, and capture `secondary-pages-three-button.png`. Confirm bottom actions/content stay above the triangle/circle/square navigation frame. If the emulator refuses the mode change, record the existing three-button evidence from the previous inset fix and verify the new `tappableElement` contract with the unit test.

- [x] **Step 4: Audit runtime stability and diff**

```powershell
adb -s emulator-5554 logcat -d -b crash -t 160
git diff --check -- app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffold.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/TopBarWithBack.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/archive/ArchiveScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/licenses/LicensesScreen.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffoldTest.kt
```

Expected: no crash signatures and no whitespace errors. Do not stage or commit unrelated pre-existing changes.
