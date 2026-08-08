# Image Vision Routing Design

## Goal

Make Android image messages use the same server-side vision path as the working web client. Image-only messages and text-plus-image messages must reach the vision model before the main chat model, while text-only messages keep the existing request behavior.

## Root Cause

The Android client already serializes image attachments as OpenAI-compatible `image_url` content parts, but `ChatRequestDto` does not send the web client's `vision` flag. The server only calls `prepareMessagesForChat` when `vision` is true. Without that flag, the image parts are passed directly to the primary provider, which can answer as if the image were absent.

## Design

Add a serialized `vision` Boolean to `ChatRequestDto`, defaulting to `false` for compatibility. Build the flag from the request history in `ChatViewModel`: set it to true when any message contains an image attachment and false otherwise. Apply the same rule to both the initial send path and the retry path through the shared request builder.

The existing attachment persistence, data-URI construction, `/api/chat` endpoint, and SSE parser remain unchanged. The server will perform image recognition before opening the main provider stream, so the Android streaming state stays active during recognition and will not show a premature text answer.

## Error Handling

Vision configuration or upstream errors continue through the existing chat error path. The assistant message streaming flag is cleared by the existing `finally` blocks. No retry or handoff behavior is changed.

## Testing

- Serialize a text-only request and verify `vision` is false.
- Send an image message through `ChatViewModel` and verify the captured request serializes `vision` as true.
- Keep the existing content-part assertions so the image data URI remains present.
- Run the focused Android unit tests and the complete `testDebugUnitTest` task.

## Scope

This change is limited to the Android request DTO, chat request construction, and regression tests. It does not modify the web client, server configuration, attachment database schema, or UI.
