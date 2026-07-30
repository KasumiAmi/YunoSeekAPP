# Phase 5：方案 B — Compose 原生重写

**创建日期**：2026-07-28
**分支**：`feature/compose-rewrite`（不动 main）
**前置**：Phase 4 液态玻璃 Web Shell 已完成（composer 折射生效，sidebar 不生效符合预期）
**目标**：用纯 Kotlin + Compose 重写 UI，拿到 lyricon 级"真折射 + 重力高光"天花板效果

---

## 1. 决策汇总

| # | 决策项 | 选择 | 理由 |
|---|---|---|---|
| 1 | 消息渲染 | 路线 B（纯 Compose 原生渲染） | 数学公式低频，性能优势明显 |
| 2 | 液态玻璃 | 方案 ②（haze + 自研 AGSL） | lyricon 同款架构，真折射天花板 |
| 3 | 迁移策略 | 策略 C（绿场开发，feature 分支） | 技术栈干净，无 Expo/RN 抽象层 |
| 4 | 数据迁移 | 选项 B（引继码 + 引导式 UX） | 复用 handoff 通道，零迁移代码 |
| 5 | minSdk | 29（lyricon 同款） | AGSL 条件生效，覆盖 95%+ 用户 |
| 6 | APK 自更新 | 选项 A（移植现有 OkHttp + Intent） | 复用 FileProvider authority，服务端 API 零改动 |
| 7 | applicationId | 保持 `asia.ownbangdream.yunoseek` | 同签名升级，用户无感 |
| 8 | keystore | 选项 B（新 release.keystore + 旧版签名迁移） | 安全性提升，可上架 Play Store |
| 9 | UI 范围 | 全部页面重写（无裁剪） | 视觉一致性 |
| 10 | 导航 | Jetpack Navigation Compose（单 Activity） | 比 lyricon 多 Activity 更现代 |
| 11 | 开发顺序 | about → licenses → schedule → archive → handoff → settings → 聊天主页 | 从简到繁 |
| 12 | i18n | 选项 B（Kotlin Map + 自研 t() 引擎） | 158 词条 1:1 翻译，零数据损失 |
| 13 | 状态管理 | 选项 A（Room + StateFlow + Repository） | 高效查询，Flow 响应式 |
| 14 | 网络层 | Retrofit + OkHttp SSE + kotlinx.serialization | lyricon 同款 OkHttp |
| 15 | Markdown | 选项 B（自研基于 commonmark-java，分阶段） | 完全可控，流式更新原生支持 |
| 16 | 主题 | Material3 ColorScheme + 角色品牌色衍生 | 官方方案，生态最广 |
| 17 | 动画 | 纯 Compose Animation API | 现有动画不复杂，无需 Lottie |
| 18 | 测试 | 选项 B（单元测试核心逻辑层，UI 手测） | 核心逻辑有保障，工作量可控 |

---

## 2. 架构总览

