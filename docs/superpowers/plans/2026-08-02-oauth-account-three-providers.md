# QQ、GitHub、Microsoft OAuth 账户体系实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在当前 Compose Android 分支和 Node Web 服务之间建立可选的统一账户体系，接入 QQ、GitHub、Microsoft，并将现有引继码迁移为兼容的访客恢复入口。

**Architecture:** OAuth 授权码流程全部由 `deepseek-chat-local` 服务端完成，服务端只保存内部账户、第三方稳定 subject 和哈希后的会话凭证。Web 使用 HttpOnly Cookie，Compose Android 使用系统浏览器回调和一次性 mobile ticket；账户快照复用现有 handoff 清洗与合并规则。

**Tech Stack:** Node.js 18+ 内置 `fetch`/`crypto`/文件 API、现有 Node `node --test`、原生 Kotlin/Jetpack Compose、现有 OkHttp/Retrofit 网络层和 DataStore。

## Global Constraints

- 当前实现目标是 `feature/compose-rewrite` 分支；不得按原版 main 的 Expo 结构添加依赖或代码。
- Web 服务根目录为 `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`，Android 工程根目录为当前计划所在项目。
- `deepseek-chat-local` 当前不是 Git 仓库；Web-only 任务不执行 Git commit，以任务报告、文件清单和测试输出作为验收证据。Android 仓库提交必须使用 `git commit --only <task-files>`，不得带入既有暂存改动。
- `YUNOSEEK_AUTH_ENABLED` 默认为 `false`；任何 provider 配置不完整时，该 provider 不出现在客户端配置中。
- Client Secret、OAuth Access Token 和服务端 session secret 只能存在服务端配置或环境变量，不得进入 `public/`、Android 源码、APK、提交记录或测试 fixture。
- OAuth transaction 有效期 10 分钟且只能消费一次；mobile ticket 有效期 2 分钟且只能消费一次。
- Web session Cookie 使用 `HttpOnly; Secure; SameSite=Lax; Path=/`；服务端只保存 session token 的 SHA-256。
- provider 身份唯一键是 `(provider, subject)`；邮箱不能作为唯一主键，邮箱相同也不能自动合并账户。
- 访客引继码接口保持兼容；账户认领成功后旧引继码必须旋转，空快照不能覆盖已有账户快照。
- 每个生产函数先有失败测试，再写最小实现；每个任务完成后运行该任务测试并独立提交。
- 所有现有未提交改动属于用户，任务只能修改计划列出的文件；不得使用 `git reset --hard`、`git checkout --` 或递归删除。

---

## Task 1: 认证基础值对象与原子文件存储

**Files:**
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\auth\identity.js`
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\auth\auth-store.js`
- Test: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\auth-identity.test.mjs`
- Test: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\auth-store.test.mjs`

**Interfaces:**
- `identity.js` produces `SUPPORTED_AUTH_PROVIDERS`, `normalizeAuthProvider(value)`, `normalizeAuthSubject(provider, value)`, `createOpaqueToken(byteLength = 32)`, `hashOpaqueToken(token)`, `parseCookies(header)`, `serializeCookie(name, value, options)`, and `normalizeAuthProfile(provider, profile)`.
- `auth-store.js` produces `createAuthStore({ rootDir, now = () => Date.now() })` with `readJson(kind, key)`, `writeJson(kind, key, value)`, `deleteJson(kind, key)`, `createSessionRecord(record)`, `readSession(tokenHash)`, and `deleteSession(tokenHash)`.
- Store kinds are `accounts`, `identities`, `sessions`, `oauth-transactions`, and `mobile-tickets`; every write uses a random `.tmp` file followed by `rename`.

- [ ] **Step 1: Write failing identity tests**

```js
test("normalizes only the three enabled providers", () => {
  assert.equal(normalizeAuthProvider("GitHub"), "github");
  assert.equal(normalizeAuthProvider("qq"), "qq");
  assert.equal(normalizeAuthProvider("alipay"), null);
});

test("hashes opaque credentials without returning the credential", () => {
  const token = createOpaqueToken(32);
  assert.equal(hashOpaqueToken(token).length, 64);
  assert.notEqual(hashOpaqueToken(token), token);
});

test("serializes secure session cookies and parses multiple cookies", () => {
  const header = serializeCookie("yunoseek_session", "abc", {
    httpOnly: true, secure: true, sameSite: "lax", path: "/", maxAge: 2592000
  });
  assert.match(header, /HttpOnly/);
  assert.match(header, /SameSite=Lax/);
  assert.equal(parseCookies("yunoseek_session=abc; theme=dark").theme, "dark");
});
```

