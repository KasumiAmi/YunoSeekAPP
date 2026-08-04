# Phase 6：发布候选与合并准备 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 Phase 6.1–6.4 的范围冻结、接口/隐私加固、Release Candidate 验证和合并前交接；Phase 6.5 由用户亲自确认，不在本计划执行。

**Architecture:** 保持现有 Kotlin/Compose Android 客户端与 `deepseek-chat-local` Node 服务端的边界。Android 继续使用 Retrofit/MockWebServer 做客户端契约验证，服务端使用自身 Node test suite 验证路由；发布阶段只生成和验证产物，不自动改变 `main` 或生产环境。

**Tech Stack:** Kotlin 2.3.21、Jetpack Compose/Material 3、Retrofit、OkHttp MockWebServer、Room、DataStore、Hilt、JUnit 5、Node.js `node --test`、Gradle、ADB、apksigner。

## Global Constraints

- 只在 `feature/compose-rewrite` 工作，不修改 `main`。
- 不使用 `git reset`、`git checkout --` 或递归删除；保留用户已有未提交文件和截图。
- 不执行 Phase 6.5 的 merge、tag、GitHub Release、生产部署或最终上线确认。
- 每个 Kotlin 行为修改遵循 RED → GREEN → REFACTOR；构建配置和文档只做独立验证。
- 最终必须运行 Android 全量单测、Debug/Release 构建和服务端 `npm test`。

---

### Task 1：Phase 6.1 基线冻结与范围审计

**Files:**
- Create: `docs/superpowers/specs/2026-08-02-phase6-release-hardening-design.md`
- Create: `docs/superpowers/plans/2026-08-02-phase6-release-hardening.md`
- Create: `docs/superpowers/reports/2026-08-02-phase6-baseline.md`

- [x] **Step 1: 记录当前分支、最近提交和工作区状态。**

```powershell
git branch --show-current
git log -8 --oneline
git status --short
```

期望：分支为 `feature/compose-rewrite`；工作区的既有修改全部保留并进入基线报告。

- [x] **Step 2: 核对发布配置和签名资产。**

```powershell
Get-Content app/build.gradle.kts
Get-ChildItem keystore -Force
Get-ChildItem app/build/outputs/apk/release -Force
```

记录 `versionCode`、`versionName`、minify/shrink 状态、签名文件存在性和已有 APK 体积。

- [x] **Step 3: 核对服务端实际路由和 IP 映射来源。**

```powershell
rg -n "/api/(model-health|announcement|handoff|search|chat)" "C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\server.js"
rg -n "api\.ip\.sb|Hong Kong|Macau|Taiwan|chinaRegionMap" "C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\public\app.js"
```

确认 Android 端的 IP mapper 保留大陆省市、ISP 和港澳台三地标签，不把历史 Web 知识库路由误当作 Compose 归档页。

- [x] **Step 4: 保存本阶段基线报告。** 报告列出审计命令、实际输出摘要、用户文件保护规则和不属于 6.1 的动作。

---

### Task 2：Phase 6.2 接口契约与取消/隐私边界

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffViewModel.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffSummaryDialog.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\server.js`
- Modify: `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\package.json`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffViewModelTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/YunoSeekApiTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseParserTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/i18n/I18nTest.kt`

**Interfaces:**
- `HandoffViewModel` 的普通网络异常继续写入 `HandoffPushResult.Error`；`CancellationException` 必须向上抛出。
- 新增 `ipInfoPrivacy` 翻译 key，四种 locale 都返回非空说明；交接页与摘要对话框只展示说明，不改变 IP 查询和缓存实现。
- `YunoSeekApiTest` 至少覆盖真实 `chatQuota.totalTokens/updatedAt`、公告 `announcements` 历史数组和交接码请求路径；`SseParserTest` 覆盖服务端 `event: yuno-search` 来源事件。

