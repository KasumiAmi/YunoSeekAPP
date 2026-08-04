# 顶栏遮罩与放送通知 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将非对话页面统一为可滚动到顶栏下方的半透明遮罩顶栏，并让放送日程在 Android 前后台均通过系统通知提醒。

**Architecture:** 用 `OverlayScaffold` 承载 edge-to-edge 页面内容和 Snackbar，用纯 overlay 版 `TopBarWithBack` 绘制状态栏渐变、悬浮返回按钮和居中标题。用纯 Kotlin 的 `ScheduleNotificationPlan` 计算目标时间和文案，用 `AlarmManager`/`BroadcastReceiver` 负责跨进程调度，MainActivity 负责启动时权限说明、日程同步和通知点击导航。

**Tech Stack:** Kotlin 2.x、Jetpack Compose Material3、Android AlarmManager、BroadcastReceiver、DataStore、Hilt、JUnit 5、Robolectric、ADB。

## Global Constraints

- 必须先阅读 `https://docs.expo.dev/versions/v57.0.0/`；本仓库是原生 Compose Android 项目，不引入 Expo 代码。
- Android `targetSdk = 37`，Android 13+ 使用 `POST_NOTIFICATIONS` 运行时权限。
- 放送时间固定为 `Asia/Shanghai` 每周四 22:00，直播窗口沿用现有 24 分钟规则。
- 不能覆盖、重置或提交其他 agent 的未提交修改；修改前备份本计划涉及的已有文件。
- Web 项目仅作为规则和文案参考，本次不修改 `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`。
- 每个新行为先写失败测试并运行确认失败，再写最小生产代码；最终运行全量 `:app:testDebugUnitTest`、编译、Debug APK 构建和 ADB 验证。

---

### Task 0: 备份本次会修改的已有文件

**Files:**
- Create: `.backups/2026-08-03-topbar-overlay-schedule-notification/`
- Backup: `app/src/main/AndroidManifest.xml`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/datastore/SettingsRepository.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/TopBarWithBack.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/archive/ArchiveScreen.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffScreen.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/licenses/LicensesScreen.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt`
- Backup: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`

- [ ] **Step 1: Verify all 11 source targets exist and copy them without changing the worktree**

Run a PowerShell copy for the exact files above into the dated backup directory. Do not use `git checkout`, `git reset`, or recursive cleanup. Verify the backup file count is 11 before proceeding.

---

### Task 1: 建立可复用的 overlay 顶栏布局

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffold.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/TopBarWithBack.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/archive/ArchiveScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/licenses/LicensesScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/OverlayScaffoldTest.kt`

**Interfaces:**
- Produce `data class OverlayContentInsets(val top: Dp, val bottom: Dp)` and `fun overlayContentInsets(statusBar: Dp, navigationBar: Dp, toolbar: Dp = 58.dp): OverlayContentInsets`.
- Produce `@Composable fun OverlayScaffold(title: String, onBack: () -> Unit, containerColor: Color, snackbarHostState: SnackbarHostState? = null, content: @Composable (PaddingValues) -> Unit)`.
- Keep `TopBarWithBack(title, onBack, modifier = Modifier)` as the shared public API, but render it as an overlay instead of `TopAppBar`.

- [ ] **Step 1: Write the failing layout test**

```kotlin
@Test
fun `overlay content reserves status and navigation insets but not a divider`() {
    val result = overlayContentInsets(statusBar = 24.dp, navigationBar = 24.dp)

    assertThat(result.top).isEqualTo(82.dp)
    assertThat(result.bottom).isEqualTo(24.dp)
}
```

- [ ] **Step 2: Run the test and confirm it fails**

Run:

```powershell
$env:GRADLE_OPTS='-Djava.io.tmpdir=C:\Users\TOYAMA~1\AppData\Local\Temp\yunoseek-gradle-temp-20260803'
.\gradlew.bat --no-daemon --console=plain :app:testDebugUnitTest --tests '*OverlayScaffoldTest'
```

Expected: compilation failure because `overlayContentInsets` does not exist.

- [ ] **Step 3: Implement the shared scaffold**

Implement `OverlayScaffold` as a full-screen `Box` containing a transparent `Scaffold`/content layer and an overlaid `TopBarWithBack`. The content padding must be `PaddingValues(top = statusBar + 58.dp, bottom = navigationBar)`. `TopBarWithBack` must use a vertical gradient with colors `surface.copy(alpha = 0.9f)`, `surface.copy(alpha = 0.5f)`, and `Color.Transparent`, plus a status-bar-aware 58.dp toolbar row. Center the title between equal left/right slots and keep the back icon content description from `t("back")` at call sites.

- [ ] **Step 4: Migrate all non-chat pages**

Replace each `Scaffold(topBar = ...)` call with `OverlayScaffold(...)`. Keep Settings' existing Snackbar host, remove Schedule's foreground broadcast Snackbar, and pass the returned `PaddingValues` to the existing scroll containers. Do not alter ChatScreen's four-capsule topbar.

- [ ] **Step 5: Run the focused test and compile**

Run the focused test again, then:

```powershell
$env:GRADLE_OPTS='-Djava.io.tmpdir=C:\Users\TOYAMA~1\AppData\Local\Temp\yunoseek-gradle-temp-20260803'
.\gradlew.bat --no-daemon --console=plain :app:compileDebugKotlin
```

Expected: focused test passes and Kotlin compilation exits 0.

---

### Task 2: Add pure notification planning and role-aware copy

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationPlan.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationCopy.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationPlanTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationCopyTest.kt`

