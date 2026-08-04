# Announcement, Handoff, Navigation and Settings Optimization Implementation Plan
> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Align the Android app with the approved announcement, route-status, handoff-sync, icon, navigation, and Material 3 settings requirements without regressing existing chat behavior.

**Architecture:** Keep the server contract as the source of truth for `chatRoute` and handoff merge behavior. Add small pure Android helpers for announcement visibility, announcement HTML blocks, route mapping, and handoff scheduling so behavior is unit-testable; keep rendering in Compose/Coil and synchronization in a singleton coordinator driven only while the app is foregrounded.

**Tech Stack:** Kotlin 2.x, Jetpack Compose Material 3, Room, Retrofit + kotlinx.serialization, Hilt, Coil 2.7, JUnit 5/AssertJ/Mockito-Kotlin, Gradle Android plugin.

## Global Constraints

- Preserve all existing staged Phase 6.5 work and unrelated user files in the dirty checkout.
- The root instruction requires checking the exact Expo SDK v57 documentation before code changes; this has been checked, but this implementation remains native Kotlin/Compose.
- Follow the main-branch handoff cadence: initial foreground sync after 8 seconds, then every 60 seconds, and immediate sync on foreground entry.
- Do not run handoff polling while the app is backgrounded; do not introduce a background worker for this scope.
- Do not add a WebView or a new rendering dependency for announcement images; use the existing Coil dependency.
- Main route status is green and fallback route status is yellow; a missing health response must not be shown as primary.
- The exact Simplified Chinese handoff usage label is `当前token用量（单账户统计数据）`.
- The Web entry URL is `https://yunoseek.ownbangdream.asia/`.
- The icon must be processed with the main-branch safe-zone approach: 1024px canvas, 66% content safe area, adaptive foreground, and monochrome foreground.

---

### Task 1: Add failing behavior tests and capture the current UI contract

**Files:**
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementVisibilityTest.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementContentTest.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffSyncCoordinatorTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ModelUsageRepositoryTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/i18n/I18nTest.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutLinksTest.kt`

**Interfaces:**
- The tests define `AnnouncementVisibility.shouldShow(...)`, `parseAnnouncementContent(...)`, `HandoffSyncCoordinator.syncIfReady(...)`, `ServiceRoute.fromJson(...)`, `handoffLocalUsage`, and `WEB_VERSION_URL` before production code is changed.

- [ ] **Step 1: Write the announcement visibility tests.** Cover: an empty selected conversation shows the current banner; a conversation with one message hides it; a new announcement identity overrides the active-conversation hide; dismissing the current identity stays hidden until a new identity arrives.
- [ ] **Step 2: Write the announcement content tests.** Assert that plain text survives parsing, an HTML `<img src="https://example.com/a.png" width="50%">` becomes an image block with URL and 0.5 width, and unsafe/non-http image sources are ignored without losing surrounding text.
- [ ] **Step 3: Write the route, handoff, copy, and URL tests.** Assert primary/fallback mapping, coordinator skips blank tokens and calls one sync for a valid token, the exact Chinese usage copy, and the exact Web URL.
- [ ] **Step 4: Run only the new tests.** Run `./gradlew.bat :app:testDebugUnitTest --tests "*AnnouncementVisibilityTest" --tests "*AnnouncementContentTest" --tests "*HandoffSyncCoordinatorTest" --tests "*AboutLinksTest" --tests "*ModelUsageRepositoryTest" --tests "*I18nTest"`.
- [ ] **Step 5: Confirm the expected red failure.** The failures must be missing production symbols/old behavior, not test compilation mistakes. Fix test setup errors until the tests fail for the intended behavior, then proceed.

### Task 2: Implement announcement visibility and rich image content

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementVisibility.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementContent.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModel.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`

**Interfaces:**
- `AnnouncementVisibility.shouldShow(isNewConversation: Boolean, hasNewArrival: Boolean, dismissed: Boolean): Boolean`.
- `parseAnnouncementContent(content: String): List<AnnouncementContentBlock>` where blocks are `Text(text: String)` and `Image(url: String, widthFraction: Float)`.
- `AnnouncementUiState` exposes the latest-identity arrival state needed by the screen, while existing read/dismiss behavior remains intact.

- [ ] **Step 1: Implement only enough pure helpers to make the new tests pass.** Keep image parsing limited to valid `http`/`https` URLs, normalize percentage widths to 0.2–1.0, and preserve text around image tags.
- [ ] **Step 2: Make `AnnouncementViewModel` track a new-arrival identity.** Reset it when a different announcement identity arrives; clear it only after the banner is consumed/dismissed, while preserving persisted read identity.
- [ ] **Step 3: Connect `ChatScreen` to the state machine.** Treat `selectedConversationId == null && messages.isEmpty()` as a new conversation; use the same predicate for banner height and rendering; hide the current banner when the first send begins, while allowing a later new announcement to show immediately.
- [ ] **Step 4: Replace `HtmlCompat.toString()` body rendering.** Render text blocks with Compose `Text` and image blocks with Coil `AsyncImage`, constrained to the dialog width and rounded corners; keep the banner capsule text-only.
- [ ] **Step 5: Run the focused announcement tests and the existing announcement suite.** Confirm green before touching the next subsystem.