```
┌─ YunoSeek Compose（纯 Kotlin 工程，无 Expo/RN）──────────────────┐
│                                                                   │
│  ┌─ UI 层（Compose）──────────────────────────────────────────┐ │
│  │  MainActivity（单 Activity）                                │ │
│  │    ├─ NavHost（Jetpack Navigation Compose）                 │ │
│  │    │   ├─ 聊天主页（ConversationList + ConversationView）  │ │
│  │    │   ├─ 设置页（Settings）                                │ │
│  │    │   ├─ 归档页（Archive）                                 │ │
│  │    │   ├─ 引继码页（Handoff）                               │ │
│  │    │   ├─ 放送日程页（Schedule）                            │ │
│  │    │   ├─ 关于页（About）                                   │ │
│  │    │   └─ 许可页（Licenses，aboutlibraries 自动生成）       │ │
│  │    ├─ AppSplash（Compose Animation）                        │ │
│  │    ├─ UpdateDialog + ApkDownloadOverlay                     │ │
│  │    └─ 主题：Material3 ColorScheme + 5 角色品牌色衍生        │ │
│  └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│  ┌─ 液态玻璃层──────────────────────────────────────────────────┐ │
│  │  haze 1.7.2：顶栏/FAB/简单面板（平面 blur + tint）          │ │
│  │  自研 AGSL RuntimeShader（API 33+）：sidebar/composer 折射   │ │
│  │  降级（API 29-32）：haze 平面模糊                            │ │
│  └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│  ┌─ 渲染层──────────────────────────────────────────────────────┐ │
│  │  MarkdownRenderer（自研，基于 commonmark-java）             │ │
│  │    ├─ AST → Compose 组件映射                                │ │
│  │    ├─ 流式增量更新（AST diff + 局部 recompose）             │ │
│  │    ├─ 代码高亮：prism4j（30 主流语言）                      │ │
│  │    └─ 数学公式：嵌入小 WebView（仅 $...$/$$...$$ 时触发）   │ │
│  └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│  ┌─ 业务逻辑层──────────────────────────────────────────────────┐ │
│  │  Repository 模式（ConversationRepository / SettingsRepository）│ │
│  │  i18n（Kotlin Map + t() 引擎，158 词条 × 4 语言）           │ │
│  │  Theme（Material3 ColorScheme 衍生）                        │ │
│  │  Profiles（5 角色数据，data class）                         │ │
│  └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│  ┌─ 数据层──────────────────────────────────────────────────────┐ │
│  │  Room：ConversationEntity / MessageEntity / AttachmentEntity │ │
│  │  DataStore：设置（themeMode / locale / reasoning / 等）     │ │
│  │  引继码 JSON 互转（handoffPull/Push 格式兼容）              │ │
│  └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│  ┌─ 网络层──────────────────────────────────────────────────────┐ │
│  │  Retrofit：常规 API（config/summarize/handoff/anime-schedule）│ │
│  │  OkHttp SSE：chatStream（delta/think/yuno-search 解析）     │ │
│  │  kotlinx.serialization：DTO + JSON                          │ │
│  │  APK 自更新：OkHttp 下载 + FileProvider + Intent            │ │
│  └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│  ┌─ 工程结构────────────────────────────────────────────────────┐ │
│  │  feature/compose-rewrite 分支（不动 main）                  │ │
│  │  applicationId: asia.ownbangdream.yunoseek（保持）          │ │
│  │  minSdk=29 / targetSdk=35 / compileSdk=35                   │ │
│  │  libs.versions.toml 显式锁定依赖版本                        │ │
│  └──────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────────┘
```

**核心原则**：
1. 单 Activity + Jetpack Navigation Compose
2. 分层清晰：UI / 玻璃 / 渲染 / 业务 / 数据 / 网络
3. Room 替代 AsyncStorage（无分块限制），DataStore 存设置
4. AGSL 折射是核心价值，haze 负责简单面板
5. Markdown 自研基于 commonmark-java，公式 WebView 兜底

---

## 3. 模块结构与依赖

