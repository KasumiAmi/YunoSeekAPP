# Drawer Interaction and Locale Refresh Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove drawer scrim press feedback, make the settings entry reliably tappable, and make profile-derived UI text refresh immediately after a locale change while leaving server announcements untouched.

**Architecture:** Keep the existing push-drawer geometry and gestures. Make the scrim a click consumer without an indication, keep the settings action inside a standard 48dp target, and carry the persisted locale through `ChatUiState` and explicit profile-localization APIs.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, kotlinx.coroutines `StateFlow`, JUnit 5, AssertJ, Mockito-Kotlin, Gradle Android unit tests, ADB.

## Global Constraints

- Work only on `feature/compose-rewrite`; do not switch to or modify `main`.
- Preserve unrelated dirty worktree changes and stage only this feature’s files.
- Do not translate, mutate, or refetch remote announcement content.
- Preserve drawer offset, scrim opacity, predictive back, backdrop behavior, and navigation callbacks.
- Follow TDD: each testable production behavior begins with a failing test.

---

### Task 1: Add failing regression tests

**Files:**
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotionTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModelConversationTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/profile/ProfileL10nTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/i18n/I18nTest.kt`

- [ ] **Step 1: Add the settings target invariant test**

```kotlin
@Test
fun `settings action keeps an accessible target inside the drawer`() {
    assertThat(sidebarSettingsTouchTargetDp).isGreaterThanOrEqualTo(48)
    assertThat(sidebarSettingsEndInsetDp).isGreaterThan(0)
}
```

- [ ] **Step 2: Add the explicit-locale translation test**

```kotlin
@Test
fun `translation can resolve explicit locale without changing global locale`() {
    I18n.setLocale(Locale.ZH_CN)
    val japanese = I18n.t("selfTalkWelcome", locale = Locale.JA_JP)
    assertThat(japanese).contains("独り言")
    assertThat(I18n.getLocale()).isEqualTo(Locale.ZH_CN)
}
```

- [ ] **Step 3: Add profile and ViewModel locale regression tests**

Use `welcomeTitleForProfile(yuno, Locale.JA_JP)` to assert the Japanese title. In `ChatViewModelConversationTest`, change a `MutableStateFlow<Settings>` from `ZH_CN` to `JA_JP`; assert `uiState.locale` and `uiState.welcomeTitle` change.

- [ ] **Step 4: Run the focused tests and verify RED**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.chat.DrawerMotionTest" --tests "asia.ownbangdream.yunoseek.ui.screens.chat.ChatViewModelConversationTest" --tests "asia.ownbangdream.yunoseek.ui.profile.ProfileL10nTest" --tests "asia.ownbangdream.yunoseek.i18n.I18nTest" --no-daemon
```

Expected: compilation failures for the missing locale argument/state/constants, not unrelated failures.

### Task 2: Implement deterministic locale propagation

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/I18n.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/I18nCompose.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/profile/ProfileL10n.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModel.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ProfileModal.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`

- [ ] **Step 1: Add explicit locale lookup**

Extend `I18n.t` with `locale: Locale = currentLocale`, use it for the dictionary lookup, and keep existing two-argument callers compatible. Make composable `t()` retain and pass the locale returned by `rememberLocale()`.

- [ ] **Step 2: Thread locale through profile helpers**

Let `profileDisplayName`, `profileBio`, `welcomeTitleForProfile`, and `handoffDescriptionForProfile` accept an optional `Locale`. For Yuno’s welcome title call `I18n.t("selfTalkWelcome", locale = locale)`.

- [ ] **Step 3: Make ChatViewModel state change on locale changes**

Add `locale: Locale = Locale.ZH_CN` to `ChatUiState`. In the settings combine block set `locale = s.locale` and calculate `welcomeTitle` with `welcomeTitleForProfile(profile, s.locale)`.

- [ ] **Step 4: Pass locale to visible profile-derived UI**

Pass `uiState.locale` into `ChatTopBar`, `EmptyState`, `ProfileModal`, and `ConversationSidebar.profileName`; pass `settings.locale` into `Splash`. Use it for profile name/bio lookup. Do not pass it to `AnnouncementBanner`.

- [ ] **Step 5: Run focused tests and verify GREEN**

Run the Task 1 Gradle command again. Expected: all focused locale and drawer invariant tests pass.

### Task 3: Implement drawer interaction and touch target

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/DrawerMotion.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`

- [ ] **Step 1: Add target constants and use them in BottomNav**

Add `sidebarSettingsTouchTargetDp = 48` and `sidebarSettingsEndInsetDp = 8`. Replace the `20.dp.clickable` settings icon with a Material 3 `IconButton` using the target size and end inset; retain `t("settings")` as content description.

- [ ] **Step 2: Remove only the scrim indication**

Give the scrim a remembered `MutableInteractionSource` and use `clickable(enabled = drawerOpen, interactionSource = ..., indication = null)`. Retain the existing close callback and horizontal drag `pointerInput`.

- [ ] **Step 3: Run focused tests and compile the changed sources**

Run the Task 1 Gradle command and ensure the Material 3 clickable overload and target constants compile.

### Task 4: Full build and automated device verification

**Files:**
- Generated only: `app/build/outputs/apk/debug/app-debug.apk`, `docs/yunoseek-drawer-locale*.png`

- [ ] **Step 1: Run full tests and assemble Debug**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon
```

- [ ] **Step 2: Install and launch**

```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
adb shell am force-stop asia.ownbangdream.yunoseek
adb shell monkey -p asia.ownbangdream.yunoseek 1
```

- [ ] **Step 3: Verify drawer behavior**

Open the hamburger menu, tap a point in the exposed right-side scrim, and confirm the drawer closes without a crash. Reopen it, tap near the inside/right edge of the settings target, and confirm Settings opens. Capture screenshots.

- [ ] **Step 4: Verify locale behavior**

Switch `JA_JP` to `ZH_CN` and back. Confirm welcome title, sidebar labels, composer labels, and Settings labels follow the selected locale; confirm the remote announcement title/body remain unchanged. Scan for `FATAL EXCEPTION`.

### Task 5: Record and commit scoped changes

**Files:**
- Modify: `memory/2026-08-01.md`
- Commit only implementation, tests, spec, plan, and no unrelated dirty files.

- [ ] **Step 1: Review branch and diff boundary**

```powershell
git branch --show-current
git diff --check
git status --short
```

- [ ] **Step 2: Append test/device evidence to memory**

Record the two root causes, locale behavior, test/build/install results, screenshot paths, and that `main` was untouched.

- [ ] **Step 3: Commit scoped files**

```powershell
git add <only the files listed above>
git commit -m "fix(ui): stabilize drawer interactions and locale refresh"
```
