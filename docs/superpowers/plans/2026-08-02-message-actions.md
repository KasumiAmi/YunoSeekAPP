# 消息操作与回答版本 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task with verification checkpoints.

**Goal:** 在 Compose 聊天主页补齐复制、编辑、重试和回答版本切换，并让版本数据在 Room、应用重启和交接码同步中保持一致。

**Architecture:** 使用 `message_versions` 独立 Room 表保存非当前回答快照，`messages` 保存当前快照、当前版本索引和版本总数。`ChatRepository` 用数据库 transaction 实现创建版本、切换版本和编辑截断；`ChatViewModel` 负责把 UI 操作接入现有流式请求；`ConversationList` 只负责展示操作按钮和发出语义化回调。

**Tech Stack:** Kotlin 2.x、Jetpack Compose Material 3、Room、Hilt、Kotlin Serialization、Coroutines、JUnit 5/AssertJ/Mockito、Gradle Android plugin。

## Global Constraints

- 保留工作区现有未提交改动，不执行清理、reset 或覆盖无关截图。
- 不修改 `main` 分支和 Web/RN 实现。
- 保持现有 `MessageWithAttachments` 查询、图片附件、SSE、搜索来源和液态玻璃行为。
- 流式消息期间不显示消息操作；重试必须复用原用户消息和原助手消息。
- 版本切换不修改消息的 `createdAt`，避免时间线排序变化。
- 生产代码必须先有一个能正确失败的测试；每个红灯都要记录失败原因后再实现。
- 按项目 `AGENTS.md` 先核对 Expo SDK 57 版本文档；本分支实现主体为 Kotlin/Compose，不新增 Expo 代码。

---

### Task 1: 固化版本数据模型与 Room 迁移

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/entity/MessageVersionEntity.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/entity/MessageEntity.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/YunoSeekDatabase.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/dao/MessageDao.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/local/MessageVersionDaoTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/local/YunoSeekDatabaseMigrationTest.kt`

**Interfaces:**
- `MessageEntity.currentVersion: Int = 0` and `MessageEntity.versionCount: Int = 1`。
- `MessageVersionEntity(messageId, versionIndex, content, reasoning, searchResults)`。
- DAO exposes `getVersion(messageId, versionIndex)`, `upsertVersion(entity)`, `observeVersions(messageId)`, and `deleteVersions(messageId)`。
- Database exports `MIGRATION_1_2` and uses version 2 while retaining destructive fallback for unknown older versions。

- [ ] **Step 1: Write failing tests for version rows and migration defaults**

  Assert that a version row can be inserted and read by `(messageId, versionIndex)`, duplicate indexes are rejected by the unique index, and a v1 database opened through `MIGRATION_1_2` gives existing messages `current_version = 0` and `version_count = 1`.

- [ ] **Step 2: Run the focused tests and verify the expected RED failure**

  Run:

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.local.MessageVersionDaoTest" --tests "asia.ownbangdream.yunoseek.data.local.YunoSeekDatabaseMigrationTest" --console=plain
  ```

  Expected failure: the entity, DAO methods, database version and migration are not present yet.

- [ ] **Step 3: Add the minimal entity, DAO methods, schema version and migration**

  Create the foreign-keyed `message_versions` table with a unique `(message_id, version_index)` index. Add the two non-null message columns with defaults and register `Migration(1, 2)` in `Room.databaseBuilder`.

- [ ] **Step 4: Run the focused tests and verify GREEN**

  Re-run the command from Step 2. Require zero failures and zero errors before moving on.

- [ ] **Step 5: Commit only the task files**

  ```powershell
  git add app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local app/src/test/kotlin/asia/ownbangdream/yunoseek/data/local
  git commit -m "feat(chat): add persistent message versions"
  ```