- [ ] **Step 2: Run the identity test to verify it fails for missing exports**

Run: `npm test -- test/auth-identity.test.mjs`

Expected: FAIL because `../auth/identity.js` does not yet exist or its named exports are missing.

- [ ] **Step 3: Implement the identity helpers**

Use `node:crypto` `randomBytes` and `createHash("sha256")`. Reject empty subjects, unknown providers, invalid cookie names, and control characters. Cookie values must be encoded with `encodeURIComponent`; parser errors must return an empty value rather than throw.

- [ ] **Step 4: Write failing atomic-store tests**

```js
test("writes and reads an account record from the configured auth root", async () => {
  const rootDir = await mkdtemp(join(tmpdir(), "yunoseek-auth-"));
  const store = createAuthStore({ rootDir });
  await store.writeJson("accounts", "account-1", { id: "account-1" });
  assert.deepEqual(await store.readJson("accounts", "account-1"), { id: "account-1" });
  await rm(rootDir, { recursive: true, force: true });
});

test("missing records return null and delete is idempotent", async () => {
  const rootDir = await mkdtemp(join(tmpdir(), "yunoseek-auth-"));
  const store = createAuthStore({ rootDir });
  assert.equal(await store.readJson("sessions", "missing"), null);
  await store.deleteJson("sessions", "missing");
  await rm(rootDir, { recursive: true, force: true });
});
```

- [ ] **Step 5: Run the store test to verify the expected missing-module failure**

Run: `npm test -- test/auth-store.test.mjs`

Expected: FAIL because `auth-store.js` is not implemented yet.

- [ ] **Step 6: Implement the store and session record helpers**

Validate `kind` against the five allowed directories, reject path separators in keys, create directories lazily, write compact JSON to a unique temp file, and rename it over the target. `readJson` returns `null` only for `ENOENT`; other filesystem or JSON errors propagate.

- [ ] **Step 7: Run Task 1 tests and record the Web-only deliverable**

Run: `npm test -- test/auth-identity.test.mjs test/auth-store.test.mjs`

Expected: all Task 1 tests pass with zero failures. Because the Web root is not a Git checkout, leave the two Web files in place and write their absolute paths plus the test output into the task report; do not run a Git commit.

## Task 2: GitHub、Microsoft、QQ provider 适配器

**Files:**
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\auth\providers.js`
- Test: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\auth-providers.test.mjs`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\config.example.json`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\.env.example`

**Interfaces:**
- `createAuthProviders({ fetchImpl = globalThis.fetch })` returns `get(provider)` and `listConfigured(config)`.
- Each adapter implements `authorizationUrl({ config, state, redirectUri, codeChallenge })`, `exchangeCode({ config, code, redirectUri, codeVerifier })`, and `fetchProfile({ config, accessToken })`.
- `exchangeCode` returns `{ accessToken, tokenType, expiresIn }`; `fetchProfile` returns `{ subject, displayName, avatarUrl, email, emailVerified }`.
- No adapter writes files, cookies, or logs secrets; all network calls have an AbortController timeout of 10 seconds and reject non-2xx responses with a provider-neutral error.

- [ ] **Step 1: Write failing provider URL and response fixture tests**