```
YunoSeekAPP/                          # feature/compose-rewrite 分支
├── app/
│   ├── build.gradle.kts             # Compose + KSP + Serialization 插件
│   └── src/main/
│       ├── kotlin/asia/ownbangdream/yunoseek/
│       │   ├── YunoSeekApp.kt       # Application，初始化 Room/DataStore/i18n
│       │   ├── MainActivity.kt      # 单 Activity，setContent + NavHost
│       │   ├── ui/
│       │   │   ├── theme/           # Material3 ColorScheme + 5 角色品牌色
│       │   │   ├── components/      # 通用 Composable（GlassPanel/Icon/Dialog）
│       │   │   ├── glass/           # haze + AGSL 折射封装
│       │   │   ├── markdown/        # MarkdownRenderer（commonmark-java → Compose）
│       │   │   ├── splash/          # AppSplash（Compose Animation）
│       │   │   ├── update/          # UpdateDialog + ApkDownloadOverlay
│       │   │   └── screens/
│       │   │       ├── chat/        # 聊天主页 + ConversationView + Composer
│       │   │       ├── settings/    # 设置页
│       │   │       ├── archive/     # 归档页
│       │   │       ├── handoff/     # 引继码页
│       │   │       ├── schedule/    # 放送日程
│       │   │       ├── about/       # 关于页
│       │   │       ├── licenses/    # 许可页（aboutlibraries）
│       │   │       └── migration/   # 首启引继码迁移引导
│       │   ├── data/
│       │   │   ├── db/              # Room（Entity/DAO/Database/Converter）
│       │   │   ├── datastore/       # DataStore（Settings）
│       │   │   ├── repository/      # Repository 模式
│       │   │   └── handoff/         # 引继码 JSON 互转
│       │   ├── domain/
│       │   │   ├── model/           # Conversation/Message/Attachment data class
│       │   │   ├── i18n/            # Kotlin Map + t() 引擎
│       │   │   ├── profile/         # 5 角色 data class
│       │   │   └── theme/           # ThemeResolver（品牌色衍生 ColorScheme）
│       │   ├── network/
│       │   │   ├── api/             # Retrofit interface
│       │   │   ├── sse/             # OkHttp SSE 解析器
│       │   │   ├── dto/             # @Serializable DTO
│       │   │   └── apk/             # APK 下载 + 安装
│       │   └── util/                # 工具类
│       ├── res/
│       │   ├── values/              # strings.xml（仅应用名等系统级）
│       │   ├── drawable/            # 启动图标 + splash 背景
│       │   └── xml/file_paths.xml   # FileProvider（保留 authority 命名）
│       └── AndroidManifest.xml      # 单 Activity + FileProvider + 权限
├── gradle/
│   └── libs.versions.toml           # 显式锁定所有依赖版本
├── build.gradle.kts                 # 项目级，AGP + Kotlin + KSP
├── settings.gradle.kts              # pluginManagement + dependencyResolution
└── gradle.properties                # 新架构关闭（无 RN/Fabric/Hermes）
```

### 依赖清单（libs.versions.toml）

| 分类 | 依赖 | 版本 | 用途 |
|---|---|---|---|
| Kotlin | org.jetbrains.kotlin | 2.3.21 | lyricon 同款 |
| AGP | com.android.tools.build:gradle | 9.1.1 | lyricon 同款 |
| Compose BOM | androidx.compose:compose-bom | 2026.05.00 | lyricon 同款 |
| Material3 | androidx.compose.material3 | 1.5.0-alpha19 | lyricon 同款 |
| Navigation | androidx.navigation:navigation-compose | 2.8.x | 单 Activity 路由 |
| Activity | androidx.activity:activity-compose | 1.13.0 | lyricon 同款 |
| Lifecycle | androidx.lifecycle:lifecycle-* | 2.10.0 | lyricon 同款 |
| Room | androidx.room | 2.6.x | 数据库 |
| DataStore | androidx.datastore | 1.1.x | 设置持久化 |
| Retrofit | com.squareup.retrofit2 | 2.11.x | HTTP 客户端 |
| OkHttp | com.squareup.okhttp3 | 4.12.x | SSE + APK 下载 |
| kotlinx.serialization | org.jetbrains.kotlinx | 1.11.0 | lyricon 同款 |
| haze | dev.chrisbanes.haze:haze | 1.7.2 | 平面毛玻璃 |
| commonmark | org.commonmark | 0.22.x | Markdown 解析 |
| prism4j | com.squareup:prism4j | 2.0.0 | 代码高亮 |
| aboutlibraries | com.mikepenz:aboutlibraries | 14.2.0 | lyricon 同款 |
| coil | io.coil-kt:coil-compose | 2.7.x | 图片加载 |
| Hilt | com.google.dagger:hilt-android | 2.5x | 依赖注入 |
| Hilt Navigation | androidx.hilt:hilt-navigation-compose | 1.2.x | ViewModel 注入 |

**与 lyricon 的差异**：
- 不用 Miuix（用 Material3）
- 不用 Lottie（用 Compose Animation）
- 新增 Room / Retrofit / commonmark / prism4j / Navigation Compose
- 不用 lyricon 的 Xposed / lyric / opencc 模块

---

## 4. 液态玻璃实现细节

### 4.1 haze 与 AGSL 分工