### Task 2: Add transactional Repository operations

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/dao/MessageDao.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/dao/AttachmentDao.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepositoryMessageActionsTest.kt`

**Interfaces:**
- `suspend fun startNewMessageVersion(messageId: String): Int` saves the current snapshot, increments the version count, clears current response fields and marks the message streaming.
- `suspend fun switchMessageVersion(messageId: String, targetIndex: Int): Boolean` atomically saves the current snapshot and loads the target snapshot; returns false for an invalid target.
- `suspend fun deleteFromMessage(conversationId: String, messageId: String)` deletes the selected message and every later message, with Room foreign-key cascade removing attachments and versions.
- `suspend fun getMessagesForRetry(conversationId: String, assistantMessageId: String): List<MessageWithAttachments>` returns the request history without the assistant response being regenerated.

- [ ] **Step 1: Write failing repository tests**

  Cover first retry creating version 0 and active version 1, a second retry appending another version, switching to an older version while preserving the current snapshot, rejecting an out-of-range target without mutation, deleting a user message and all later rows including attachments/versions, and excluding the regenerated assistant from retry history.

- [ ] **Step 2: Run the focused repository tests and verify RED**

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.repository.ChatRepositoryMessageActionsTest" --console=plain
  ```

  Expected failure: the new Repository methods and transactional DAO behavior do not exist.

- [ ] **Step 3: Implement transaction helpers**

  Use `database.withTransaction { ... }`. Save snapshots with the current `MessageEntity.currentVersion`, update only response fields and version metadata, use clamped index validation, and delete message IDs in chronological order. Do not mutate `createdAt`.

- [ ] **Step 4: Run focused tests and verify GREEN**

  Re-run the command from Step 2; inspect the assertions for data state, not only Mockito interactions.

- [ ] **Step 5: Run existing Room and Repository regressions**

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.local.*" --tests "asia.ownbangdream.yunoseek.data.repository.*" --console=plain
  ```

### Task 3: Extend handoff conversion without breaking old payloads

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffPayload.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffConverter.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/HandoffPayloadDto.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffVersionConverterTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepositoryTest.kt`

**Interfaces:**
- Add serializable `HandoffMessageVersion`/`HandoffMessageVersionDto` with `versionIndex`, `content`, `reasoning`, `searchResults`.
- `HandoffMessage` and `HandoffMessageDto` gain `currentVersion`, `versionCount`, and default-empty `versions`.
- `HandoffConverter.toPayload(..., versions = emptyMap())` includes version rows.
- `HandoffConverter.toEntities` returns an entity snapshot carrying conversations, messages, attachments and versions; existing callers can still destructure the first three components.

- [ ] **Step 1: Write failing round-trip and legacy payload tests**

  Assert that a message with three versions round-trips all fields and that a payload without version fields deserializes to version 0/count 1 with an empty version list.

- [ ] **Step 2: Run the focused handoff tests and verify RED**

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.handoff.HandoffVersionConverterTest" --tests "asia.ownbangdream.yunoseek.data.remote.dto.DtoSerializationTest" --console=plain
  ```

- [ ] **Step 3: Implement DTO, payload and converter support**

  Preserve existing field names and defaults. Normalize invalid negative/current indexes to zero and ensure `versionCount` is at least the number of supplied versions plus one.

- [ ] **Step 4: Update Repository push/pull and run focused tests**

  Push collects version rows for each message; pull inserts them after messages. Re-run the tests from Step 2 and the existing `ChatRepositoryTest`.

### Task 4: Refactor ChatViewModel streaming for retry and edit

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModel.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModelMessageActionsTest.kt`

**Interfaces:**
- `fun retryMessage(messageId: String)` finds the preceding user message, calls `startNewMessageVersion`, and streams into the existing assistant row.
- `fun editMessage(messageId: String)` deletes from the selected user message and leaves the Composer callback responsible for displaying the draft.
- The private streaming helper accepts existing user/assistant IDs and builds history through `getMessagesForRetry` when retrying.

- [ ] **Step 1: Write failing ViewModel tests**

  Assert that retry reuses the same message IDs, excludes the target assistant from the request history, writes SSE deltas into the existing assistant row, edit delegates to `deleteFromMessage`, and both operations are ignored while streaming or for an invalid role.