```js
test("GitHub authorization URL contains exact callback and state", () => {
  const provider = createAuthProviders().get("github");
  const url = new URL(provider.authorizationUrl({
    config: { clientId: "id" }, state: "state", redirectUri: "https://example.test/callback"
  }));
  assert.equal(url.hostname, "github.com");
  assert.equal(url.searchParams.get("state"), "state");
  assert.equal(url.searchParams.get("redirect_uri"), "https://example.test/callback");
});

test("Microsoft profile uses the Graph stable id, not email", async () => {
  const provider = createAuthProviders({ fetchImpl: async () => new Response(
    JSON.stringify({ id: "graph-id", displayName: "Kasumi", mail: null, userPrincipalName: "x@example.test" }),
    { status: 200, headers: { "content-type": "application/json" } }
  ) }).get("microsoft");
  assert.deepEqual(await provider.fetchProfile({ config: {}, accessToken: "token" }), {
    subject: "graph-id", displayName: "Kasumi", avatarUrl: "", email: "x@example.test", emailVerified: false
  });
});

test("QQ JSONP openid response is normalized to a subject", async () => {
  const provider = createAuthProviders({ fetchImpl: async (url) => new Response(
    url.toString().includes("access_token") ? "access_token=qq-token&expires_in=777" :
      "callback( {\\"client_id\\":\\"app\\",\\"openid\\":\\"openid-1\\"} )",
    { status: 200 }
  ) }).get("qq");
  const profile = await provider.fetchProfile({ config: { appId: "app" }, accessToken: "qq-token" });
  assert.equal(profile.subject, "openid-1");
});
```

- [ ] **Step 2: Run the provider tests to verify missing-adapter failure**

Run: `npm test -- test/auth-providers.test.mjs`

Expected: FAIL because `auth/providers.js` is not implemented.

- [ ] **Step 3: Implement the three provider adapters**

Use these fixed endpoints and configuration rules:

- GitHub: `https://github.com/login/oauth/authorize`, `https://github.com/login/oauth/access_token`, `https://api.github.com/user`; request `read:user` and fetch `/user/emails` only when configured.
- Microsoft: tenant-specific v2 authorize/token endpoints and `https://graph.microsoft.com/v1.0/me`; request `openid profile email User.Read`; use `config.tenant` defaulting to `consumers`.
- QQ: `https://graph.qq.com/oauth2.0/authorize`, `https://graph.qq.com/oauth2.0/token`, and `https://graph.qq.com/oauth2.0/me`; parse URL-encoded token output and JSONP openid output without evaluating response text.

Use `state` in every authorization URL. Include `code_challenge` only when the adapter supports it; provider configuration must not require PKCE for QQ. Use `Accept: application/json` where supported and never include client secrets in query strings.

- [ ] **Step 4: Add disabled-by-default provider configuration examples**

Add an `auth` object with empty provider values to `config.example.json`, and add these empty server-only variables to `.env.example`:

```text
YUNOSEEK_AUTH_ENABLED=false
YUNOSEEK_AUTH_BASE_URL=https://yunoseek.ownbangdream.asia
YUNOSEEK_AUTH_SESSION_SECRET=
YUNOSEEK_GITHUB_CLIENT_ID=
YUNOSEEK_GITHUB_CLIENT_SECRET=
YUNOSEEK_MICROSOFT_CLIENT_ID=
YUNOSEEK_MICROSOFT_CLIENT_SECRET=
YUNOSEEK_MICROSOFT_TENANT=consumers
YUNOSEEK_QQ_APP_ID=
YUNOSEEK_QQ_APP_SECRET=
```

- [ ] **Step 5: Run provider tests and record the Web-only deliverable**

Run: `npm test -- test/auth-providers.test.mjs`

Expected: all provider fixture tests pass with no network requests to real providers. Leave the Web files in place and record the file list and test output in the task report; do not run a Git commit.

## Task 3: 账户、会话、OAuth 回调和引继码认领服务

**Files:**
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\auth\auth-service.js`
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\auth-service.test.mjs`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\server.js`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\config.example.json`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\.env.example`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\.gitignore`

**Interfaces:**
- `createAuthService({ config, store, providers, now = () => Date.now(), fetchImpl })` returns `publicConfig()`, `begin(provider, options)`, `complete(provider, query, cookies)`, `getSessionFromRequest(req)`, `logout(sessionToken)`, `getAccountSnapshot(accountId)`, `syncAccountSnapshot(accountId, snapshot)`, `claimHandoff(accountId, handoffToken, handoffApi)`, and `exchangeMobileTicket(ticket)`.
- `test/auth-service.test.mjs` defines `makeTestAuthService(overrides = {})`: it creates a temporary `auth` root with `createAuthStore`, supplies deterministic provider fixtures for all three providers, passes a complete test config with `baseUrl`, `sessionSecret`, and callback allow-list, and returns `{ service, rootDir }` so each test can remove the directory in `t.after`.
- Add server routes: `GET /api/auth/config`, `GET /api/auth/me`, `POST /api/auth/logout`, `GET /auth/:provider/start`, `GET /auth/:provider/callback`, `GET /api/auth/account/snapshot`, `POST /api/auth/account/snapshot`, `POST /api/auth/handoff/claim`, and `POST /api/auth/mobile/exchange`.
- `publicConfig()` returns only `{ enabled, providers: [{ id, label }] }`; it never returns client secrets, session secrets, or provider endpoints containing credentials.
- Web callback redirects to a fixed allowed same-origin result page; Android callback creates a 2-minute one-use ticket and redirects only to the configured `yunoseek://auth/callback` scheme.

