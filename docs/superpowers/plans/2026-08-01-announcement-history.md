# Announcement History Browsing Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Preserve all announcements returned by the existing API and expose them in a scrollable MD3 detail dialog while keeping the banner focused on the latest item.

**Architecture:** Add a pure DTO normalization helper that combines the envelope-level current item and its history array without duplicating the current item. Store the normalized list in `AnnouncementViewModel`, derive the existing single-item field from its first entry, and render that list with `LazyColumn` inside the existing `AlertDialog`.

**Tech Stack:** Kotlin, kotlinx.coroutines `StateFlow`, Jetpack Compose Material 3, JUnit 5, AssertJ, Mockito-Kotlin, Gradle Android test tasks, ADB.

## Global Constraints

- Work only on `feature/compose-rewrite`; do not switch to or modify `main`.
- Preserve unrelated dirty worktree changes; stage only files belonging to this feature.
- Do not change the API endpoint, DTO wire names, polling interval, read-state persistence, or banner-dismiss semantics.
- Follow TDD: each production behavior change starts with a test that fails for the intended reason.
- Validate with unit tests, Debug APK assembly, ADB installation, UI interaction, screenshots, and fatal-exception log scan.

---

### Task 1: Add failing tests for history normalization and ViewModel state

**Files:**
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementHistoryTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModelTest.kt`

**Interfaces:**
- The tests define `AnnouncementDto.toAnnouncementHistory(): List<AnnouncementDto>` as an internal production helper.
- `AnnouncementUiState.history` exposes the normalized list while `AnnouncementUiState.announcement` remains the newest entry.

- [ ] **Step 1: Write the failing normalization tests**

```kotlin
@Test
fun `history keeps all entries and removes duplicated envelope current item`() {
    val latest = AnnouncementDto("announcement-1", "最新", "正文1", updatedAt = 30L)
    val older = AnnouncementDto("announcement-2", "较旧", "正文2", updatedAt = 20L)
    val envelope = AnnouncementDto(
        title = latest.title,
        content = latest.content,
        updatedAt = latest.updatedAt,
        announcements = listOf(latest, older)
    )

    assertThat(envelope.toAnnouncementHistory()).containsExactly(latest, older)
}

@Test
fun `history falls back to envelope current item when array is empty`() {
    val current = AnnouncementDto("current", "当前", "正文")

    assertThat(current.toAnnouncementHistory()).containsExactly(current)
}
```

- [ ] **Step 2: Add a ViewModel regression assertion**

```kotlin
@Test
fun `successful refresh exposes complete history and newest announcement`() = runTest(dispatcher) {
    val latest = AnnouncementDto("a1", "Latest", "Body 1", updatedAt = 30L)
    val older = AnnouncementDto("a2", "Older", "Body 2", updatedAt = 20L)
    whenever(repository.getAnnouncement()).thenReturn(
        AnnouncementDto(
            title = latest.title,
            content = latest.content,
            updatedAt = latest.updatedAt,
            announcements = listOf(latest, older)
        )
    )
    val vm = AnnouncementViewModel(repository, settingsRepository)

    runCurrent()

    assertThat(vm.state.value.announcement).isEqualTo(latest)
    assertThat(vm.state.value.history).containsExactly(latest, older)
}
```

- [ ] **Step 3: Run only the new tests and verify the intended RED state**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.chat.AnnouncementHistoryTest" --tests "asia.ownbangdream.yunoseek.ui.screens.chat.AnnouncementViewModelTest" --no-daemon
```

Expected: compilation/test failure because `toAnnouncementHistory()` and `AnnouncementUiState.history` do not yet exist, not because of a typo in the test.

### Task 2: Implement normalization and state retention

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementHistory.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModel.kt`

**Interfaces:**
- Produce `internal fun AnnouncementDto.toAnnouncementHistory(): List<AnnouncementDto>`.
- Produce `AnnouncementUiState.history: List<AnnouncementDto>`.

- [ ] **Step 1: Implement the minimal normalizer**

```kotlin
internal fun AnnouncementDto.toAnnouncementHistory(): List<AnnouncementDto> {
    val entries = announcements.filter(::hasAnnouncementContent)
    val envelopeCurrent = takeIf(::hasAnnouncementContent)
    if (entries.isEmpty()) return listOfNotNull(envelopeCurrent)

    return buildList {
        envelopeCurrent
            ?.takeIf { current -> entries.none { it.matchesAnnouncement(current) } }
            ?.let(::add)
        entries.forEach { entry ->
            if (none { it.matchesAnnouncement(entry) }) add(entry)
        }
    }
}
```

Use `id` when both records have ids; otherwise compare trimmed title/content and compatible `updatedAt` values so the real envelope-level duplicate is removed.

- [ ] **Step 2: Store the normalized list and derive the current item**

Replace the single mutable announcement flow with `MutableStateFlow<List<AnnouncementDto>>(emptyList())`. In the combined state, set:

```kotlin
val latest = items.firstOrNull()
val identity = announcementIdentity(latest)
AnnouncementUiState(
    announcement = latest,
    history = items,
    unread = identity != null && identity != settings.announcementSeen,
    bannerDismissed = identity != null && identity == dismissed,
    detailVisible = details,
    loading = isLoading
)
```

Refresh, open, and dismiss operations must all use the first history item as the current announcement. Preserve the existing mutex, cancellation handling, failure retention, and dismissal reset behavior.

- [ ] **Step 3: Run the focused tests and verify GREEN**

Run the Task 1 Gradle command again. Expected: all `AnnouncementHistoryTest` and `AnnouncementViewModelTest` tests pass.

### Task 3: Render all history in the existing MD3 dialog

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBannerTest.kt`

