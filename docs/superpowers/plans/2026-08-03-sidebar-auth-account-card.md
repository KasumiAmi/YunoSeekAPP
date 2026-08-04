# 侧边栏登录弹窗与账户卡片 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让侧边栏登录入口直接打开第三方登录弹窗，在设置页 Token 卡片下方展示账户信息与退出操作，并移除 Splash logo 外层底色。

**Architecture:** 复用一个 `AuthAccountDialog` 组件；`MainActivity` 负责侧边栏入口触发的根级弹窗和账户会话展示数据，导航链路只传递 `onAuthRequest` 与 `AuthSession`；`SettingsScreen` 使用独立账户卡片并继续使用现有 `SettingsViewModel` 认证流。头像展示采用统一的失败回退策略，不新增网络接口。

**Tech Stack:** Kotlin 2.x、Jetpack Compose Material 3、Hilt、Coil Compose、DataStore、JUnit 5/AssertJ、Gradle Android unit tests。

## Global Constraints

- 当前分支是原生 Compose `feature/compose-rewrite`，不得恢复或引入 Expo/RN 页面实现。
- 不修改服务器 OAuth、移动端 ticket callback、账户快照同步和引继码协议。
- 用户头像 URL 为空或加载失败时必须显示 Material `AccountCircle` 占位。
- 退出登录必须清除本地会话，即使服务端 logout 请求失败。
- 保留现有设置、Token 统计、聊天、引继码和 Splash 动画时序。
- 工作区已有大量用户修改；只编辑本计划列出的文件，不重置、覆盖或清理无关改动。

---

### Task 1: Add tested authentication presentation helpers

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthSession.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/SidebarAuthEntry.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthSessionPresentationTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/SidebarAuthEntryTest.kt`

**Interfaces:**
- Produces `AuthSession.providerDisplayLabel()` for `GitHub`/`Microsoft`/`QQ` and safe fallback text for unknown or empty provider IDs.
- Produces `sidebarAuthEntry(session: AuthSession?)`, which describes anonymous and authenticated sidebar states without navigation semantics.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `provider ids are rendered as user facing channel names`() {
    val session = session(providers = listOf("github", "microsoft", "qq"))

    assertThat(session.providerDisplayLabel()).isEqualTo("GitHub、Microsoft、QQ")
}

@Test
fun `empty providers fall back to anonymous channel`() {
    assertThat(session(providers = emptyList(), provider = "").providerDisplayLabel())
        .isEqualTo("未登录")
}

@Test
fun `authenticated sidebar entry uses account and provider`() {
    val entry = sidebarAuthEntry(session(displayName = "Kasumi", providers = listOf("github")))

    assertThat(entry.title).isEqualTo("Kasumi")
    assertThat(entry.supporting).contains("GitHub")
}
```

- [ ] **Step 2: Run the focused tests to verify they fail**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*AuthSessionPresentationTest" --tests "*SidebarAuthEntryTest"
```

Expected: FAIL because the presentation extension and session-aware sidebar factory do not exist yet; the existing test still expects a settings destination.

- [ ] **Step 3: Write the minimal implementation**

Add a provider-label mapping in `AuthSession.kt`, with this behavior:

```kotlin
fun AuthSession.providerDisplayLabel(): String =
    (providers.ifEmpty { listOf(provider) })
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()
        .joinToString("、") { providerDisplayName(it) }
        .ifBlank { "未登录" }
```

Change `SidebarAuthEntry` so it receives the optional session and no longer models a settings destination. Anonymous state uses “登录与同步”; authenticated state uses the display name and provider label.

- [ ] **Step 4: Run the focused tests to verify they pass**

Run the same Gradle command. Expected: all focused tests pass.

### Task 2: Extract reusable auth UI and move the settings entry

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AuthAccountDialog.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AuthAccountCard.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt`

**Interfaces:**
- `AuthAccountDialog(session, providers, error, onLogin, onLogout, onRetry, onDismiss)` is shared by Settings and the Activity root.
- `AuthAccountCard(session, onClick, onLogout)` renders the independent settings account block below Token usage.
- `AuthAvatar(url, contentDescription, modifier)` renders a Coil image and falls back to `Icons.Filled.AccountCircle` on empty URL or image error.

- [ ] **Step 1: Add tests for the new pure avatar/provider-facing states**

Add assertions to the existing presentation tests for blank avatar URLs and authenticated/anonymous card labels. Keep these tests independent of network and Compose rendering.