**Interfaces:**
- `data class ScheduleNotificationPlan(val targetAtMs: Long, val episodeNumber: Int, val episodeTitleZh: String?, val episodeTitleJa: String?, val profileKey: String, val locale: Locale)`.
- `fun nextScheduleNotificationPlan(nowMs: Long, schedule: AnimeScheduleDto, profileKey: String, locale: Locale): ScheduleNotificationPlan?`.
- `fun nextWeeklyPlan(plan: ScheduleNotificationPlan): ScheduleNotificationPlan`.
- `data class NotificationCopy(val title: String, val body: String)` and `fun scheduleNotificationCopy(plan: ScheduleNotificationPlan): NotificationCopy`.
- `data class PermissionPromptCopy(val title: String, val message: String, val confirm: String, val dismiss: String)` and `fun notificationPermissionPrompt(profileKey: String, locale: Locale): PermissionPromptCopy`.

- [ ] **Step 1: Write failing tests for plan and copy**

Cover these exact cases:

```kotlin
val schedule = AnimeScheduleDto(
    premiereDate = "2026-07-02",
    premiereEpisodeCount = 3,
    episodes = listOf(
        Episode(number = 8, titleZh = "满分表现"),
        Episode(number = 9, titleZh = "标题待公布")
    )
)

val plan = nextScheduleNotificationPlan(
    nowMs = Instant.parse("2026-08-06T13:30:00Z").toEpochMilli(),
    schedule = schedule,
    profileKey = "yuno",
    locale = Locale.ZH_CN
)

assertThat(plan?.targetAtMs).isEqualTo(Instant.parse("2026-08-06T14:00:00Z").toEpochMilli())
assertThat(plan?.episodeNumber).isEqualTo(8)
assertThat(scheduleNotificationCopy(plan!!).body).contains("第 8 话", "开播")
assertThat(notificationPermissionPrompt("yuno", Locale.ZH_CN).message).contains("别错过")
```

Also assert `nextWeeklyPlan(plan).episodeNumber == 9`, target is seven days later, Japanese uses `titleJa`, and all six profiles return non-empty localized permission copy.

- [ ] **Step 2: Run the tests to confirm the expected missing-symbol failures**

Run:

```powershell
$env:GRADLE_OPTS='-Djava.io.tmpdir=C:\Users\TOYAMA~1\AppData\Local\Temp\yunoseek-gradle-temp-20260803'
.\gradlew.bat --no-daemon --console=plain :app:testDebugUnitTest --tests '*ScheduleNotification*Test'
```

Expected: compilation failure because the planning and copy functions do not exist.

- [ ] **Step 3: Implement the minimal pure functions**