**Interfaces:**
- `AnnouncementBanner` continues to accept `AnnouncementUiState` and the same callbacks.
- The banner uses `state.announcement`; the dialog uses `state.history`.

- [ ] **Step 1: Add a pure display compatibility test**

Add a pure test proving that a state created by older callers with only `announcement` still produces a one-item display list:

```kotlin
@Test
fun `display history falls back to current announcement when history is absent`() {
    val current = AnnouncementDto("a1", "Current", "Body")

    assertThat(AnnouncementUiState(announcement = current).announcementsForDisplay())
        .containsExactly(current)
}
```

- [ ] **Step 2: Run the focused banner test and verify RED**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.components.AnnouncementBannerTest" --no-daemon
```

Expected: compilation failure because `announcementsForDisplay()` does not yet exist.

- [ ] **Step 3: Implement the history list UI**

Keep the existing banner body unchanged. Add:

```kotlin
internal fun AnnouncementUiState.announcementsForDisplay(): List<AnnouncementDto> =
    history.ifEmpty { listOfNotNull(announcement) }
```

Replace the dialog’s single-item `Column` with a `LazyColumn` using `itemsIndexed(announcementsForDisplay())` and a stable index-qualified key. Each item renders title, optional update time, converted body with the existing `HtmlCompat` path, and `HorizontalDivider` between entries. Constrain the list with `fillMaxWidth()` and `heightIn(min = 96.dp, max = 440.dp)` so a long history remains scrollable inside the dialog. Use the existing `announcementDisplayTitle`, `announcementDisplayDate`, `t("announcementUpdated")`, and close callback. Do not add a second navigation destination.

- [ ] **Step 4: Run focused ViewModel and banner tests**

Run both test classes from Tasks 1 and 3. Expected: all pass with no new failures.

### Task 4: Full verification and device validation

**Files:**
- Generated/ignored output only: `app/build/outputs/apk/debug/app-debug.apk`, `docs/yunoseek-announcement-history*.png`

- [ ] **Step 1: Run the complete unit-test suite and assemble Debug**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon
```

Expected: `BUILD SUCCESSFUL`, zero failed/error tests, and a fresh Debug APK.

- [ ] **Step 2: Install and launch on the connected device**

```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
adb shell am force-stop asia.ownbangdream.yunoseek
adb shell monkey -p asia.ownbangdream.yunoseek 1
```

Expected: install succeeds and the chat screen starts without a crash.

- [ ] **Step 3: Automate UI verification**

Use `uiautomator dump` to find the announcement title, tap its bounds, capture the dialog screenshot, swipe upward within the dialog, dump the UI again, and confirm an older known title such as `✅对话服务后端已维护完成` is present. Capture before/after screenshots under `docs/`.

- [ ] **Step 4: Scan runtime logs**

```powershell
adb logcat -d -t 1200 | Select-String 'FATAL EXCEPTION|AndroidRuntime'
```

Expected: no fatal exception or AndroidRuntime crash lines.

### Task 5: Commit scoped changes and record handoff

**Files:**
- Modify: `memory/2026-08-01.md`
- Commit only the new/modified announcement history implementation, tests, spec, and plan files.

- [ ] **Step 1: Review diff and confirm unrelated dirty files remain unstaged**

```powershell
git status --short
git diff --check
git diff -- app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModel.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt
```

- [ ] **Step 2: Append a concise memory note**

Record the root cause, the normalized history behavior, test/build/device evidence, and screenshot paths without rewriting prior entries.

- [ ] **Step 3: Commit only scoped files**

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementHistory.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModel.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementHistoryTest.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModelTest.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBannerTest.kt docs/superpowers/specs/2026-08-01-announcement-history-design.md docs/superpowers/plans/2026-08-01-announcement-history.md
git commit -m "feat(announcement): browse announcement history"
```
