# Announcement Banner and Stream Bubble Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** 在 native Jetpack Compose 聊天页加入可轮询公告横幅、已读状态、MD3 公告详情对话框和北京时间放送倒计时气泡。

**Architecture:** 使用独立 AnnouncementViewModel 管理公告网络状态与 DataStore 已读身份；使用无副作用的 BroadcastSchedule 纯函数计算每周四 22:00（Asia/Shanghai）开播状态；ChatScreen 只装配两个纯 UI 组件和导航回调。公告失败不影响聊天状态，放送气泡不依赖网络。

**Tech Stack:** Kotlin, Jetpack Compose, Material3, Hilt ViewModel, Kotlin Coroutines/Flow, DataStore, Retrofit, java.time, AssertJ/JUnit。

## Global Constraints

- 只在当前 feature/compose-rewrite 分支工作；绝不切换、修改或合并 main。
- 项目实际目标是 native Android Compose；不要新增 Expo/React Native 依赖或代码。AGENTS.md 要求已阅读 Expo SDK v57 文档，但本功能不使用 Expo API。
- 不修改服务器端，不改变 /api/announcement、/api/anime-schedule 和现有 SSE 协议。
- 公告接口返回单个 AnnouncementDto(id/title/content/date)；不要引入多条公告轮播状态。
- 公告首次立即执行，ChatScreen 可见时后续每 40 秒递归 delay；离开页面自动停止，不得产生重叠请求；失败保留最近一次成功公告。
- 公告身份必须由 id/date/title/content 派生，内容或日期变化必须产生新身份；已读身份持久化到既有 SettingsRepository.announcementSeen。
- 放送时间固定为 Asia/Shanghai 每周四 22:00，直播窗口 24 分钟，开播前 1 小时显示倒计时；倒计时超过一天显示 Xd HH:MM:SS。
- 每个新增纯函数和 ViewModel 行为必须先有失败测试，再写生产代码；必须实际观察 RED 和 GREEN。
- 完成前必须运行全量 :app:testDebugUnitTest、:app:assembleDebug，安装 Debug APK，并用 ADB 截图验证横幅、对话框、气泡和返回行为。

---

### Task 1: 公告身份与放送时间纯函数

Files:
- Create app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementIdentity.kt
- Create app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/BroadcastSchedule.kt
- Test app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementIdentityTest.kt
- Test app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/BroadcastScheduleTest.kt

Interfaces:
- fun announcementIdentity(announcement: AnnouncementDto?): String?
- data class BroadcastState(val live: Boolean, val remainingMs: Long)
- fun broadcastStateAt(epochMs: Long): BroadcastState
- fun formatBroadcastCountdown(milliseconds: Long): String

- [ ] Write identity tests for id/date/title/content identity, changed content creating a different identity, and null returning null.
- [ ] Run .\gradlew.bat :app:testDebugUnitTest --tests '*AnnouncementIdentityTest'; expected RED because the function does not exist.
- [ ] Write broadcast tests using fixed UTC instants for Thursday 21:30 (countdown), Thursday 22:10 (live), Thursday 22:25 (hidden), and Friday 12:00 (hidden). Also assert formatBroadcastCountdown(3_661_000L) == 01:01:01 and formatBroadcastCountdown(90_061_000L) == 1d 01:01:01.
- [ ] Run .\gradlew.bat :app:testDebugUnitTest --tests '*BroadcastScheduleTest'; expected RED because the functions do not exist.
- [ ] Implement the minimal pure functions. Use ZoneId.of("Asia/Shanghai"); live is true only for [target, target + 24 minutes); remainingMs is target - now when not live. The composable applies the one-hour display rule.
- [ ] Run both targeted tests and confirm GREEN.
- [ ] Commit only Task 1 files with message feat(chat): add announcement identity and broadcast timing.

### Task 2: AnnouncementViewModel 与轮询/已读状态

Files:
- Create app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModel.kt
- Test app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModelTest.kt
- Modify app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt only if a public getAnnouncement delegate is missing

Interfaces:
- AnnouncementUiState(announcement, unread, bannerDismissed, detailVisible, loading)
- AnnouncementViewModel.state: StateFlow<AnnouncementUiState>
- AnnouncementViewModel.refresh(), openDetails(), closeDetails(), dismissBanner()

