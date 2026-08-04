# 顶栏主题色可读性优化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复浅粉、亮黄等浅色角色主题下聊天顶栏 Logo 后半段和公告图标对比度不足的问题。

**Architecture:** 新增一个位于 `ui/profile` 的纯颜色选择 helper，根据角色的 `themeReadable`/`themeContrast` 和 Material surface 对比度选择顶栏品牌前景色；对比度不足时回退到 `onSurface`。`ChatScreen` 计算一次该颜色并传给 `ChatTopBar` 与 `AnnouncementBanner`，不改变主题背景、玻璃效果或公告显示逻辑。

**Tech Stack:** Kotlin、Jetpack Compose、Material 3、AssertJ、Gradle Android unit tests。

## Global Constraints

- 当前工程是 Android 原生 Jetpack Compose 分支，不改回 Expo/RN 实现。
- 不调整胶囊尺寸、布局、玻璃背景、动画、公告内容渲染或主题切换流程。
- 不重置、清理或覆盖工作区中已有的用户改动；所有编辑仅限任务列出的文件。
- 可读性阈值固定为 4.0:1，以保留 Web 端现有的角色 `themeReadable` 品牌色并避免浅粉主题被误回退。

---

### Task 1: 建立可读品牌前景色 helper 与失败测试

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/profile/ProfileThemeColors.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/profile/ProfileThemeColorsTest.kt`

**Interfaces:**
- Produces `profileAccentContentColor(profile: Profile?, isDark: Boolean, surface: Color, fallback: Color): Color` for the chat UI.
- Produces `colorContrastRatio(first: Color, second: Color): Float` for deterministic tests and the selector.

- [ ] **Step 1: Write the failing tests**

```kotlin
class ProfileThemeColorsTest {
    private val lightSurface = Color(0xFFF5F6F8)
    private val darkSurface = Color(0xFF1D1F24)
    private val fallback = Color(0xFF1A1A2E)

    @Test
    fun `light profile uses readable brand color`() {
        val color = profileAccentContentColor(
            profile = Profiles.NONOKA,
            isDark = false,
            surface = lightSurface,
            fallback = fallback
        )
        assertThat(color).isEqualTo(Color(Profiles.NONOKA.themeReadable))
    }

    @Test
    fun `dark profile uses contrast color when it is readable`() {
        val color = profileAccentContentColor(
            profile = Profiles.MIYAKO,
            isDark = true,
            surface = darkSurface,
            fallback = fallback
        )
        assertThat(color).isEqualTo(Color(Profiles.MIYAKO.themeContrast))
    }

    @Test
    fun `dark light-theme profile falls back to surface foreground`() {
        val color = profileAccentContentColor(
            profile = Profiles.NONOKA,
            isDark = true,
            surface = darkSurface,
            fallback = fallback
        )
        assertThat(color).isEqualTo(fallback)
    }

    @Test
    fun `missing profile returns fallback`() {
        assertThat(
            profileAccentContentColor(null, false, lightSurface, fallback)
        ).isEqualTo(fallback)
    }
}
```

- [ ] **Step 2: Run the focused test to verify it fails**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*ProfileThemeColorsTest"
```

Expected: compilation fails because `ProfileThemeColors.kt` and `profileAccentContentColor` do not exist yet.

- [ ] **Step 3: Implement the minimal helper**

```kotlin
private const val MIN_READABLE_CONTRAST = 4.0f

internal fun profileAccentContentColor(
    profile: Profile?,
    isDark: Boolean,
    surface: Color,
    fallback: Color
): Color {
    profile ?: return fallback
    val candidate = if (isDark) Color(profile.themeContrast) else Color(profile.themeReadable)
    return if (colorContrastRatio(candidate, surface) >= MIN_READABLE_CONTRAST) {
        candidate
    } else {
        fallback
    }
}

internal fun colorContrastRatio(first: Color, second: Color): Float {
    val brightest = maxOf(first.luminance(), second.luminance())
    val darkest = minOf(first.luminance(), second.luminance())
    return (brightest + 0.05f) / (darkest + 0.05f)
}
```

- [ ] **Step 4: Run the focused test to verify it passes**

Run the same Gradle command. Expected: all `ProfileThemeColorsTest` cases pass.

### Task 2: Feed the selected color into the chat top bar

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt:285-430,598-726`

**Interfaces:**
- Consumes `profileAccentContentColor` from Task 1.
- Changes `ChatTopBar` to accept `brandContentColor: Color` alongside the existing `brandColor`.
- Passes the same selected color to `AnnouncementBanner` in Task 3.

- [ ] **Step 1: Compute the color beside the existing profile/brand values**

Use the existing `surfaceColor` and current profile:

```kotlin
val topBarBrandContentColor = profileAccentContentColor(
    profile = profile,
    isDark = surfaceColor.luminance() < 0.5f,
    surface = surfaceColor,
    fallback = MaterialTheme.colorScheme.onSurface
)
```

- [ ] **Step 2: Thread the color through `ChatTopBar`**

Add `brandContentColor: Color` to the private composable, pass it from the call site, and change only the new-conversation `Seek` text from `brandColor` to `brandContentColor`. Keep active-conversation profile names and all existing icon colors unchanged.

- [ ] **Step 3: Compile the chat source**

Run:

```powershell
.\gradlew.bat :app:compileDebugKotlin
```

Expected: `BUILD SUCCESSFUL`.

### Task 3: Apply the selected color to the announcement icon

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt:70-136`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt:432-444`

**Interfaces:**
- `AnnouncementBanner` gains `accentColor: Color = MaterialTheme.colorScheme.primary`, preserving the current default for any future call sites.

- [ ] **Step 1: Add the optional accent color parameter**

Add `accentColor` after `backdropEnabled`, then use it for the Campaign icon tint and unread indicator dot. Leave title, close icon, click handling, and announcement detail rendering unchanged.

- [ ] **Step 2: Pass the top-bar color from `ChatScreen`**

Pass `accentColor = topBarBrandContentColor` at the existing call site.

- [ ] **Step 3: Run focused regression tests and compile**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*AnnouncementContentTest" --tests "*AnnouncementVisibilityTest" --tests "*ProfileThemeColorsTest"
.\gradlew.bat :app:compileDebugKotlin
```

Expected: all selected tests pass and Kotlin compilation succeeds.

### Task 4: Full verification and release artifacts

**Files:**
- No additional source files.

- [ ] **Step 1: Run all Debug unit tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Expected: `BUILD SUCCESSFUL` with no failed tests.

- [ ] **Step 2: Build Debug and Release variants**

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

Expected: both variants complete successfully; Release continues to pass R8/lintVital.

- [ ] **Step 3: Check the patch for whitespace errors**

```powershell
git diff --check -- app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/profile/ProfileThemeColors.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/profile/ProfileThemeColorsTest.kt
```

Expected: no whitespace errors. Existing unrelated staged/unstaged changes remain untouched.