- **haze 1.7.2（简单面板，平面毛玻璃）**：TopBar / FAB / UpdateDialog / ProfileModal
- **自研 AGSL RuntimeShader（API 33+，边缘折射透镜）**：Sidebar / Composer / MessageItem hover（可选）
- **降级（API 29-32，haze 接管）**：Sidebar/Composer → haze blur + brand tint，无折射透镜，仅平面模糊

### 4.2 AGSL Shader 设计

参考 lyricon `BgEffectPainter.kt` 的 `OS3_BG_FRAG` 模式，自研折射 shader 包含：

1. **边缘渐变遮罩**：中心透明，边缘强（`smoothstep(0.3, 0.5, dist)`）
2. **UV 偏移**（折射位移）：方向性畸变，`distortion * edgeMask * radius`
3. **色差**（chromatic aberration）：R/B 通道分离偏移，强化透镜感
4. **重力高光**（方向性 specular）：`pow(dot(dir, lightDir), 32.0)`
5. **主题色 tint**：`mix(color, tint, tint.a * edgeMask * 0.3)`

### 4.3 Compose 集成

- `Modifier.liquidGlass(distortion, tint, enabled)` 封装
- `isRuntimeShaderSupported()` 运行时判断 `Build.VERSION.SDK_INT >= 33`
- 降级时走 `hazeSource(style = HazeStyle.BLUR40.withTint(...))`

### 4.4 性能模式三态（复用现有 performanceMode）

- `glass`：AGSL 折射 + haze tint（全开）
- `lite`：仅 haze blur（关闭折射，性能优先）
- `auto`：根据设备性能动态切换（电量/温度/帧率）

### 4.5 视觉层次

- Layer 0：背景（壁纸/纯色/角色立绘）
- Layer 1：消息列表（LazyColumn）
- Layer 2：Sidebar（liquidGlass，overlay）
- Layer 3：Composer（liquidGlass，bottom）
- Layer 4：TopBar（haze，顶部）
- Layer 5：FAB / Dialog（haze，浮层）

---

## 5. 数据层

### 5.1 Room 表结构

**ConversationEntity**（`conversations` 表）
- `id: String`（PK，UUID）
- `title: String`
- `profileKey: String`（miyako/yuno/ritsu/arale/nonoka）
- `createdAt: Instant`
- `updatedAt: Instant`
- `pinned: Boolean`
- `archivedAt: Instant?`（null=未归档）
- `lastMessagePreview: String?`
- `tokenCount: Long`

**MessageEntity**（`messages` 表，外键 → conversations.id，CASCADE）
- `id: String`（PK，UUID）
- `conversationId: String`
- `role: MessageRole`（USER/ASSISTANT/SYSTEM）
- `content: String`（Markdown 原文）
- `reasoning: String?`（`<think>` 内容）
- `createdAt: Instant`
- `isStreaming: Boolean`
- `searchResults: String?`（yuno-search JSON）

**AttachmentEntity**（`attachments` 表，外键 → messages.id，CASCADE）
- `id: String`（PK）
- `messageId: String`
- `type: AttachmentType`（IMAGE/FILE）
- `base64String: String`
- `fileName: String?`
- `mimeType: String`
- `sizeBytes: Long`

### 5.2 DAO 查询

- `ConversationDao`：`observeActive()` / `observeArchived()` / `search(query)` / `setPinned` / `setArchived`
- `MessageDao`：`observeByConversation(cid)` / `updateStreaming` / `upsert` / `delete`
- `AttachmentDao`：`observeByMessage(mid)` / `insert` / `deleteByMessage`

### 5.3 DataStore（设置）

- `themeMode: ThemeMode`（SYSTEM/LIGHT/DARK）
- `locale: Locale`（ZH_CN/ZH_HK/ZH_TW/JA_JP）
- `currentProfileKey: String`（5 角色）
- `reasoningEnabled: Boolean`
- `webSearchEnabled: Boolean`
- `reasoningEffort: String`（low/medium/high）
- `performanceMode: PerformanceMode`（GLASS/LITE/AUTO）
- `handoffToken: String?`
- `announcementSeen: String?`
- `firstLaunch: Boolean`（首启标记，引导引继码迁移）

