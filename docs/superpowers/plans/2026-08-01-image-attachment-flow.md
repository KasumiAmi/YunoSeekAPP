# Image Attachment Flow Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox ( - [ ] ) syntax for tracking.

**Goal:** Add a complete image-only attachment flow to the Compose chat screen without changing the server API endpoints or touching main.

**Architecture:** Normalize gallery/camera images into immutable AttachmentDraft values, encode text-plus-image messages as JsonElement content parts, and persist attachments through a Room `MessageWithAttachments` relation. `MessageEntity` remains a pure Room row; repository relation APIs provide attachment-aware reads. ChatScreen owns Activity Result launchers; Composer owns the sheet and draft thumbnails; ConversationList renders persisted thumbnails.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, Android Activity Result APIs, Room @Relation, Kotlinx Serialization JsonElement, Coil, JUnit 5, AssertJ, Robolectric, Gradle Android unit tests, ADB.

## Global Constraints

- Work only on feature/compose-rewrite; do not switch to or modify main.
- Preserve existing unrelated dirty changes; do not use reset, checkout, or destructive cleanup.
- Support raster images only, at most four pending images per message.
- Normalize images to JPEG, longest edge at most 2048 px, encoded size at most 10 MiB.
- Gallery uses GetContent; camera uses TakePicturePreview and requests CAMERA only when required.
- Text-only ChatMessageDto JSON remains a string; image messages use OpenAI-compatible content parts.
- Do not add endpoints or change the remote API route contract.
- Run TDD: add each regression test before its production implementation and confirm the expected RED result.

---

### Task 1: Image draft model and normalization

**Files:**
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/attachment/AttachmentDraft.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/attachment/ImageAttachmentLoader.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/attachment/AttachmentDraftTest.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/attachment/ImageAttachmentLoaderTest.kt

**Interfaces:**

~~~kotlin
data class AttachmentDraft(
    val id: String,
    val type: AttachmentType,
    val base64String: String,
    val fileName: String?,
    val mimeType: String,
    val sizeBytes: Long
) {
    fun dataUri(): String
    fun toEntity(messageId: String): AttachmentEntity
}

object ImageAttachmentLoader {
    const val MAX_ATTACHMENTS = 4
    const val MAX_IMAGE_DIMENSION = 2048
    const val MAX_ENCODED_BYTES = 10L * 1024L * 1024L

    suspend fun fromUri(context: Context, uri: Uri): AttachmentDraft?
    fun fromBitmap(bitmap: Bitmap, fileName: String = "camera.jpg"): AttachmentDraft?
}
~~~

- [ ] Step 1: Write failing draft and loader tests. Assert that dataUri prefixes the raw payload exactly once, toEntity keeps the message id and metadata, camera bitmap output is JPEG/base64 and decodable, the longest edge is at most 2048, and a compressed result over the byte limit returns null.
- [ ] Step 2: Run the focused tests and verify RED.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.attachment.AttachmentDraftTest" --tests "asia.ownbangdream.yunoseek.data.attachment.ImageAttachmentLoaderTest" --no-daemon
~~~

Expected result: compilation fails because AttachmentDraft and ImageAttachmentLoader do not exist.

- [ ] Step 3: Implement the draft and loader. Decode URI streams on Dispatchers.IO; query OpenableColumns.DISPLAY_NAME when available; scale with Bitmap.createScaledBitmap; compress to JPEG with quality 85 and lower quality in 10-point steps until under 10 MiB; encode with Base64.NO_WRAP; return null for invalid input or a still-over-limit result.
- [ ] Step 4: Run the focused tests and verify GREEN.
- [ ] Step 5: Run git diff --check for the new files and record the result before moving to request encoding.

---

### Task 2: JSON content parts while preserving text requests

**Files:**
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ChatMessageContent.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ChatMessageContentTest.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/DtoSerializationTest.kt only if constructor assertions need the compatibility constructor.

**Interfaces:**

~~~kotlin
@Serializable
data class ChatMessageDto(
    @SerialName("role") val role: String,
    @SerialName("content") val content: JsonElement,
    @SerialName("reasoning_content") val reasoningContent: String? = null,
    @SerialName("profileKey") val profileKey: String? = null,
    @SerialName("profileName") val profileName: String? = null
) {
    constructor(
        role: String,
        content: String,
        reasoningContent: String? = null,
        profileKey: String? = null,
        profileName: String? = null
    )
}

