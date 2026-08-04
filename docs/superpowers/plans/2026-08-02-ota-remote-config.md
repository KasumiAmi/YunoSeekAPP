# YunoSeek Remote Config and Content OTA Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a safe, cached, non-blocking mobile manifest so server-controlled content, maintenance state, and allowlisted feature flags can update without an APK release.

**Architecture:** The Node server serves a public `GET /api/mobile/manifest` from an atomically replaceable JSON file and uses the manifest body hash as its ETag. The Android client loads the last valid snapshot first, refreshes with Retrofit and `If-None-Match`, validates the schema and allowlisted values, then exposes a `StateFlow` to the app without making startup depend on the network.

**Tech Stack:** Kotlin 2.3.21, Jetpack Compose, Retrofit, OkHttp, kotlinx.serialization, DataStore, Hilt, JUnit 5, MockWebServer, Node.js `node:test`.

## Global Constraints

- Keep the existing Kotlin/Compose client; do not add Expo Updates or a JavaScript runtime.
- The public endpoint must never expose API keys, provider secrets, GitHub tokens, local file paths, or user data.
- Unknown JSON fields are ignored; unknown feature flags are ignored.
- Network failure, invalid JSON, invalid values, and HTTP 5xx must fall back to the last valid snapshot or built-in defaults.
- Remote configuration may select only behavior already implemented by the APK; it may not execute code or create routes.
- The first implementation supports the `stable` channel only.
- Existing `/api/config`, `/api/announcement`, `/api/apk/version`, and `/api/apk/download` contracts remain compatible.
- No source code outside the OTA implementation and its tests is changed by this plan.

---

### Task 1: Define and serve the mobile manifest

**Files:**
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\mobile-manifest.js`
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\data\mobile-manifest.json`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\server.js: import block and request router`
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\mobile-manifest.test.js`

**Interfaces:**
- `loadMobileManifest(): { body: string, etag: string, manifest: object }` reads and validates the public JSON.
- `handleMobileManifest(req, res): Promise<void>` serves 200 with JSON and ETag, 304 for a matching `If-None-Match`, and 503 without exposing filesystem details when the source is invalid.
- The route is `GET /api/mobile/manifest`; other methods continue through the existing 405 handling.

- [ ] **Step 1: Write the failing server tests**

Add tests for:

```js
test("mobile manifest returns public JSON with an ETag", async () => {
  // Start the existing test server with a temporary manifest path.
  // Assert 200, application/json, an ETag, schemaVersion, and no apiKey/apiSecret fields.
});

test("mobile manifest returns 304 for a matching ETag", async () => {
  // Fetch once, then repeat with If-None-Match from the first response.
  // Assert 304 and an empty body.
});

test("invalid mobile manifest fails closed without leaking a local path", async () => {
  // Point the loader at malformed JSON and assert a safe 503 JSON error.
});
```

- [ ] **Step 2: Run the focused server tests and verify they fail**

Run from `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`:

```powershell
node --test test/mobile-manifest.test.js
```

Expected: FAIL because the route and loader do not exist.

- [ ] **Step 3: Add the public manifest schema and loader**

Use a JSON file with these required fields:

```json
{
  "schemaVersion": 1,
  "manifestVersion": 1,
  "generatedAt": "2026-08-02T00:00:00Z",
  "channel": "stable",
  "minSupportedVersionCode": 7,
  "maintenance": { "enabled": false, "blocking": false, "title": "", "message": "" },
  "content": { "contentVersion": 1, "assetVersion": "" },
  "featureFlags": { "enableRemoteContent": true },
  "apk": { "versionCode": 7, "versionName": "2.0.0", "updateKind": "none", "mandatory": false }
}
```

Validate object types, non-negative version values, `channel === "stable"`, and a maximum serialized size of 64 KiB. Return a sanitized object containing only public fields.

- [ ] **Step 4: Add the route and ETag behavior**

Import `handleMobileManifest` in `server.js` and route `GET /api/mobile/manifest` before the static-file fallback. Compute ETag from the manifest body hash, set `Cache-Control: no-cache`, and return 304 when the request ETag matches.

- [ ] **Step 5: Run the focused server tests**

```powershell
node --test test/mobile-manifest.test.js
```

Expected: PASS with no secret fields in the response.

- [ ] **Step 6: Run the full server suite**

```powershell
npm test
```

Expected: existing tests continue to pass; HTTP integration skips remain limited to tests that require a running service.

### Task 2: Add Android DTO and API contract

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/MobileManifestDto.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/api/YunoSeekApi.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/MobileManifestDtoTest.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/YunoSeekApiTest.kt`

**Interfaces:**
- `MobileManifestDto` contains `schemaVersion`, `manifestVersion`, `generatedAt`, `channel`, `minSupportedVersionCode`, `maintenance`, `content`, `featureFlags`, and `apk`.
- `YunoSeekApi.getMobileManifest(): MobileManifestDto` performs `GET api/mobile/manifest`.

- [ ] **Step 1: Write serialization and Retrofit contract tests**

Cover a full manifest, omitted optional fields, unknown fields, malformed versions, and the exact request path `/api/mobile/manifest`.

- [ ] **Step 2: Run focused Android tests and verify the new tests fail**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*MobileManifestDtoTest" --tests "*YunoSeekApiTest"
```