### Task 3: Add route status to token usage and update handoff copy

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ServiceRoute.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ModelUsageRepository.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/TokenUsageCard.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ModelUsageRepositoryTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/i18n/I18nTest.kt`

**Interfaces:**
- `ServiceRoute` maps the existing `ModelHealthDto.chatRoute` JSON state to `PRIMARY`, `FALLBACK`, or `UNKNOWN`.
- `ModelUsageState.route` carries the parsed route alongside quota and update time.

- [ ] **Step 1: Implement route parsing and repository propagation.** Use `chatRoute.state`; never infer the route from a successful HTTP response. Keep unknown/error state separate from primary.
- [ ] **Step 2: Render a compact status row in `TokenUsageCard`.** Keep `更新于 {time}` on the left and a small dot plus `主路由`/`备用路由` on the right; primary uses a green color and fallback uses a yellow/amber color.
- [ ] **Step 3: Change the shared `handoffLocalUsage` translations.** Use the exact requested Simplified Chinese string and equivalent localized wording for the other supported locales.
- [ ] **Step 4: Run route, repository, formatter, and i18n tests.** Confirm existing quota error handling remains unchanged.

### Task 4: Implement foreground handoff auto-sync

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffSyncCoordinator.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffSyncCoordinatorTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepositoryTest.kt`

**Interfaces:**
- `HandoffSyncCoordinator.syncIfReady(token: String?)` is a quiet, mutex-protected best-effort operation.
- `ChatRepository.syncHandoff(token: String)` builds the current native snapshot, sends it in `POST /api/handoff/pull`, and applies the server’s merged top-level `conversations` response.

- [ ] **Step 1: Add a repository test proving a local snapshot is sent to the existing server merge endpoint and the returned conversation is applied locally.** Keep native attachment base64 intact because Room requires it for restored image messages.
- [ ] **Step 2: Add the coordinator with a single-flight mutex and blank-token guard.** Errors are swallowed for background sync; manual Handoff actions remain responsible for visible error reporting.
- [ ] **Step 3: Wire `MainActivity` to `repeatOnLifecycle(RESUMED)`.** After a token exists, wait 8 seconds, sync once, then sync every 60 seconds; each foreground re-entry performs an immediate sync. The loop ends when the activity leaves RESUMED.
- [ ] **Step 4: Protect manual and automatic repository handoff operations with one repository mutex.** Do not allow an automatic merge to interleave with a user-triggered push/pull.
- [ ] **Step 5: Run handoff/bootstrap/repository tests and the full Android unit suite.** Check that existing token creation and manual restore behavior still pass.

### Task 5: Move Web navigation and refine Material 3 settings surfaces

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutLinksTest.kt`

**Interfaces:**
- `WEB_VERSION_URL` is the single constant used by the About page external-link action.
- Sidebar no longer renders a Web-version row or accepts an `onOpenWebVersion` callback.

- [ ] **Step 1: Remove the sidebar FunctionBar Web row and its callback.** Keep search, conversation list, settings, and handoff actions unchanged.
- [ ] **Step 2: Add a Web 版 About row.** Use `Intent.ACTION_VIEW` with `https://yunoseek.ownbangdream.asia/`, preserving the existing external-link behavior used for Bilibili.
- [ ] **Step 3: Replace continuous SettingsGroup dividers with independent rounded rows.** Use a `Column` with 4dp item spacing, 20–24dp row corner radius, transparent `ListItem` container, and group spacing from the reference image; keep section headers and touch/ripple semantics.
- [ ] **Step 4: Apply the same independent-row treatment to About page info/link rows.** Remove long internal `HorizontalDivider` lines; preserve version, build time, licenses, Bilibili, and Web actions.
- [ ] **Step 5: Run the About URL test and compile the affected Compose sources.** Check light/dark colors use Material 3 surface containers rather than hard-coded light colors.

### Task 6: Regenerate the application icon

**Files:**
- Create/replace: `app/src/main/res/drawable/ic_launcher_foreground.png`
- Modify: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Modify: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Modify: `app/src/main/res/values/colors.xml`
- Use as source: `C:/Users/TOYAMA~1/AppData/Local/Temp/codex-clipboard-b2de8880-5f31-4e60-9b41-295756b7dfc3.png`
- Reference: `scripts/gen-icons.py` from `main`

- [ ] **Step 1: Add an image-processing test/check that the source is square, the generated foreground has transparent outer pixels, and the content fits the 66% safe area.**
- [ ] **Step 2: Process the provided icon with the main-branch crop/scale rules.** Preserve the supplied white visual background for the adaptive launcher appearance and generate a monochrome-compatible foreground for Android 13+.
- [ ] **Step 3: Point adaptive and round icons at the generated foreground and a neutral white launcher background.** Keep manifest resource names unchanged.
- [ ] **Step 4: Inspect the generated icon at native launcher size and ensure About page logo still renders correctly.**

### Task 7: Full verification and completion audit

**Files:**
- Modify only if verification reveals a defect in the files above.
- Update: `docs/superpowers/plans/2026-08-02-announcement-handoff-settings-optimization.md` checkboxes as tasks complete.

- [ ] **Step 1: Run the full Android unit suite:** `./gradlew.bat :app:testDebugUnitTest`.
- [ ] **Step 2: Run the server suite:** `npm test` in `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local`.
- [ ] **Step 3: Build both APK variants:** `./gradlew.bat :app:assembleDebug :app:assembleRelease`.
- [ ] **Step 4: Verify APK metadata, sizes, SHA-256, and release install on the available emulator/device.**
- [ ] **Step 5: Inspect the final diff and audit every requirement: announcement visibility, image rendering, route label/colors, icon source/processing, handoff cadence/merge, copy, Web URL location, and settings separators.**
- [ ] **Step 6: Request a focused code review before any completion claim.**