### 5.4 引继码 JSON 互转

- `HandoffPayload` / `HandoffConversation` / `HandoffMessage` / `HandoffAttachment`（@Serializable）
- `HandoffConverter.toPayload(conversations)`：Room Entity → HandoffPayload（推送）
- `HandoffConverter.toEntities(payload)`：HandoffPayload → Room Entity（拉取）
- 格式与现有服务端 handoff API 兼容

---

## 6. 网络层与 SSE

### 6.1 Retrofit API

- `GET /api/config`：ServerConfigDto
- `GET /api/model-health`：ModelHealthDto（8s 超时）
- `POST /api/chat/stream`：ResponseBody（交给 SSE 解析器）
- `POST /api/summarize`：SummarizeResponseDto
- `GET /api/handoff/{token}`：HandoffPayloadDto
- `POST /api/handoff`：HandoffCreateResponseDto
- `POST /api/handoff/{token}/push`：Unit
- `GET /api/anime-schedule`：AnimeScheduleDto
- `GET /api/apk/check?versionCode=`：ApkUpdateDto
- `GET /api/announcement`：AnnouncementDto

### 6.2 SSE 解析器（核心）

**三大职责**：
1. SSE 协议解析（`data:` / `event:` / 空行分隔）
2. OpenAI 兼容 JSON delta 提取
3. `<think>` 跨 chunk 状态机（reasoning_content）

**事件类型**：
- `SseEvent.Delta(content)`：正式回复增量
- `SseEvent.ReasoningDelta(content)`：推理增量
- `SseEvent.SearchResults(results)`：yuno-search 事件
- `SseEvent.Error(message)`：解析错误
- `SseEvent.Done`：`[DONE]` 终止

**`<think>` 状态机**：
- 检测 `<think>` 进入 reasoning 模式
- 检测 `</think>` 退出，之后的内容为正式回复
- 跨 chunk 缓冲不完整标签（如 delta=`"<thi"` + delta=`"nk>abc"`）

### 6.3 超时配置

- 常规客户端：connect 10s / read 30s（SSE 流式）/ write 15s
- 短超时客户端：connect 5s / read 8s（refreshModelHealth）/ write 5s

### 6.4 APK 自更新

- OkHttp 下载 APK 到 `externalCacheDir/yunoseek-update.apk`
- `FileProvider.getUriForFile(authority = "${packageName}.apk.fileprovider")`（保留原 authority）
- `Intent.ACTION_VIEW` + `FLAG_GRANT_READ_URI_PERMISSION` 调起安装器
- 服务端 `/api/apk/check` API 零改动

### 6.5 错误本地化（friendlyError）

- 401 → "未授权：请检查 API Key"
- 429 → "请求过于频繁，请稍后重试"
- 500/502/503 → "服务器异常，请稍后重试"
- 其他 → "请求失败（$code）"

---

## 7. Markdown 渲染器

### 7.1 架构分层

1. **预处理**：公式占位替换（`$...$` → `{{MATH:hash}}`）+ commonmark-java 解析 → AST
2. **AST → Compose 映射**：Block（Document/Paragraph/Heading/List/Quote/Code/FencedCode/Table）+ Inline（Text/Emphasis/Strong/Link/Image/Code/Break）+ 自定义（MathInline/MathBlock）
3. **渲染**：普通 Markdown 纯 Compose / 代码高亮 prism4j / 数学公式嵌入小 WebView
4. **流式增量更新**：节流 + 增量解析（仅最后一个 block）+ key 化局部 recompose

### 7.2 代码高亮（prism4j）

- 注册 30 主流语言：kotlin, java, python, javascript, typescript, go, rust, c, cpp, csharp, swift, ruby, php, sql, json, yaml, xml, html, css, bash, shell, dart, scala, r, matlab, perl, lua, haskell, elixir, julia, vim
- `Prism4jHighlighter.highlight(code, language)` 返回 `AnnotatedString`
- 主题色映射：keyword/string/comment/function/number 等

### 7.3 数学公式（嵌入 WebView）