- [x] **Step 1: 先写取消和契约回归测试。** 取消测试使 `pushHandoff` 抛出 `CancellationException`，断言返回 Job 保持取消且 UI 不被改写成 Error；API 测试加入当前服务器 JSON 形状。
- [x] **Step 2: 运行 focused tests，确认新增取消断言在旧实现上失败。**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*HandoffViewModelTest" --tests "*YunoSeekApiTest" --tests "*I18nTest" --console=plain
```

- [x] **Step 3: 最小实现。** 在 HandoffViewModel 的 create/restore/push/pull 四个动作中先捕获并重新抛出 `CancellationException`，再捕获普通异常；加入 IP 查询用途/来源/本地缓存/失败影响的本地化说明。
- [x] **Step 4: focused tests 变绿后运行服务端测试。**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*HandoffViewModelTest" --tests "*YunoSeekApiTest" --tests "*I18nTest" --console=plain
npm test
```

- [x] **Step 5: 复核 API 与 IP 映射没有被重写。** `rg` 确认 `IpInfoApi` 仍指向 `https://api.ip.sb/geoip`，mapper 的大陆省市及 `中国香港/中国澳门/中国台湾` 测试仍通过。

---

### Task 3：Phase 6.3 Release Candidate 构建和设备门禁

**Files:**
- No source change unless a verified build/test failure requires it.
- Create: `docs/superpowers/reports/2026-08-02-phase6-release-candidate.md`

- [x] **Step 1: 运行 Android 全量单测并解析 XML。**

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

记录 tests、failures、errors、skipped 的总数。

- [x] **Step 2: 构建 Debug 和 Release。**

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleRelease --console=plain
```

两项均需退出码 0，并记录两个 APK 的绝对路径和字节数。

- [x] **Step 3: 验证版本、签名和校验和。**

```powershell
Get-FileHash app\build\outputs\apk\debug\app-debug.apk -Algorithm SHA256
Get-FileHash app\build\outputs\apk\release\app-release.apk -Algorithm SHA256
apksigner verify --verbose app\build\outputs\apk\release\app-release.apk
keytool -printcert -jarfile app\build\outputs\apk\release\app-release.apk
```

记录 `versionCode=7`、`versionName=2.0.0`、V2 签名结果和证书 SHA-256；若当前版本字段发生变化，以构建产物为准。

- [x] **Step 4: 覆盖安装 Debug APK 并做最小运行回归。** `emulator-5554` 可用；已完成冷启动、打开侧栏、进入交接摘要/管理页、设置页和归档会话页检查。
- [x] **Step 5: 清空 logcat 再冷启动。** 应用 PID 过滤后的关键崩溃模式均为 0。

---

### Task 4：Phase 6.4 合并前交接报告

**Files:**
- Create: `docs/superpowers/reports/2026-08-02-phase6-baseline.md`
- Create: `docs/superpowers/reports/2026-08-02-phase6-release-candidate.md`

- [x] **Step 1: 汇总变更范围。** 基线报告和 RC 报告已区分本阶段文件与用户已有文件，并明确没有删除截图、日志或知识库服务器文件。
- [x] **Step 2: 汇总验证结果。** RC 报告已写入 Android/Node 命令、测试数量、APK 路径和 hash、签名、设备和 logcat 结果及外部服务限制。
- [x] **Step 3: 写回滚说明。** 已记录本阶段前 commit `d8245df` 和不执行破坏性工作区恢复的回滚方式。
- [x] **Step 4: 输出 Phase 6.5 用户清单但不执行。** RC 报告已列出用户确认后的 `git add`、commit/merge、tag、Release 和线上 smoke test。
- [x] **Step 5: 最终检查。** `git diff --check` 通过；Compose 端已无知识库入口、旧用量错误或 `refreshTokenUsage` 引用。

```powershell
git diff --check
git status --short
rg -n "知识库|查看归档知识库|onOpenArchive|tokenUsageError|refreshTokenUsage" app/src/main/kotlin
```

最终报告必须明确：6.1–6.4 已完成的证据和 6.5 尚未执行的边界。