- [ ] **Step 2: Run the focused tests and verify RED**

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.chat.ChatViewModelMessageActionsTest" --console=plain
  ```

- [ ] **Step 3: Refactor existing send flow minimally**

  Keep ordinary send behavior unchanged. Extract request construction and SSE collection so ordinary sends create rows while retries reuse rows. In `finally`, always clear streaming state on cancellation and failure.

- [ ] **Step 4: Run focused tests and existing ChatViewModel tests**

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.chat.*" --console=plain
  ```

### Task 5: Add Compose message action controls and edit draft plumbing

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationList.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/MessageActionSemanticsTest.kt`

**Interfaces:**
- `ConversationList` receives `onCopy`, `onEdit`, `onRetry`, and `onSwitchVersion` callbacks.
- `MessageBubble` renders user actions below the user bubble and assistant actions beside the timestamp only when `!isStreaming` and assistant content is nonblank.
- `ChatScreen` owns clipboard access, Toast feedback, Composer draft text and restored attachment drafts; it calls `viewModel.editMessage` after updating local draft state.

- [ ] **Step 1: Write failing UI/semantic tests**

  Assert the action callbacks are represented by stable content descriptions, version text is `1/3`, the first/last arrows are disabled, and streaming messages do not expose action semantics.

- [ ] **Step 2: Run focused UI tests and verify RED**

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.chat.MessageActionSemanticsTest" --console=plain
  ```

- [ ] **Step 3: Implement the minimal Compose controls**

  Use Material 3 `IconButton` with `contentDescription`, `Icons.AutoMirrored.Filled.KeyboardArrowLeft/Right`, `ContentCopy`, `Edit`, and `Refresh`. Keep the existing Markdown, reasoning, search-result and attachment layout unchanged.

- [ ] **Step 4: Add four-language strings and run focused tests**

  Add previous/next answer and edit-draft labels in the existing translation map, then re-run the command from Step 2 and the existing i18n tests.

### Task 6: Full regression, build and x86_64 emulator verification

**Files:**
- Create: `docs/yunoseek-message-actions.png`
- Create: `docs/yunoseek-message-actions.xml`
- Modify: `memory/2026-08-02.md`

- [ ] **Step 1: Run the complete unit test suite**

  ```powershell
  .\gradlew.bat app:testDebugUnitTest --console=plain
  ```

  Record the exact test count, skipped count and failures.

- [ ] **Step 2: Assemble the debug APK**

  ```powershell
  .\gradlew.bat app:assembleDebug --console=plain
  ```

- [ ] **Step 3: Discover and install the active x86_64 emulator**

  Run `adb devices -l`, select the active emulator rather than assuming the old physical device, then run:

  ```powershell
  adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk
  adb -s <serial> shell am force-stop asia.ownbangdream.yunoseek
  adb -s <serial> shell monkey -p asia.ownbangdream.yunoseek 1
  ```

  If ADB or emulator access is denied, stop this task and report the exact permission error without marking the feature complete.

- [ ] **Step 4: Exercise the UI and collect evidence**

  Use ADB/UI automation to open a conversation, send or load a user/assistant exchange, tap copy/edit/retry, switch between at least two response versions, capture a screenshot, and dump the UI hierarchy. Verify action labels, version count, Composer draft, and no crash.

- [ ] **Step 5: Scan logs and update the memory log**

  ```powershell
  adb -s <serial> logcat -d -t 800 | Select-String -Pattern 'FATAL EXCEPTION|AndroidRuntime|asia.ownbangdream.yunoseek'
  ```

  Update `memory/2026-08-02.md` with actual commands/results, screenshot paths, emulator serial, and any limitations. Do not claim completion unless unit tests, build, install, screenshot/UI dump and log scan all have fresh evidence.

- [ ] **Step 6: Commit only feature files after verification**

  Stage the design/plan, production files, tests, screenshot, UI dump and memory entry explicitly; do not stage pre-existing unrelated modifications or screenshots.

  ```powershell
  git commit -m "feat(chat): add message actions and response versions"
  ```