- `MathWebView(latex, inline)` Composable
- KaTeX CDN 加载（`cdn.jsdelivr.net/npm/katex@0.16.11`）
- 离线兜底：bundling 本地 katex 资源到 `assets/katex/`（约 1.2MB）
- WebView 与 LazyColumn 滚动同步：每个 MathWebView 高度固定（预渲染测量）

### 7.4 流式增量更新

- **节流**：SSE delta 频率高时（100ms 内多次），合并为一次解析
- **增量解析**：只重解析最后一个 block（大部分 delta 追加到当前段落）
- **key 化**：Compose 的 `key` 让未变化的 block 不 recompose

### 7.5 实现阶段

| 阶段 | 范围 | 验收标准 |
|---|---|---|
| 1 | 基础 Markdown（标题/段落/列表/引用/链接/代码块无高亮）+ 流式更新 | 纯文本聊天可用，无格式丢失 |
| 2 | prism4j 代码高亮（30 语言） | 代码块语法高亮正确 |
| 3 | 数学公式（嵌入 WebView） | `$E=mc^2$` 和 `$$\int_0^1 x dx$$` 渲染正确 |
| 4 | 表格 + 图片 + HTML 净化 | GFM 完整支持 |

---

## 8. i18n 与主题

### 8.1 i18n 引擎

- `I18n` 单例：`currentLocale` + `listeners`
- `I18n.setLocale(locale)`：切换语言，触发 listener
- `I18n.t(key, params)`：翻译 + 插值（`{v}` → params["v"]），缺失 key 回退到 ZH_CN
- `@Composable fun t(key, params)`：观察 locale 变化，自动 recompose
- `Translations` Map：158 词条 × 4 语言（ZH_CN/ZH_HK/ZH_TW/JA_JP）

### 8.2 主题系统

- `ThemeResolver.resolve(themeMode, profileKey, systemDark)` 返回 `ColorScheme`
- 角色品牌色 → HSL 衍生完整 ColorScheme（primary/secondary/tertiary/surface/background）
- light/dark 双模式 + 跟随系统
- `YunoSeekTheme(settings, systemDark)` Composable 应用 MaterialTheme

### 8.3 角色档案

- 5 角色：miyako / yuno / ritsu / arale / nonoka
- `Profile` data class：key / displayName / bio / themeColor / avatarRes / characterImageRes / themeColorRgb
- 品牌色：miyako=#6B73B8, yuno=#E91E63, ritsu=#4CAF50 等

### 8.4 动画时序参数

- `AnimationSpecs.Fast` = `tween(320ms, FastOutSlowInEasing)`
- `AnimationSpecs.Normal` = `tween(480ms, FastOutSlowInEasing)`
- `AnimationSpecs.Slow` = `tween(640ms, FastOutSlowInEasing)`
- `flyAndBlurDelay(index)` = `(index * 40).coerceAtMost(240)`
- `Breathing` = `infiniteRepeatable(tween(1500ms), RepeatMode.Reverse)`

---

## 9. UI 页面与动画

### 9.1 导航结构

单 Activity + `NavHost`，路由：`migration` / `chat` / `settings` / `archive` / `handoff` / `schedule` / `about` / `licenses`
- 首启 `firstLaunch=true` → startDestination="migration"
- 否则 startDestination="chat"

### 9.2 聊天主页

- `ModalNavigationDrawer`（侧栏 = `ConversationSidebar` + `liquidGlass`）
- `Box` 内层叠：BackgroundLayer / ConversationList / TopBar（haze）/ Composer（liquidGlass）

### 9.3 AppSplash

- Compose Animation 编排，时序与现有 RN 版本一致：
  - Logo 缩放入场（480ms easeOut）
  - 立绘淡入上移（delay 200, 480ms）
  - 文字区淡入上移（delay 600, 480ms）
  - 版本号淡入（delay 1000, 480ms）
  - 整体淡出（delay 1800, 640ms）
- 呼吸光斑（infiniteRepeatable, 1500ms）

### 9.4 消息 flyAndBlur 入场