- [ ] Write tests for successful refresh/unread state, failure preserving the previous announcement, openDetails marking the current identity as seen, and dismissBanner hiding without marking read.
- [ ] Run .\gradlew.bat :app:testDebugUnitTest --tests '*AnnouncementViewModelTest'; expected RED because the ViewModel and state do not exist.
- [ ] Implement state with a private announcement flow, dismissed identity flow, and settingsRepository.settingsFlow. Derive unread from announcementIdentity(current) != settings.announcementSeen. refresh catches Throwable, preserves current data, and never mutates ChatViewModel. Trigger one immediate refresh in init; the visible ChatScreen owns the cancellable 40-second loop.
- [ ] Run the targeted ViewModel test and confirm GREEN.
- [ ] Commit only Task 2 files with message feat(announcement): add polling and read state.

### Task 3: Compose UI 与 ChatScreen 装配

Files:
- Create app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt
- Create app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/StreamBubble.kt
- Modify app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
- Modify app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt only if a required localized label is missing
- Test app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBannerTest.kt
- Test app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/StreamBubbleTest.kt

Interfaces:
- @Composable fun AnnouncementBanner(state: AnnouncementUiState, onOpenDetails: () -> Unit, onCloseDetails: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier)
- @Composable fun StreamBubble(nowMs: Long, onClick: () -> Unit, modifier: Modifier = Modifier)

- [ ] Add the smallest Compose/pure-state tests proving an unread announcement exposes its title and a live/near-broadcast state is eligible for display.
- [ ] Run .\gradlew.bat :app:testDebugUnitTest --tests '*AnnouncementBannerTest' --tests '*StreamBubbleTest'; expected RED because the composables/tests do not exist.
- [ ] Implement AnnouncementBanner as an accessible full-width row below the chat top bar with icon, title/content fallback, unread dot, close button, and a scrollable Material3 details dialog. Parse server HTML to readable text with AndroidX HTML parsing; do not introduce a WebView.
- [ ] Implement StreamBubble with broadcastStateAt and formatBroadcastCountdown. Refresh nowMs from ChatScreen every 30 seconds. Render only when live or within one hour; use localized streamBubbleAiring/streamBubbleCountdown; keep at least a 48dp touch target and navigate to Routes.SCHEDULE.
- [ ] Integrate AnnouncementViewModel via hiltViewModel. Place AnnouncementBanner immediately below the existing top bar without changing message list padding. Place StreamBubble near the hamburger action. Preserve existing drawer/Predictive Back behavior.
- [ ] Add a ChatScreen LaunchedEffect loop that calls refresh immediately/on entry and then waits 40_000L while the screen is visible; use the existing refresh Mutex to prevent overlap.
- [ ] Run .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug and confirm BUILD SUCCESSFUL.
- [ ] Commit only Task 3 files with message feat(chat): add announcement banner and stream bubble.

### Task 4: 真机验证与阶段记录

Files:
- Modify memory/2026-08-01.md
- Create docs/yunoseek-announcement-banner.png
- Create docs/yunoseek-announcement-dialog.png
- Create docs/yunoseek-stream-bubble.png when the display window is available
- Create docs/yunoseek-schedule-after-bubble.png when the bubble is available

- [ ] Run .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug; record suite/test counts, failures, and APK path.
- [ ] Install and launch with adb install -r app\build\outputs\apk\debug\app-debug.apk, adb shell am force-stop asia.ownbangdream.yunoseek, and adb shell monkey -p asia.ownbangdream.yunoseek 1.
- [ ] Use adb shell uiautomator dump to locate 公告, click the banner, capture the details dialog, verify its close/cancel control, and dismiss it with the system back gesture. Use adb exec-out screencap -p for each screenshot.
- [ ] For the time-sensitive Stream Bubble, use pure-function tests as authoritative timing evidence and capture it if Beijing time is in the display window; otherwise verify no placeholder bubble and record the limitation.
- [ ] Check adb logcat -d -t 1000 for FATAL EXCEPTION or AndroidRuntime.
- [ ] Append changed files, test/build results, device id, screenshot paths, and any time-window limitation to memory/2026-08-01.md.
- [ ] Run git branch --show-current, git status --short, and git diff --check; expected branch feature/compose-rewrite and no operation against main.
