# Image Vision Routing Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Route Android messages containing image attachments through the server-side vision pipeline used by the working web client.

**Architecture:** Add a backward-compatible `vision` Boolean to the existing `ChatRequestDto`. `ChatViewModel` derives it from persisted message attachments in one shared request builder, so initial sends and retries use identical routing. The server and SSE transport remain unchanged.

**Tech Stack:** Kotlin, kotlinx.serialization, Jetpack ViewModel, Kotlin coroutines, JUnit 5, AssertJ, Gradle Android unit tests.

## Global Constraints

- Preserve existing image content parts: `type=image_url` with a `data:<mime>;base64,<payload>` URL.
- Send `vision=true` only when the request history contains at least one `AttachmentType.IMAGE` message; send `vision=false` for text-only requests.
- Do not change the server, web client, Room schema, or UI.
- Read the exact Expo SDK 57 versioned documentation before writing code; this repository has no Expo dependency, and the relevant request behavior is native Kotlin.
- Back up relevant source and test files before code edits in `.backups/20260809-010223-image-vision-routing/`.

---

### Task 1: Add failing routing regression tests

**Files:**
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModelStreamingTest.kt`
- Test: existing `sendMessage persists attachments and sends multimodal history` and a text-only request serialization assertion

**Interfaces:**
- Consumes: existing `ChatViewModel.sendMessage`, `ChatRequestDto.serializer()`, and the captured `ChatRequestDto`.
- Produces: failing assertions proving that image requests need `"vision":true` and text-only requests need `"vision":false`.

- [ ] **Step 1: Add serialization assertions to the existing image test.**

Use the test's captured request and the existing `Json { encodeDefaults = true }` configuration to assert the request contains `"vision":true`, while retaining the existing data-URI assertion.

- [ ] **Step 2: Add the matching text-only assertion.**

Capture the request from the existing text-only send test and assert its serialized body contains `"vision":false`.

- [ ] **Step 3: Run the focused test to verify the expected failure.**

Run:

```text
.\gradlew.bat :app:testDebugUnitTest --tests 'asia.ownbangdream.yunoseek.ui.screens.chat.ChatViewModelStreamingTest' --console=plain
```

Expected: the test task fails because the current `ChatRequestDto` serialization has no `vision` field.

### Task 2: Implement the shared vision flag

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt:55-75`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModel.kt:206-228,317-343`

**Interfaces:**
- Consumes: the existing list of `MessageWithAttachments` values and `AttachmentType.IMAGE` filtering.
- Produces: `ChatRequestDto(..., vision = hasImageAttachment)` for both initial sends and retries.

- [ ] **Step 1: Add the serialized DTO field.**

Add `@SerialName("vision") val vision: Boolean = false` to `ChatRequestDto`, preserving the existing constructor defaults and serialized field names.

- [ ] **Step 2: Derive the flag in the ViewModel.**

Set `hasImageAttachment` while mapping the history, and pass it to `ChatRequestDto.vision` in both the initial send construction and `buildChatRequest` used by retries.

- [ ] **Step 3: Run the focused regression tests.**

Run the Task 1 command. Expected: both vision assertions and the existing image content assertions pass.

### Task 3: Verify the complete Android unit-test suite

**Files:**
- Modify: none
- Test: all `app` debug unit tests

**Interfaces:**
- Consumes: the implemented DTO and ViewModel behavior.
- Produces: fresh Gradle evidence for the targeted tests and the complete unit-test suite.

- [ ] **Step 1: Run the complete unit-test task.**

Run:

```text
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

Expected: `BUILD SUCCESSFUL` with zero failing tests.

- [ ] **Step 2: Inspect the final diff and backup.**

Run `git diff --check`, `git diff --stat`, and `git status --short`; confirm only the intended DTO, ViewModel, tests, and design/plan documents changed, while the five-file backup remains intact.