object ChatMessageContent {
    fun from(text: String, imageDataUris: List<String>): JsonElement
}
~~~

- [ ] Step 1: Add failing serialization tests. Assert that ChatMessageContent.from("hello", emptyList()) is a JsonPrimitive and serializes as "hello"; assert that two image URLs produce an array with an optional text part followed by two image_url objects whose nested URLs are exact data URIs.
- [ ] Step 2: Run the focused test and verify RED.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageContentTest" --no-daemon
~~~

Expected result: compilation fails because JsonElement content and ChatMessageContent are not implemented.

- [ ] Step 3: Change ChatMessageDto.content to JsonElement and add the secondary String constructor. Keep all existing text-only call sites source-compatible and keep ChatRequestDto/SummarizeRequestDto serializers unchanged.
- [ ] Step 4: Implement ChatMessageContent.from. Use JsonPrimitive for text-only content; otherwise use buildJsonArray, add a text object only when text is non-blank, and add an image_url object for each URI.
- [ ] Step 5: Run the focused content tests plus existing DTO serialization tests and verify GREEN.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.remote.dto.ChatMessageContentTest" --tests "asia.ownbangdream.yunoseek.data.remote.dto.DtoSerializationTest" --no-daemon
~~~

---

### Task 3: Room relation and repository attachment persistence

**Files:**
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/entity/MessageWithAttachments.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/dao/MessageDao.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepositoryAttachmentTest.kt

**Interfaces:**

~~~kotlin
data class MessageWithAttachments(
    @Embedded val message: MessageEntity,
    @Relation(parentColumn = "id", entityColumn = "message_id")
    val attachments: List<AttachmentEntity>
)

@Transaction
@Query("SELECT * FROM messages WHERE conversation_id = :cid ORDER BY created_at ASC")
fun observeByConversationWithAttachments(cid: String): Flow<List<MessageWithAttachments>>

@Transaction
@Query("SELECT * FROM messages WHERE conversation_id = :cid ORDER BY created_at ASC")
suspend fun getByConversationWithAttachments(cid: String): List<MessageWithAttachments>

suspend fun insertAttachments(messageId: String, drafts: List<AttachmentDraft>)
~~~

- [ ] Step 1: Add failing repository tests. Create a conversation, create a user message, insert one draft, assert the DAO contains it, assert repo.getMessagesWithAttachments() returns the message with one attached entity, and assert repo.observeMessagesWithAttachments() emits the same relation after insertion.
- [ ] Step 2: Run the focused repository test and verify RED.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.repository.ChatRepositoryAttachmentTest" --no-daemon
~~~

Expected result: compilation fails because the relation queries and repository insert helper do not exist.

- [ ] Step 3: Add MessageWithAttachments and transactional DAO queries. Do not change the Room schema version; the relation wrapper is not a table column.
- [ ] Step 4: Add attachment-aware repository reads alongside the existing text-only APIs, and add insertAttachments that converts every draft with the created message id.
- [ ] Step 5: Run the focused repository and existing Room/DAO tests and verify GREEN.

---

### Task 4: ViewModel sends and persists image messages

**Files:**
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModel.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModelConversationTest.kt

**Interface:**

~~~kotlin
fun sendMessage(text: String, attachments: List<AttachmentDraft> = emptyList())
~~~

- [ ] Step 1: Add a failing ViewModel regression test. Use a mocked repository and settings flow; call sendMessage("look", listOf(draft)); verify createMessage(..., USER, "look"), insertAttachments(userMessageId, listOf(draft)), and that the ChatRequestDto passed to chatStream contains an image content array. Also assert blank text with a non-empty attachment list is accepted.
- [ ] Step 2: Run the focused ViewModel test and verify RED.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.chat.ChatViewModelConversationTest" --no-daemon
~~~

Expected result: compilation fails because sendMessage has no attachment parameter and the repository helper is missing.

- [ ] Step 3: Update sendMessage validation and user-message creation. Return only when both text is blank and attachments are empty; create the user message, insert drafts, and build the history request after persistence so the current message carries its attachments.
- [ ] Step 4: Build each history ChatMessageDto with ChatMessageContent.from. Use each relation item's attachments; assistant messages with no attachments remain text primitives.
- [ ] Step 5: Run the focused ViewModel, repository, and SSE tests and verify GREEN.

---

### Task 5: Compose picker, permission handling, and pending thumbnails

