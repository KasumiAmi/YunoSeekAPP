# Search Results Display Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 将已持久化的 `searchResults` JSON 转成安全、可折叠、可打开来源链接的 Material 3 搜索结果卡片，并保持旧消息与流式消息稳定。

**Architecture:** 在 chat UI 模块内新增无 Compose 依赖的 `SearchResultParser`/展示模型，负责兼容服务端真实 `{status,sources}` 协议及历史包装格式；`ConversationList` 只消费解析后的模型，在 assistant 正文下方渲染默认收起的 `SearchResultsCard`。外链交互只允许 `http(s)`，通过 `LocalUriHandler` 打开。

**Tech Stack:** Kotlin, kotlinx.serialization.json, Jetpack Compose Material 3, JUnit 5, AssertJ, Gradle Android debug build, ADB.

## Global Constraints

- 只在 `feature/compose-rewrite` 分支工作，绝不修改 `main`。
- 保留工作区已有未提交文件，不要 reset、checkout、清理或将其加入提交。
- 每个实现任务先写失败测试，再写最小实现；完成后运行对应测试。
- 只允许 `http` 和 `https` 来源触发浏览器打开；不记录完整原始搜索 JSON。
- 搜索结果异常不能阻塞正文、附件、reasoning 或流式状态。

## Task 1: Define parser contract with failing JVM tests

**Files:**
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/SearchResultParserTest.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/SearchResultParser.kt`

- [x] 1.1 在测试中定义 `SearchResults`/`SearchSource` 的预期字段和解析入口。
- [x] 1.2 先添加失败测试：真实 `{status,sources}` payload 能解析标题、URL、摘要、站点和状态。
- [x] 1.3 添加失败测试：裸数组、`results`/`items`/`data` 包装和 `link`/`href` 字段别名均能解析。
- [x] 1.4 添加失败测试：URL 去重、无 URL 条目按标题去重、最多 10 条、host 回退和过长字段截断。
- [x] 1.5 添加失败测试：非法 JSON、空结果、非法字段类型返回空结果；`http/https` 可点击，其他协议不可点击。
- [x] 1.6 运行 `./gradlew.bat :app:testDebugUnitTest --tests '*SearchResultParserTest'`，确认测试在实现前按预期失败。

## Task 2: Implement safe parser

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/SearchResultParser.kt`

- [x] 2.1 使用 `Json.parseToJsonElement` 安全解析顶层对象/数组，并对字段类型做字符串化保护。
- [x] 2.2 支持 `sources`、`results`、`items`、`data` 包装和服务端现有字段别名。
- [x] 2.3 规范化标题、站点、摘要和 URL，限制长度并过滤非 `http(s)` scheme。
- [x] 2.4 按 URL/标题去重并限制 10 条；任何异常返回空模型而不是抛出。
- [x] 2.5 运行 parser 测试，确认全部通过。

## Task 3: Add localized labels and message card UI

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationList.kt`
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/SearchResultsCard.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/SearchResultsUiModelTest.kt` (only if a UI-facing formatter is extracted)

- [x] 3.1 添加搜索来源未知标题等必要本地化词条，复用现有 `searchResults`、`searchedPages`、`sourceLink`。
- [x] 3.2 在 assistant bubble 正文之后接入 `SearchResultsCard`；空/非法结果不渲染空容器。
- [x] 3.3 使用 Material 3 surface、紧凑间距、标题/host/摘要两行截断和箭头，默认收起。
- [x] 3.4 使用消息 ID 记忆展开状态；展开内容不改变 Room 数据。
- [x] 3.5 使用 `LocalUriHandler` 打开合法 URL；非法 scheme 显示为静态来源且不调用外链处理器。
- [x] 3.6 保持附件、reasoning、正文、时间戳及流式 spinner 的现有顺序和行为。
- [x] 3.7 运行 `./gradlew.bat :app:testDebugUnitTest --tests '*SearchResultParserTest'` 与现有 chat 测试。

## Task 4: Review, build, install and device acceptance

**Files:**
- Modify: only implementation files above if review finds a defect.
- Create: `docs/yunoseek-search-results.png` (device evidence, do not stage unrelated existing docs).

- [x] 4.1 检查 `git diff --check`、分支和待提交文件，确保不包含 `main` 或工作区已有改动。
- [x] 4.2 运行全量 JVM 测试：`./gradlew.bat :app:testDebugUnitTest`。
- [x] 4.3 构建 debug APK：`./gradlew.bat :app:assembleDebug`。
- [x] 4.4 使用 `adb -s 3B15AU01JQ100000 install -r app/build/outputs/apk/debug/app-debug.apk` 安装测试机版本。
- [x] 4.5 通过 ADB 启动应用、构造/触发一条带搜索来源的对话，截图检查默认收起、展开、来源点击和正文不跳动。
- [x] 4.6 检查 logcat 中无 `FATAL EXCEPTION`/`AndroidRuntime`，并保留截图作为证据。
- [x] 4.7 使用独立提交提交本阶段代码，提交信息为 `feat(chat): display search result sources`。