- [ ] **Step 1: Write failing service tests for session and identity behavior**

```js
test("same provider subject reuses an account and different providers do not merge by email", async () => {
  const service = makeTestAuthService();
  const first = await service.complete("github", githubCallbackQuery("gh-1", "same@example.test"), "state-cookie");
  const second = await service.complete("microsoft", microsoftCallbackQuery("ms-1", "same@example.test"), "state-cookie-2");
  assert.notEqual(first.account.id, second.account.id);
  const again = await service.complete("github", githubCallbackQuery("gh-1", "other@example.test"), "state-cookie-3");
  assert.equal(again.account.id, first.account.id);
});

test("expired or reused OAuth state is rejected", async () => {
  const service = makeTestAuthService({ now: () => 1000 });
  const begun = await service.begin("github", { client: "web", returnTo: "/" });
  await assert.rejects(
    service.complete("github", { code: "x", state: begun.state }, begun.cookie),
    /expired|invalid/i
  );
});

test("mobile ticket can be exchanged only once", async () => {
  const service = makeTestAuthService();
  const result = await service.createMobileLoginForTest("account-1");
  assert.equal((await service.exchangeMobileTicket(result.ticket)).accountId, "account-1");
  await assert.rejects(service.exchangeMobileTicket(result.ticket), /expired|used|invalid/i);
});
```

- [ ] **Step 2: Run the service tests to verify they fail before implementation**

Run: `npm test -- test/auth-service.test.mjs`

Expected: FAIL because `auth/auth-service.js` and the service test factory are not implemented.

- [ ] **Step 3: Implement account creation, OAuth transaction, sessions, and mobile tickets**

Generate account IDs from random bytes, store `createdAt`, `updatedAt`, display profile and linked identities. Hash session/ticket/state secrets before persistence. Enforce 10-minute OAuth transaction, 2-minute mobile ticket, 30-day session, one-time state/ticket consumption, allowed provider list, and fixed callback targets. Use timing-safe comparison for values that are compared as secrets.

- [ ] **Step 4: Implement account snapshot synchronization and handoff claiming**

Account snapshots must pass through the existing `sanitizeHandoffSnapshot`, `mergeHandoffConversations`, `mergeHandoffDeletions`, and `mergeCardFavorites` logic. `syncAccountSnapshot` merges incoming and stored snapshots and writes the merged result atomically. `claimHandoff` reads an existing handoff record through injected callbacks, merges it into the account, creates a new handoff token, deletes the old record, and returns the merged snapshot plus new token.

- [ ] **Step 5: Wire config and request routes into `server.js`**

Load `auth` from environment variables and file config without logging secrets. Add the auth runtime after `loadServerConfig`, route auth endpoints before static handling, parse JSON with the existing body size guard, and use existing `sendJson`/`sendResponse` helpers. Unauthenticated snapshot and claim requests return 401; disabled provider returns 404; invalid callback state returns 400; provider failure returns a generic 502 page without raw token/error output.

- [ ] **Step 6: Add server-level route tests with a local HTTP server**

Start the exported server handler on an ephemeral port with a temp auth root and disabled provider config. Assert `/api/auth/config` returns no enabled providers, `/api/auth/me` returns 401, `/api/auth/logout` clears the cookie, and existing handoff interop tests still pass. Use provider fetch fixtures only; do not call QQ/GitHub/Microsoft.

- [ ] **Step 7: Run all Web tests and record the Web-only deliverable**

Run: `npm test`

Expected: the complete existing Web suite and new auth tests pass with zero failures. Leave the Web files in place and record the file list and test output in the task report; do not run a Git commit.