- [ ] **Step 2: Run the focused tests to verify the new assertions fail**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*AuthSessionPresentationTest"
```

Expected: FAIL until the shared presentation behavior is wired.

- [ ] **Step 3: Extract the existing dialog with minimal UI changes**

Move the current `AuthAccountDialog` implementation out of `SettingsScreen.kt` into `ui/components/AuthAccountDialog.kt`. Keep the server-configured provider button behavior, retry action and logout callback. Add `AuthAccountCard` below the TokenUsageCard and use the existing `authSession` Flow.

The card must use:

```kotlin
AuthAvatar(
    url = session?.avatarUrl,
    contentDescription = session?.displayName ?: t("loginAndSync")
)
```

For an authenticated session, render the account display name, `providerDisplayLabel()` and a `TextButton` labeled “退出登录”. For an anonymous session, render the default avatar, anonymous supporting text and a click target that opens the dialog.

- [ ] **Step 4: Remove the old Appearance-row login entry**

Delete the existing `SettingsRow(title = "登录与同步", ...)` from the Appearance group. Insert `AuthAccountCard` immediately after `TokenUsageCard` and keep the existing theme, language and liquid-glass rows in their original order.

- [ ] **Step 5: Update the sidebar row to use the shared avatar fallback**

Replace the fixed `AccountCircle` icon in `SidebarAuthEntryRow` with `AuthAvatar`, and pass the optional `AuthSession` into the row. Keep the row clickable and leave the actual click callback to the parent.

- [ ] **Step 6: Run unit tests and compile checks**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*AuthSessionPresentationTest" --tests "*SidebarAuthEntryTest" --tests "*SettingsViewModelTest"
```

Expected: PASS, with no Kotlin compilation errors.

### Task 3: Wire the sidebar to the root auth dialog

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/navigation/AppNavHost.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt`

**Interfaces:**
- `AppNavHost(..., authSession: AuthSession?, onAuthRequest: () -> Unit)` forwards account display data and the direct-popup callback to ChatScreen.
- `ChatScreen(..., authSession: AuthSession?, onAuthRequest: () -> Unit)` forwards them to ConversationSidebar.
- `MainActivity` owns `showAuthDialog`, loads the server auth provider list once, and renders the shared `AuthAccountDialog` outside the NavHost.

- [ ] **Step 1: Add a wiring test/compile contract before implementation**

Update `SidebarAuthEntryTest` to assert that the entry has no settings destination and is intended to be handled by the caller callback. The test must fail against the current destination-based implementation.

- [ ] **Step 2: Run the test to verify it fails**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*SidebarAuthEntryTest"
```

Expected: FAIL on the old `Routes.SETTINGS` expectation.

- [ ] **Step 3: Pass the callback and session through navigation**

Change the Chat route call chain so the sidebar invokes `onAuthRequest()` instead of `navController.navigate(Routes.SETTINGS)`. The root callback must only set `showAuthDialog = true`; it must not mutate the navigation back stack.

- [ ] **Step 4: Add root provider loading and dialog actions**

In `MainActivity`, normalize the server provider config using `AuthProviderLaunch.normalizeProvider`. On login, build the existing `yunoseek://auth/callback` URL and launch it with `Intent.ACTION_VIEW`. On retry, clear the repository error and reload configuration/account metadata. On logout, call `authApi.logout()` best-effort and always call `authSessionRepository.clear()` plus `clearError()`.

- [ ] **Step 5: Run focused tests and compile**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*SidebarAuthEntryTest" --tests "*AuthCallbackTest" --tests "*AuthSessionRepositoryTest"
.\gradlew.bat :app:compileDebugKotlin
```

Expected: all tests pass and Kotlin compilation succeeds.

### Task 4: Remove the Splash logo background and run full verification

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/splash/SplashTimelineTest.kt` (only if a source-level logo presentation assertion is added)

- [ ] **Step 1: Add a focused presentation assertion if needed**

If the Splash layout helper is extracted, add an assertion that the logo container uses no opaque background. Do not alter the existing 2440 ms timeline tests.

- [ ] **Step 2: Remove only the visual container background**

Delete `.clip(RoundedCornerShape(22.dp))` and `.background(brand)` from the logo wrapper. Keep the wrapper size, offset, scale, alpha and image padding unchanged.

- [ ] **Step 3: Run the complete JVM test suite**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Expected: PASS with zero failed tests.

- [ ] **Step 4: Build a debug APK**

Run:

```powershell
.\gradlew.bat :app:assembleDebug
```

Expected: exit code 0 and a generated debug APK under `app/build/outputs/apk/debug/`.

- [ ] **Step 5: Inspect the final change set**

Run:

```powershell
git diff --check
git status --short
```

Confirm only the planned feature files and the two documentation files changed in this task; do not reset or clean existing unrelated workspace changes.
