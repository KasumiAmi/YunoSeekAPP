# Mobile Auth Bearer Session Fix Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复 Compose Android 第三方登录回调后 session 被 401 清除的问题，同时保持 Web Cookie 登录兼容。

**Architecture:** 服务端在统一的 `getSessionFromRequest` 边界支持 Cookie 和 Bearer；Android 网络拦截器只注入 Bearer，认证失效的处理下沉到 `AuthSyncCoordinator` 的账户快照同步边界。两端都继续复用现有 session hash、过期和账户查找逻辑。

**Tech Stack:** Node.js 18 `node:test`、现有文件型 auth store、Kotlin/JVM、Retrofit、OkHttp、DataStore、Robolectric。

## Global Constraints

- 当前实现目标是 `feature/compose-rewrite`；不引入 Expo、React Native 或 Expo Router。
- Web 服务端目录是 `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`；Android 文件位于当前仓库。
- 不修改 OAuth provider、回调 URI、mobile ticket 一次性消费、Web Cookie 属性或匿名模式。
- 不记录 session token、provider access token 或 client secret。
- 所有生产代码先有会失败的回归测试；不使用 reset、checkout 或递归删除用户现有改动。

---

### Task 1: 服务端支持 Bearer 请求会话

**Files:**
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\auth\auth-service.js:623-638`
- Test: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\auth-service.test.mjs`

**Interfaces:**
- `getSessionFromRequest(req)` 继续返回现有 `{ ...session, account, accountRecord } | null`。
- 请求凭证支持 `Authorization: Bearer <token>` 和现有 `yunoseek_session=<token>` Cookie；无效格式返回空会话，不抛出原始 token。

- [ ] **Step 1: Add the failing Bearer regression test**

在现有 `test/auth-service.test.mjs` 中新增测试：先用已有测试工厂完成一次登录，使用返回的 `sessionToken` 构造只包含 `authorization: Bearer ...` 的请求，断言 `getSessionFromRequest` 返回相同 accountId；同时保留 Cookie 请求断言。

- [ ] **Step 2: Run the focused Node test and verify it fails**

Run from `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`:

```powershell
npm test -- test/auth-service.test.mjs
```

Expected: the new Bearer assertion fails because the current implementation only reads `req.headers.cookie`.

- [ ] **Step 3: Implement the smallest request-token parser**

在 `getSessionFromRequest` 中从大小写不敏感的 `Authorization` header 提取严格的 `Bearer` token；没有有效 Bearer 时回退到 Cookie。提取出的 token 继续传给现有 `credentialHash("session", token)`，不改变后续过期、账户删除和 session 删除逻辑。

- [ ] **Step 4: Run the focused Node test and verify it passes**

```powershell
npm test -- test/auth-service.test.mjs
```

Expected: the auth-service suite passes with zero failures, including Cookie、Bearer、过期和 mobile ticket 测试。

### Task 2: Android 认证 401 边界修复

**Files:**
- Modify: `C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP\app\src\main\kotlin\asia\ownbangdream\yunoseek\data\remote\NetworkClient.kt:37-57`
- Modify: `C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP\app\src\main\kotlin\asia\ownbangdream\yunoseek\data\auth\AuthSyncCoordinator.kt:18-34`
- Modify: `C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP\app\src\test\kotlin\asia\ownbangdream\yunoseek\data\remote\AuthApiTest.kt`
- Modify: `C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP\app\src\test\kotlin\asia\ownbangdream\yunoseek\data\auth\AuthSyncCoordinatorTest.kt`

**Interfaces:**
- `NetworkClient.AuthSessionInterceptor` continues adding `Authorization: Bearer <token>` and no longer mutates `AuthSessionRepository` on response status.
- `AuthSyncCoordinator.syncIfReady()` clears the repository only when `ChatRepository.syncAccountSnapshot(authApi)` throws Retrofit `HttpException` with status 401; other exceptions retain the session.

- [ ] **Step 1: Change the Android tests to express the desired 401 behavior**

将 `AuthApiTest` 中原有的 `401 clears the persisted session` 改为 `401 does not clear the persisted session`；在 `AuthSyncCoordinatorTest` 新增一个 `HttpException(401)` 测试，断言账户同步收到明确认证失败时清除 session，并保留已有 offline 测试断言 session 不被清除。

- [ ] **Step 2: Run the focused Android tests and verify the changed test fails**

```powershell
\.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.remote.AuthApiTest" --tests "asia.ownbangdream.yunoseek.data.auth.AuthSyncCoordinatorTest"
```

Expected: the changed `AuthApiTest` fails because the current interceptor clears session on every 401; the new coordinator test also fails until the deliberate boundary is implemented.

- [ ] **Step 3: Remove repository mutation from the OkHttp interceptor**

保留读取 DataStore 和添加 Bearer 的逻辑，删除响应 401 后调用 `repository.clear()` 的副作用；拦截器将响应交还 Retrofit。

- [ ] **Step 4: Handle only account-sync 401 in the coordinator**

捕获 `retrofit2.HttpException`，仅当 `code() == 401` 时调用 `sessionRepository.clear()`；网络错误、5xx、4xx payload 错误和取消异常沿用现有保留 session 的行为。使用现有日志记录，不输出 token。

- [ ] **Step 5: Run the focused Android tests and verify they pass**

```powershell
\.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.remote.AuthApiTest" --tests "asia.ownbangdream.yunoseek.data.auth.AuthSyncCoordinatorTest"
```

Expected: both classes pass with zero failures.

### Task 3: 全量验证与真机回归

**Files:**
- No additional production files.
- Verify only the files listed in Tasks 1-2 plus existing unrelated worktree changes remain untouched.

- [ ] **Step 1: Run the complete Web test suite**

```powershell
npm test
```

Expected: exit code 0 with zero failed tests.

- [ ] **Step 2: Run the complete Android JVM test suite**

```powershell
\.\gradlew.bat :app:testDebugUnitTest
```

Expected: exit code 0 with zero failed tests.

- [ ] **Step 3: Build the Debug APK**

```powershell
\.\gradlew.bat :app:assembleDebug
```

Expected: exit code 0 and a refreshed `app-debug.apk`.

- [ ] **Step 4: Install the APK and perform the Microsoft callback regression**

仅使用已登录测试账号在设备上完成 Microsoft 授权；通过 ADB 检查回到 `asia.ownbangdream.yunoseek/.MainActivity` 后账户名在等待超过 30 秒仍存在，并抓取不含 token 的 Activity 状态、截图与 Logcat。不要把账号密码或 Authorization header 输出到日志或聊天。

- [ ] **Step 5: Inspect the scoped diff**

```powershell
git diff -- app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/NetworkClient.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthSyncCoordinator.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/AuthApiTest.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/data/auth/AuthSyncCoordinatorTest.kt
```

Expected: only the 401 ownership changes and their tests are present; no unrelated current-branch edits are staged or reverted.