## Task 4: Web 登录入口与账户同步界面

**Files:**
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\public\auth-ui.js`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\public\index.html`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\public\app.js`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\public\styles.css`
- Test: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\auth-ui.test.mjs`

**Interfaces:**
- `auth-ui.js` exports `createAuthUi({ fetchImpl, location, document })` with `loadConfig()`, `loadMe()`, `startLogin(provider)`, `logout()`, `syncSnapshot(snapshot)`, and `claimHandoff(token)`.
- `test/auth-ui.test.mjs` defines `fixtureFetch({ providers = [], me = null })`, a real `Response`-returning fetch fixture that records requests and responds to `/api/auth/config` and `/api/auth/me` without creating a browser or calling a network.
- Add an “账户与同步” entry next to the existing handoff entry, not a forced login wall. The panel shows current account, linked provider, sync status, three provider buttons only when `/api/auth/config` enables them, and a logout button.
- On page bootstrap, load `/api/auth/me`; an authenticated session performs an initial snapshot sync after local state hydration. Anonymous users retain the existing handoff auto-create/push/pull behavior.

- [ ] **Step 1: Write failing DOM contract tests**

```js
test("provider buttons are rendered only from server configuration", async () => {
  const ui = createAuthUi({ fetchImpl: fixtureFetch({ providers: ["github", "microsoft"] }) });
  await ui.loadConfig();
  assert.equal(ui.availableProviders().map((item) => item.id).join(","), "github,microsoft");
  assert.equal(ui.availableProviders().some((item) => item.id === "qq"), false);
});

test("anonymous sync keeps the existing handoff path", async () => {
  const ui = createAuthUi({ fetchImpl: fixtureFetch({ me: null }) });
  await ui.loadMe();
  assert.equal(ui.syncMode(), "handoff");
});
```

- [ ] **Step 2: Run the UI test to verify missing module failure**

Run: `npm test -- test/auth-ui.test.mjs`

Expected: FAIL because `public/auth-ui.js` does not exist.

- [ ] **Step 3: Implement the UI controller and static markup**

Use the existing modal/dialog conventions, existing locale copy mechanism, and existing `apiUrl()` helper. Do not put provider secrets or access tokens in localStorage. Login buttons must navigate to the server start URL, not provider URLs built in browser JavaScript. Account snapshot failures display a retry message and leave local conversations untouched.

- [ ] **Step 4: Wire account sync with existing handoff lifecycle**

After local state restoration and before periodic push, choose account snapshot mode when `/api/auth/me` returns an account. Keep the current handoff token in localStorage for anonymous users. When the user claims a handoff, replace the local snapshot with the server merged result only after a successful response and update the displayed token with the rotated token.

- [ ] **Step 5: Run UI/static tests and record the Web-only deliverable**

Run: `npm test -- test/auth-ui.test.mjs test/handoff-card-favorites.test.mjs test/handoff-interop.test.mjs`

Expected: all selected tests pass. Leave the Web files in place and record the file list and test output in the task report; do not run a Git commit.

## Task 5: Compose Android 会话与系统浏览器回调

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthSession.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthCallback.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthSessionRepository.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/api/AuthApi.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/AuthDtos.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthSessionRepositoryTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/AuthApiTest.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/NetworkClient.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt`

**Interfaces:**
- `AuthSession` contains `accountId`, `displayName`, `provider`, `accessToken`, and `expiresAt`.
- `AuthCallback.kt` exposes `data class AuthCallback(val ticket: String)` and `fun parseAuthCallback(uri: Uri): AuthCallback?`; it accepts only scheme `yunoseek`, host `auth`, path `/callback`, and a nonblank `ticket` query parameter.
- `AuthSessionRepository` exposes `session: Flow<AuthSession?>`, `save(session)`, and `clear()`; use the existing DataStore/serialization conventions and never log the access token.
- `AuthApi` exposes `exchangeMobileTicket(ticket)`, `getMe()`, `getAccountSnapshot()`, `syncAccountSnapshot(snapshot)`, and `logout()`.
- `NetworkClient` adds `Authorization: Bearer <token>` only when a session token exists; anonymous requests remain unchanged.
- MainActivity accepts only `yunoseek://auth/callback?ticket=...`, rejects other schemes/hosts, exchanges the ticket once, and forwards success to the ViewModel.