Reuse `scheduleCountdownStateAt`/`broadcastStateAt` for target and episode calculation. Select title by locale, fall back to the other title, and use the Web semantics “新一话开播啦”/“新しい話が放送開始”. Provide role-specific Chinese, Traditional Chinese, and Japanese permission copy for `miyako`, `yuno`, `ritsu`, `arale`, `nonoka`, and `viola`, with a generic fallback for unknown keys.

- [ ] **Step 4: Run the focused tests**

Run the same `--tests '*ScheduleNotification*Test'` command and verify all focused tests pass.

---

### Task 3: Implement persistent AlarmManager scheduling

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationScheduler.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationReceiver.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationStore.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/di/NetworkModule.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/notification/ScheduleNotificationStoreTest.kt`

**Interfaces:**
- `@Singleton class ScheduleNotificationScheduler @Inject constructor(@ApplicationContext context: Context)` with `fun schedule(plan: ScheduleNotificationPlan)`, `fun cancel()`, and `fun rescheduleStored()`. It owns the notification channel and the `PendingIntent` identity.
- `class ScheduleNotificationStore(context: Context)` with `fun save(plan)`, `fun load(): ScheduleNotificationPlan?`, `fun clear()`, and `fun markNotified(targetAtMs)`.
- `class ScheduleNotificationReceiver : BroadcastReceiver` handles the alarm action plus boot/time/package replacement actions.

- [ ] **Step 1: Write failing store tests**

Use a Robolectric context and assert a saved plan round-trips all fields, invalid/missing target records return null, and `markNotified` prevents the same target from being posted twice.

- [ ] **Step 2: Run the store tests and confirm failure**

Run:

```powershell
$env:GRADLE_OPTS='-Djava.io.tmpdir=C:\Users\TOYAMA~1\AppData\Local\Temp\yunoseek-gradle-temp-20260803'
.\gradlew.bat --no-daemon --console=plain :app:testDebugUnitTest --tests '*ScheduleNotificationStoreTest'
```

Expected: compilation failure because the store does not exist.

- [ ] **Step 3: Implement store, channel, scheduler and receiver**

Persist the target/episode/title/profile/locale in app-private SharedPreferences. Create channel `anime_schedule` with `IMPORTANCE_HIGH`, default sound, and vibration. Schedule with `setExactAndAllowWhileIdle` when exact alarms are allowed, otherwise `setAndAllowWhileIdle`. On alarm, post through `NotificationManager`, mark the target notified, and save/schedule `nextWeeklyPlan(plan)`. On boot/time/timezone/package replacement, load the record and schedule the future target; if it is stale, advance by whole weeks before scheduling.

- [ ] **Step 4: Add manifest receivers and permissions**

Add:

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
```

Register the receiver with the schedule action, `android.intent.action.BOOT_COMPLETED`, `android.intent.action.TIME_SET`, `android.intent.action.TIMEZONE_CHANGED`, and `android.intent.action.MY_PACKAGE_REPLACED`.

- [ ] **Step 5: Run store tests and compile**

Verify focused tests pass, then run `:app:compileDebugKotlin`.

---

