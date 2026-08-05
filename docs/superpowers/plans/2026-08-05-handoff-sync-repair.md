# Handoff Sync Repair Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Keep completed answers and messages from either client when Web, Android, guest handoff, and authenticated account snapshots synchronize concurrently.

**Architecture:** The server remains the merge authority, but merges conversations by ID and messages by message ID instead of choosing one entire conversation by timestamp. Web suppresses remote writes while an answer is streaming and immediately synchronizes the completed snapshot. Android consumes the server's pull/push envelope and performs a best-effort sync after a successful answer.

**Tech Stack:** Node.js ESM server/tests, browser JavaScript, Kotlin/Compose Android app, Retrofit, kotlinx.serialization, Room.

## Global Constraints

- Preserve existing unrelated uncommitted Android changes.
- Back up every existing Web file before editing it under `deepseek-chat-local/.backups/`.
- Do not overwrite a non-streaming, non-empty assistant answer with an empty or streaming assistant message.
- Keep existing handoff deletion tombstone behavior.
- Verify Web and Android with targeted tests before claiming completion.

### Task 1: Server and account message-level merge

**Files:**
- Modify: `deepseek-chat-local/server.js:1458-1642`
- Modify: `deepseek-chat-local/auth/auth-service.js:173-190`
- Test: `deepseek-chat-local/test/handoff-interop.test.mjs`
- Test: `deepseek-chat-local/test/auth-service.test.mjs`

- [ ] Add failing tests for equal/newer partial snapshots, completed-answer protection, and union of distinct message IDs.
- [ ] Implement a deterministic message merge that prefers a completed non-empty answer over streaming/empty data, then merge conversation metadata and messages.
- [ ] Reuse the corrected server helper for authenticated account snapshots and run the focused Node tests.

### Task 2: Web streaming synchronization boundary

**Files:**
- Modify: `deepseek-chat-local/public/app.js:2560-3050,9477-9741`
- Test: `deepseek-chat-local/test/handoff-interop.test.mjs` or a focused browser-state test if the existing harness exposes the functions.

- [ ] Add a regression test or executable source-level assertion for the streaming suppression/completion path.
- [ ] Mark the Web assistant as streaming while generating, suppress periodic handoff/account writes during that period, refresh `updatedAt` and clear streaming state on completion/error, then sync immediately.
- [ ] Keep existing merged response application and retry behavior intact.

### Task 3: Android handoff response and completion sync

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/HandoffPayloadDto.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/api/YunoSeekApi.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModel.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/YunoSeekApiTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepositoryTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/DtoSerializationTest.kt`

- [ ] Add failing tests for nested pull envelopes, push response application, and post-answer synchronization.
- [ ] Add a DTO for `{snapshot, conversations, deletedConversations, savedAt}` and use it for pull/push while retaining legacy root-array fallback.
- [ ] Apply the server's merged response after push and trigger a best-effort handoff sync after successful Android answer completion.

### Task 4: Full verification and handoff

- [ ] Run Web focused tests and the full Web test suite.
- [ ] Run Android Handoff/repository/API unit tests and a debug build.
- [ ] Inspect `git diff` and `git status`; confirm Web backups exist and no unrelated Android files were reset.