- `AnimatedVisibility` + 错落 delay（`flyAndBlurDelay(index)`）
- blur radius 从 20→0，translateY 从 24→0，opacity 从 0→1
- 时序 480ms（`AnimationSpecs.Normal`）

### 9.5 设置页

- `LazyColumn` + `SettingsItem` / `SwitchSettingsItem`
- 点击切换（不用菜单）：`vm.cycleThemeMode()` / `vm.cycleLocale()` / `vm.cyclePerformanceMode()`
- 设置项：主题模式 / 语言 / 深度思考 / 联网搜索 / 性能模式 / 自定义 API / 引继码 / 检查更新 / 番剧放送日程 / 关于

### 9.6 其他页面

- `ArchiveScreen`：搜索框 + 时间分组列表 + 恢复/删除
- `HandoffScreen`：token 显示 + 二维码 + 操作按钮
- `ScheduleScreen`：番剧放送日程（按周几分组）
- `AboutScreen`：应用名 + 版本号 + 开发者信息
- `LicensesScreen`：`LibrariesContainer`（aboutlibraries 自动生成）

### 9.7 数据迁移引导页（首启）

- 步骤 1：欢迎 + 说明
- 步骤 2：引导打开旧版生成引继码
- 步骤 3：输入引继码 → `vm.pullHandoff(token)` → `setFirstLaunch(false)` → 导航到 chat

---

## 10. 测试策略

### 10.1 必测范围（核心逻辑层）

- **SseParser**：协议解析 / delta 提取 / `<think>` 状态机 / yuno-search / `[DONE]` / 残缺 buffer
- **MarkdownParser**：基础语法 / 公式占位 / GFM 表格 / HTML 净化
- **I18n**：t(key) / 插值 / 缺失 key 回退 / 语言切换 listener
- **HandoffConverter**：Entity ↔ Payload / 附件 base64 剥离 / 空数据边界
- **ThemeResolver**：5 角色品牌色衍生 / light/dark 切换 / system 跟随
- **ConversationRepository**：CRUD / 外键 CASCADE / Flow 响应式 / 搜索/归档/置顶

### 10.2 不测范围（手测验证）

- Compose UI（视觉效果）
- AGSL shader（折射/高光）
- 网络请求（集成测试）
- APK 下载/安装（设备测试）
- Room 实际数据库（迁移测试）

### 10.3 测试基础设施

- JUnit Jupiter 5 + AssertJ
- `kotlinx-coroutines-test`（runTest）
- `room-testing`（inMemoryDatabaseBuilder）
- `mockwebserver`（SSE 流式测试）

---

## 11. 实施阶段计划

### Phase 5.1：工程脚手架（基础设施）
- 创建 `feature/compose-rewrite` 分支
- 初始化纯 Kotlin Gradle 工程（参考 lyricon 的 Gradle 配置，不直接套用）
- 配置 `build.gradle.kts` + `libs.versions.toml`
- 配置 `signingConfig`（生成 release.keystore）
- `AndroidManifest.xml`（单 Activity + FileProvider + 权限）
- 复用 `applicationId: asia.ownbangdream.yunoseek`
- 配置 Hilt DI（ViewModel 注入 Repository）
- **验收**：`./gradlew assembleRelease` 成功生成空 APK

### Phase 5.2：数据层 + 网络层
- Room（Entity/DAO/Database/Converter）
- DataStore（SettingsRepository）
- Retrofit + OkHttp SSE
- HandoffConverter（引继码 JSON 互转）
- i18n（158 词条 × 4 语言）
- ThemeResolver（5 角色品牌色衍生）
- Profiles（5 角色 data class）
- 单元测试（SSE/i18n/HandoffConverter/ThemeResolver/Repository）
- **验收**：所有单元测试通过

### Phase 5.3：简单页面（about → licenses → schedule）
- about（关于页）
- licenses（aboutlibraries 自动生成）
- schedule（番剧放送日程）
- Jetpack Navigation Compose 路由
- AppSplash（Compose Animation）
- **验收**：3 个页面可导航，splash 动画正确