### Task 4: Add startup permission rationale and settings recovery entry

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/NotificationPermissionDialog.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/datastore/SettingsRepository.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/datastore/NotificationPromptSettingsTest.kt`

**Interfaces:**
- Add `notificationPermissionPromptShown: Boolean` to `Settings` and `setNotificationPermissionPromptShown(Boolean)` to `SettingsRepository`.
- `NotificationPermissionDialog(profile: Profile, copy: PermissionPromptCopy, onConfirm: () -> Unit, onDismiss: () -> Unit)`.

- [ ] **Step 1: Write failing persistence tests**

Assert the new setting defaults to false and persists true through `SettingsRepository`.

- [ ] **Step 2: Run the test and verify it fails**

Run `:app:testDebugUnitTest --tests '*NotificationPromptSettingsTest'`; expected failure is the missing setting/property.

- [ ] **Step 3: Implement persistence and dialog**

Add a DataStore boolean key. Build a themed Compose dialog using the active profile accent/avatar and `notificationPermissionPrompt(profile.key, settings.locale)`. Keep the dialog dismissible only through the explicit “暂时不用” action or system result.

- [ ] **Step 4: Wire MainActivity permission request and scheduler sync**

Use `rememberLauncherForActivityResult(RequestPermission())` for `Manifest.permission.POST_NOTIFICATIONS`. After Splash finishes, if API >= 33, permission is missing, and `notificationPermissionPromptShown` is false, show the rationale. On confirm, persist the flag and launch the system request. Whenever the permission is granted and settings/profile/locale are available, fetch `ScheduleRepository.getAnimeSchedule()` and call `scheduler.schedule(nextScheduleNotificationPlan(...))`. When `notificationPermissionPromptShown` is already true, do not show the rationale again; the settings recovery row remains available.

- [ ] **Step 5: Add the Settings recovery row**

Add a “放送提醒” row showing “已开启”/“未开启”. Launch `Settings.ACTION_APP_NOTIFICATION_SETTINGS` with `Settings.EXTRA_APP_PACKAGE` for the current application. Do not change existing settings persistence or theme behavior.

- [ ] **Step 6: Run focused tests and compile**

Run the new persistence test and `:app:compileDebugKotlin`.

---

### Task 5: Wire notification click navigation and remove duplicate foreground reminder

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/navigation/AppNavHost.kt` only if a route intent bridge is required
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/notification/NotificationIntentTest.kt`

- [ ] **Step 1: Write a failing intent test**

Assert a notification `PendingIntent` contains `Routes.SCHEDULE` and that MainActivity consumes the schedule extra without replaying it on recreation.

- [ ] **Step 2: Run the intent test and confirm failure**

Run `:app:testDebugUnitTest --tests '*NotificationIntentTest'`; expected failure is the missing schedule intent contract.

- [ ] **Step 3: Implement deep-link consumption and remove Snackbar transition code**

Make notification clicks set a one-shot schedule route, navigate after `NavHostController` exists, and clear the extra. Remove `SnackbarHostState`, `previousPhase`, and the `LaunchedEffect` that displayed `scheduleEpisodeStarted`; keep the countdown card and one-second refresh.

- [ ] **Step 4: Run focused test and compile**

Verify the intent test and `:app:compileDebugKotlin` pass.

---

### Task 6: Full verification and emulator validation

**Files:**
- Output: `app/build/outputs/apk/debug/app-debug.apk`
- Output: `docs/yunoseek-overlay-topbar.png`, `docs/yunoseek-notification-permission.png`, `docs/yunoseek-schedule-notification.xml`

- [ ] **Step 1: Run the full JVM suite**

```powershell
$env:GRADLE_OPTS='-Djava.io.tmpdir=C:\Users\TOYAMA~1\AppData\Local\Temp\yunoseek-gradle-temp-20260803'
.\gradlew.bat --no-daemon --console=plain :app:testDebugUnitTest
```

Expected: zero failures, errors, and skipped tests.

- [ ] **Step 2: Build the Debug APK**

```powershell
$env:GRADLE_OPTS='-Djava.io.tmpdir=C:\Users\TOYAMA~1\AppData\Local\Temp\yunoseek-gradle-temp-20260803'
.\gradlew.bat --no-daemon --console=plain :app:assembleDebug
```

- [ ] **Step 3: Install and verify the visual overlay**

Install with `adb -s emulator-5554 install -r -d app\build\outputs\apk\debug\app-debug.apk`, launch the app, open Settings/About/Schedule, scroll each page, capture screenshots, and confirm the content visibly passes behind the translucent gradient with no horizontal divider.

- [ ] **Step 4: Verify the startup permission flow**

Clear the app's notification permission and prompt preference, force-stop/relaunch, capture the role-specific rationale, tap “开启提醒”, grant Android notification permission, and confirm the Settings row reports “已开启”.

- [ ] **Step 5: Verify foreground and background notifications**

Set the emulator clock to shortly before a Thursday 22:00 Beijing target, launch once to schedule, force-stop the app, move the clock past the target, and inspect `adb shell dumpsys notification --noredact` for the schedule notification. Repeat with the app foregrounded and click the notification to confirm the schedule route. Restore the host clock and remove root access if used.

- [ ] **Step 6: Final diff/whitespace check**

Run `git diff --check` only on this plan's modified files, review `git status --short`, and report that no commit or merge was performed.