Expected: FAIL because the DTO and API method are absent.

- [ ] **Step 3: Implement serializable DTOs with safe defaults**

Use separate small DTOs for `MaintenanceDto`, `ContentVersionDto`, and `ApkManifestDto`. Keep all optional strings nullable or empty and all booleans defaulted to `false` or the documented safe value.

- [ ] **Step 4: Add the Retrofit endpoint**

Add:

```kotlin
@GET("api/mobile/manifest")
suspend fun getMobileManifest(): MobileManifestDto
```

- [ ] **Step 5: Run focused tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*MobileManifestDtoTest" --tests "*YunoSeekApiTest"
```

Expected: PASS.

### Task 3: Persist and validate the last known configuration

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/ota/RemoteConfigSnapshot.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/ota/RemoteConfigStore.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/ota/RemoteConfigRepository.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/di/NetworkModule.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/ota/RemoteConfigRepositoryTest.kt`

**Interfaces:**
- `RemoteConfigSnapshot` is the validated app-facing model and contains no Retrofit DTOs.
- `RemoteConfigStore.snapshot: Flow<RemoteConfigSnapshot>` emits built-in defaults, then the last valid DataStore snapshot.
- `RemoteConfigRepository.refresh(): RefreshResult` performs a throttled refresh and never throws ordinary network or validation failures to the UI.
- `RefreshResult` is one of `Updated`, `NotModified`, `UsedCache`, or `UsedDefaults`.

- [ ] **Step 1: Write repository tests**

Cover:

```kotlin
@Test
fun `invalid remote values are rejected and defaults remain active`()

@Test
fun `network failure preserves the last valid snapshot`()

@Test
fun `304 does not replace the cached snapshot`()

@Test
fun `refresh is throttled within the configured interval`()
```

- [ ] **Step 2: Run focused tests and verify they fail**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*RemoteConfigRepositoryTest"
```

Expected: FAIL because the store and repository do not exist.

- [ ] **Step 3: Implement the validated snapshot**

Accept only:

- `channel == "stable"`;
- `schemaVersion == 1`;
- non-negative `manifestVersion`, `contentVersion`, and `minSupportedVersionCode`;
- `featureFlags` keys in the client allowlist;
- maintenance strings under 512 characters;
- `updateKind` in `none`, `major`, or `hotfix`.

Reject the whole remote snapshot when any required invariant fails.

- [ ] **Step 4: Implement DataStore persistence and refresh throttling**

Write the snapshot atomically, store `etag` and `lastCheckedAt`, use a six-hour default refresh interval, and retain the last valid snapshot when the request fails. Use the existing Hilt/DataStore conventions rather than creating a second Preferences DataStore instance.

- [ ] **Step 5: Wire the repository into Hilt**

Provide the repository and store from `NetworkModule.kt` or a focused OTA module. Keep `YunoSeekApi` as the only network dependency.

- [ ] **Step 6: Run focused tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*RemoteConfigRepositoryTest"
```

Expected: PASS.

### Task 4: Apply maintenance and safe feature flags without blocking startup

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/RemoteMaintenanceBanner.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/RemoteMaintenanceBannerTest.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt` only if new user-facing keys are required

**Interfaces:**
- `RemoteConfigRepository.snapshot` is collected as a lifecycle-aware state.
- `RemoteMaintenanceBanner` renders only when `maintenance.enabled` is true and does not cover the chat screen when `blocking` is false.
- The first feature flag is `enableRemoteContent`; no existing user setting is silently overwritten.

- [ ] **Step 1: Write UI/state tests**

Cover non-blocking maintenance, blocking maintenance, empty messages, and the default disabled state. Assert that an ordinary configuration refresh failure produces no banner.

- [ ] **Step 2: Run focused tests and verify they fail**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*RemoteMaintenanceBannerTest"
```

Expected: FAIL because the banner and state wiring are absent.

- [ ] **Step 3: Refresh configuration after the splash without blocking the first frame**

Start `refresh()` from a lifecycle-aware coroutine after the current splash/navigation content is composed. Load the cached snapshot immediately and update the state when refresh completes.

- [ ] **Step 4: Render the maintenance state**

Use the existing theme and localization system. A blocking message must explain that service maintenance is active; a non-blocking message can be dismissed and must not prevent chat interaction.

- [ ] **Step 5: Run focused tests and the complete Android unit suite**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*RemoteMaintenanceBannerTest"
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

Expected: both commands pass with zero failures and errors.

### Task 5: Document the server-side no-APK release procedure

**Files:**
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\data\mobile-manifest.example.json`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\README.md`
- Modify: `README.md`

- [ ] **Step 1: Add a redacted example manifest**

Include only public fields and show how to increment `manifestVersion` and `content.contentVersion`.

- [ ] **Step 2: Add the operator procedure**

Document:

1. edit or replace server prompt/content files;
2. update the public manifest atomically;
3. request `/api/mobile/manifest` and record the ETag;
4. confirm a new app request sees the changed server behavior;
5. restore the prior manifest if the change is incorrect.

- [ ] **Step 3: Run documentation checks**

```powershell
git diff --check -- README.md docs/superpowers/specs/2026-08-02-layered-ota-design.md docs/superpowers/plans/2026-08-02-ota-remote-config.md
```

Expected: no whitespace errors.
