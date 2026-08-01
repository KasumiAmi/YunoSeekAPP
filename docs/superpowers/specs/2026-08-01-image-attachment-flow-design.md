# Image Attachment Flow Design

## Goal

Complete the image-only attachment flow for the native Compose chat screen: select an image from the gallery or camera, preview and remove it before sending, encode it in the server-compatible chat request, persist it with the user message, and render it again from conversation history.

## Context

- `Composer` already exposes camera and gallery menu entries, but both callbacks currently only close the sheet.
- Room already contains `AttachmentEntity`, `AttachmentDao`, and handoff payload fields for attachments.
- `ChatMessageDto.content` is currently a `String`, while the server expects OpenAI-compatible content parts for image messages.
- `MessageEntity` and `ConversationList` currently expose text messages only.
- The experimental branch is `feature/compose-rewrite`; `main` must not be changed.

## Scope and limits

- Support raster images only. File attachments remain outside this phase.
- Allow at most four pending images per message.
- Normalize selected images to JPEG, scale the longest edge to at most 2048 px, and reject an encoded image larger than 10 MiB.
- Gallery selection uses Android's `GetContent` contract and does not request broad storage permission.
- Camera capture uses `TakePicturePreview`; request `CAMERA` only when the permission is needed.
- Do not add or change a server endpoint. Text-only requests must keep their current JSON shape.
- Keep existing handoff serialization; once attachments are inserted into Room, the existing handoff converter includes them.

## Design

### Attachment draft and image normalization

Add a small data-layer utility with two responsibilities:

1. `AttachmentDraft` is the in-memory pending image. It contains a stable id, `AttachmentType.IMAGE`, raw base64 without a data-URI prefix, file name, MIME type, and encoded byte size. It exposes `dataUri()` and `toEntity(messageId)` helpers.
2. `ImageAttachmentLoader` converts a gallery `Uri` or camera `Bitmap` into a draft on `Dispatchers.IO`. It decodes, scales, JPEG-compresses, base64-encodes, and returns `null` for unreadable or over-limit input.

The loader is independent of Compose. This keeps picker callbacks thin and makes the byte-size, MIME, and data-URI behavior unit-testable.

### Chat request content parts

Change `ChatMessageDto.content` to `JsonElement` and retain a secondary constructor accepting `String`, so existing text-only callers and serialized text requests remain compatible. Add a pure `ChatMessageContent.from(text, imageDataUris)` builder:

- no images: `JsonPrimitive(text)`;
- images: a `JsonArray` containing an optional `{ "type": "text", "text": ... }` part followed by `{ "type": "image_url", "image_url": { "url": "data:image/jpeg;base64,..." } }` parts.

The ViewModel uses this builder only for user history entries. Assistant messages remain text primitives.

### Room history relation

Add `MessageWithAttachments` using Room `@Embedded` and `@Relation`. Extend `MessageDao` with transactional list and snapshot queries. `MessageEntity` receives an `@Ignore` `attachments` property, so current UI and tests keep their message type while repository mapping can attach relation data. `ChatRepository.observeMessages` and `getMessages` map the relation into `MessageEntity.copy(attachments = ...)`; insert helpers write pending drafts after the user message id is created.

### Compose flow

`ChatScreen` owns pending drafts and Activity Result launchers. `Composer` remains responsible for its sheet and thumbnail presentation, receiving callbacks for open-camera, open-gallery, and remove-draft. On selection, `ChatScreen` launches the loader in a coroutine, appends a successful draft up to four items, and shows a localized toast for a failed/oversized image. Sending is allowed when either text or attachments are present; both are cleared after handing them to `ChatViewModel.sendMessage(text, attachments)`.

`ConversationList` renders image thumbnails from the ignored `MessageEntity.attachments` field before the message text. Thumbnails use `data:<mime>;base64,<payload>` and keep a bounded 160dp width. No full-screen image viewer is introduced in this phase.

## Error handling

- A cancelled picker produces no state change.
- A denied camera permission produces the existing localized permission hint and leaves the composer usable.
- Decode failure or the 10 MiB limit produces a localized failure toast and does not add a draft.
- If sending fails, the existing chat error path remains responsible for the error; the local user message and attachments remain available in history.

## Verification

- Unit tests cover image normalization, data-URI construction, text-only/content-part JSON shape, Room relation mapping, and attachment insertion.
- Full `testDebugUnitTest` and `assembleDebug` must pass.
- Install the debug APK on the connected device. Use ADB/UI automation to open the attachment menu, exercise gallery selection, verify the thumbnail and remove action, and confirm the normal chat screen remains stable. If the system picker cannot be deterministically controlled, record the limitation and keep loader/serialization tests authoritative.
- Check recent logcat for `FATAL EXCEPTION` and record screenshots plus device/build evidence in `memory/2026-08-01.md`.