**Files:**
- Modify: app/src/main/AndroidManifest.xml
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AttachmentImage.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt

**Interfaces:**

~~~kotlin
// Composer additions, all with defaults where possible for existing previews/tests:
attachments: List<AttachmentDraft> = emptyList()
onRemoveAttachment: (String) -> Unit = {}
onOpenCamera: () -> Unit = {}
onOpenGallery: () -> Unit = {}
~~~

- [ ] Step 1: Add the CAMERA manifest permission and localized image-load failure strings. Keep gallery selection on GetContent, so no broad storage permission is added.
- [ ] Step 2: Add the Compose wiring. In ChatScreen, remember GetContent and TakePicturePreview launchers, request Manifest.permission.CAMERA with RequestPermission, and launch ImageAttachmentLoader in rememberCoroutineScope; append only successful drafts while the count is below MAX_ATTACHMENTS.
- [ ] Step 3: Run compileDebugKotlin and verify the new Activity Result contracts compile.

~~~powershell
.\gradlew.bat :app:compileDebugKotlin --no-daemon
~~~

- [ ] Step 4: Connect Composer callbacks. The send guard becomes composerText.isNotBlank() || pendingAttachments.isNotEmpty(), calls viewModel.sendMessage(composerText.trim(), pendingAttachments), then clears text and drafts.
- [ ] Step 5: Render pending previews and remove buttons. Add a bounded horizontal row above the input field; each thumbnail uses the shared Base64 `AttachmentImage` renderer, has a 48dp remove target, and shows the existing attach content description. Camera/gallery options call the ChatScreen callbacks and close the sheet.
- [ ] Step 6: Run the full unit suite and verify the Compose changes compile with no test regressions.

---

### Task 6: Conversation history image rendering

**Files:**
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationList.kt

- [ ] Step 1: Add an image row to MessageBubble. For user and assistant messages, render attached thumbnails before text; use the shared Base64 `AttachmentImage` renderer, cap the row at four images, use rounded clipping, and derive content descriptions from file names.
- [ ] Step 2: Preserve existing reasoning, markdown, streaming, timestamp, and search-result behavior. Only the attachment row is new.
- [ ] Step 3: Run the full unit suite and verify GREEN; Task 1's AttachmentDraftTest is the authoritative data-URI regression test because this repository has no Compose UI test harness.

---

### Task 7: Full build, device verification, memory, and scoped commit

**Files:**
- Modify: memory/2026-08-01.md
- Generated: docs/yunoseek-attachment-*.png / *.xml

- [ ] Step 1: Run the complete verification command.

~~~powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon
~~~

Record suite count, test count, failures/errors, and APK path from the XML reports and file metadata.

- [ ] Step 2: Install and launch on the connected device.

~~~powershell
adb devices
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
adb shell am force-stop asia.ownbangdream.yunoseek
adb shell monkey -p asia.ownbangdream.yunoseek 1
~~~

- [ ] Step 3: Automate the attachment UI. Open the composer, tap the plus button, tap the gallery option, select an image in the system picker when its UI is exposed, capture the pending thumbnail, tap remove, and capture the empty composer. If picker automation is unavailable, capture the attachment sheet and use loader/Room/content-part tests as the authoritative evidence.
- [ ] Step 4: Verify stability. Dump the UI hierarchy after each state, confirm the app process remains alive, scan recent logcat for FATAL EXCEPTION/AndroidRuntime, and ensure normal text input remains usable.
- [ ] Step 5: Append implementation, test/build/install results, device id, limitations, and screenshot paths to memory/2026-08-01.md.
- [ ] Step 6: Review branch and diff boundary.

~~~powershell
git branch --show-current
git diff --check
git status --short
~~~

Confirm feature/compose-rewrite, no operation against main, and stage only this phase's files plus already-related dirty files that must be committed together because they share the changed source files.

- [ ] Step 7: Commit the scoped phase.

~~~powershell
git add -- app/src/main/AndroidManifest.xml app/src/main/kotlin/asia/ownbangdream/yunoseek/data/attachment app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/entity/MessageWithAttachments.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/local/dao/MessageDao.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepository.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ChatMessageContent.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AttachmentImage.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModel.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationList.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/data/attachment app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ChatMessageContentTest.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ChatRepositoryAttachmentTest.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModelConversationTest.kt memory/2026-08-01.md
git commit -m "feat(chat): complete image attachment flow"
~~~