### Phase 5.4：中等页面（archive → handoff → settings）
- archive（归档页：时间分组/搜索/批量删除/置顶/恢复）
- handoff（引继码同步）
- settings（主题/语言/深度思考/联网/自定义API/引继码/更新/性能模式）
- MigrationScreen（首启引导引继码迁移）
- UpdateDialog + ApkDownloadOverlay
- APK 自更新（OkHttp 下载 + FileProvider + Intent）
- **验收**：3 个页面功能完整，APK 自更新可用

### Phase 5.5：聊天主页基础（无 Markdown）
- ChatScreen（ModalNavigationDrawer + ConversationList + Composer）
- ConversationSidebar（侧栏：搜索/时间分组/预测返回）
- ConversationList（LazyColumn + 消息展示）
- Composer（切换 pill/图片预览/附件面板）
- SSE chatStream 集成（delta → 状态更新 → UI）
- flyAndBlur 入场动画
- **验收**：纯文本聊天可用，SSE 流式正确

### Phase 5.6：Markdown 渲染（分阶段）
- 阶段 1：基础 Markdown（标题/段落/列表/引用/链接/代码块无高亮）
- 阶段 2：prism4j 代码高亮（30 语言）
- 阶段 3：数学公式（嵌入 WebView）
- 阶段 4：表格 + 图片 + HTML 净化
- 流式增量更新（节流 + 增量解析 + key 化）
- 单元测试（MarkdownParser）
- **验收**：GFM 完整支持，流式渲染无闪烁

### Phase 5.7：液态玻璃（AGSL + haze）
- haze 集成（TopBar/FAB/Dialog）
- AGSL RuntimeShader（折射 + 色差 + 重力高光）
- `liquidGlass` Modifier 封装
- Sidebar / Composer 折射
- 降级路径（API 29-32 → haze 平面模糊）
- performanceMode 三态（glass/lite/auto）
- **验收**：API 33+ 折射效果正确，API 29-32 降级正确

### Phase 5.8：打磨与发布
- 公告横幅（AnnouncementBanner + HtmlRenderer）
- ProfileModal（角色切换）
- HamburgerIcon 动画
- 全页面手测
- 旧版签名迁移版本发布（在 main 分支发，用新 release.keystore 签名，作为过渡版本）
- 新版本发布（feature/compose-rewrite 分支，新 release.keystore）
- **验收**：全功能可用，用户可从过渡版本升级到新版

---

## 12. 验收标准

| 验收项 | 标准 |
|---|---|
| 功能完整性 | 全部 9 页面 + 12 组件功能对齐现有版本 |
| 视觉效果 | AGSL 折射 + 重力高光在 API 33+ 生效，sidebar/composer 折射可见 |
| 性能 | 长对话（100+ 消息）滚动 60fps，流式渲染无闪烁 |
| 兼容性 | API 29-32 降级到 haze 平面模糊，无崩溃 |
| 数据迁移 | 引继码迁移路径可用，用户可从旧版恢复数据 |
| 签名 | release.keystore 签名，旧版过渡版本可升级 |
| 测试 | 所有单元测试通过（SSE/i18n/Markdown/HandoffConverter/ThemeResolver/Repository） |

---

## 13. 风险与缓解

| 风险 | 影响 | 缓解 |
|---|---|---|
| AGSL shader 调试难 | Phase 5.7 延期 | 参考 lyricon `BgEffectPainter.kt`，先实现基础折射再叠高光 |
| 公式 WebView 与 LazyColumn 滚动同步 | 滚动抖动 | 预渲染测量高度，固定 MathWebView 高度 |
| 流式增量更新性能 | 长回复卡顿 | 节流（100ms 合并）+ 增量解析（仅最后一个 block）+ key 化 |
| 旧版签名迁移失败 | 用户无法升级 | 过渡版本用 debug.keystore + 新 keystore 双签名验证 |
| Room 迁移失败 | 数据丢失 | 引继码通道作为兜底，用户可手动恢复 |

---

## 14. 不在范围内

- iOS 支持（仅 Android）
- Web 版本（Web Shell 在 main 分支继续维护）
- 桌面端（仅移动端）
- 后端 API 改动（服务端零改动）
- 番剧放送数据源改动（复用现有 API）