- [ ] **Step 1: Write failing JVM tests for session persistence and callback validation**

```kotlin
@Test fun `saving then reading session preserves token and account`() = runTest {
    repository.save(AuthSession("account-1", "Kasumi", "github", "secret", 9_999L))
    assertEquals("account-1", repository.session.first()?.accountId)
    assertEquals("secret", repository.session.first()?.accessToken)
}

@Test fun `invalid callback scheme is ignored`() {
    assertNull(parseAuthCallback(Uri.parse("https://evil.example/callback?ticket=x")))
}
```

- [ ] **Step 2: Run the Android tests to verify missing-class failure**

Run: `./gradlew :app:testDebugUnitTest --tests '*AuthSessionRepositoryTest' --tests '*AuthApiTest'`

Expected: FAIL because the new auth classes and callback parser do not yet exist.

- [ ] **Step 3: Implement session repository and DTO/API layer**

Use existing Retrofit/OkHttp converters and `NetworkClient` construction. Store the token in the existing private app DataStore, clear it on logout or 401, and do not persist the provider Access Token separately from the session object. Keep the API base URL exactly the current YunoSeek server URL.

- [ ] **Step 4: Implement manifest callback and MainActivity handoff**

Register `yunoseek` scheme for the main activity with `singleTop`; handle both initial intent and `onNewIntent`. Consume the ticket through `AuthApi` once, clear the intent data after processing, and show a recoverable error in the settings account row when exchange fails.

- [ ] **Step 5: Add account row and provider launch buttons**

The settings row displays “登录与同步” for anonymous state and account/provider for authenticated state. Launch `https://<server>/auth/{provider}/start?client=android&returnTo=yunoseek%3A%2F%2Fauth%2Fcallback` through the system browser. Display only providers returned by `/api/auth/config`; no SDK or client secret is added for QQ, GitHub, or Microsoft.

- [ ] **Step 6: Run Android unit tests and Debug build**

Run: `./gradlew :app:testDebugUnitTest --tests '*Auth*'` and `./gradlew :app:assembleDebug`.

Expected: auth tests pass and the existing Debug APK builds successfully without changing the app package or the existing handoff screen behavior.

- [ ] **Step 7: Commit Task 5 without touching existing staged files**

Run: `git commit --only app/src/main/AndroidManifest.xml app/src/main/kotlin/asia/ownbangdream/yunoseek/data/auth app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/api/AuthApi.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/AuthDtos.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/NetworkClient.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt -m "feat(android): add optional account session and oauth callback"`.

Expected: the commit contains only Task 5 files and the pre-existing staged files remain staged but uncommitted.

## Task 6: 全量验证、配置说明和记忆日志

**Files:**
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\README.md`
- Create: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\docs/auth-oauth-setup.md`
- Modify: `memory/2026-08-02.md`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\.workbuddy\memory\2026-08-02.md`

- [ ] **Step 1: Write deployment/configuration documentation**

Document the three provider console settings, exact production callback URLs, required environment variables, disabled-by-default behavior, account linking, handoff migration, Android callback scheme, secret rotation, and provider review prerequisites. Include placeholders only for values the operator must supply; do not include real credentials.

- [ ] **Step 2: Run Web and Android verification commands**

Run from Web root: `npm test`.

Run from Android root: `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug`.

Run static security checks: `rg -n -i "client_secret|access_token|session_secret|YUNOSEEK_.*SECRET" public app/src config.example.json docs README.md` and verify only empty examples/documentation variable names are present; no secret value may appear.

- [ ] **Step 3: Verify disabled production behavior**

Start the server with no auth environment variables and query `/api/auth/config`; expected response is HTTP 200 with `enabled:false` and an empty provider list. Query `/api/auth/me`; expected response is HTTP 401 without a session cookie. Existing `/api/handoff/create` and `/api/handoff/pull` tests must remain green.

- [ ] **Step 4: Run requirement audit and commit documentation**

Check every completion criterion in `docs/superpowers/specs/2026-08-02-oauth-account-three-providers-design.md`, record actual test counts and build paths in the two memory logs, and commit only Task 6 documentation. Do not claim real provider login success until real AppID/Secret credentials and production callback URLs have been configured and manually smoke-tested.
