# Compose 身份、用量与公告体验设计

## 背景

本轮工作承接 `YunoSeekAPP` 的 Compose 重写。目标是把原主应用中与用户身份相关的引继码体验补齐，并整理侧栏、设置页和公告胶囊的职责。服务端工程位于 `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`；当前服务端已经提供引继码、公告和全站模型用量接口，但没有独立的 IP 归属接口。原网页实现的 IP 查询位于备份 `public/app.js`，使用 `https://api.ip.sb/geoip`，并在前端完成大陆省市、香港、澳门、台湾和 ISP 映射。本设计将该映射移植到 Compose 的本地纯函数中。

## 已确认的范围

### 必须实现

1. 一个引继码代表一个用户；当前引继码对应的本地 Token 累计量可以在引继码卡片中查看。
2. 首次进入应用自动尝试创建/取得引继码；网络失败不能阻塞进入聊天。引继码页保留输入其他设备引继码并恢复的能力。
3. 点击聊天侧栏底部角色行，直接打开引继码摘要卡；卡片可以进入完整引继码管理页。
4. 引继码摘要和管理页展示 IP、国家/地区、省市和 ISP 归属；复用原网页的大陆地区与港澳台映射。查询失败时保留代码和本地用量，并显示不可用状态。
5. 移除“知识库”的入口和页面，不移除会话归档：聊天列表中的归档操作和 Compose 的已归档会话页继续保留。已归档会话在设置中的文案改为明确的“已归档会话”，不再称作知识库。
6. 应用回到前台时立即刷新公告；聊天页前台期间按固定短周期轮询，保证服务端发布后可以在一个轮询周期内收到更新。公告胶囊与顶部栏使用同一套 blur/liquid-glass 背景、边框、圆角和降级策略。
7. 设置页增加全站累计 Token 信息卡，使用 Material 3 类型层级中的 Display 样式呈现大数字，Title/Label 样式呈现说明和更新时间；聊天侧栏不再承载全站用量。

### 非目标

- 不修改 `deepseek-chat-local` 的数据结构或引继码协议；当前协议已经足以支持本轮功能。
- 不把 IP 地址写入服务端引继码快照；IP 归属是当前设备的诊断信息，仅做本地缓存。
- 不把本地 Token 用量伪装成服务端全站用量。两者分别表示“当前引继码在此设备上的累计用量”和“服务端所有用户的累计用量”。
- 不删除会话归档功能，不删除 `ArchiveScreen`（该页面承载的是已归档会话，而不是原网页知识库）。

## 当前实现证据

- `MainActivity.kt` 目前以 `Settings.firstLaunch` 把首次进入导向 Migration；自动创建引继码需要改为后台 bootstrap，并允许直接进入聊天。
- `HandoffViewModel.kt` 目前只有创建、push、pull，没有手动输入、用量或 IP 状态。
- `ConversationSidebar.kt` 的 FunctionBar 仍有 `archiveShort` 知识库入口和全站用量胶囊，底部角色行只有设置按钮。
- `SettingsScreen.kt` 当前把 `archive`/`archiveDesc` 展示为“归档知识库”，需要改为已归档会话文案。
- `ChatViewModel.kt` 的 `tokenUsage` 来自 `/api/model-health`，它属于服务端全站用量；聊天流还没有把 SSE usage 累加到本地。
- `SseParser.kt` 已支持普通 delta、reasoning delta、搜索事件和 `[DONE]`，需要新增独立的 `Usage` 事件，避免 usage-only SSE 帧因没有 `choices` 被丢弃。
- `ChatScreen.kt` 已有前台公告刷新循环和顶部栏玻璃实现；公告只需接入相同视觉参数并保持单一前台刷新循环。
- `deepseek-chat-local/.backup-pre-museum-embed/public/app.js` 的 IP 实现调用 `https://api.ip.sb/geoip`，字段为 `ip/country/region/city/organization`，并包含大陆省市、港澳台和 ISP 关键词映射。

## 方案

### 1. 引继码与本地 Token 用量

新增 `TokenUsageRepository`，使用 DataStore 保存一个按引继码分桶的 JSON 对象。每个桶至少包含：

```text
token -> { totalTokens: Long, updatedAt: Long }
```

当前引继码变化时读取新桶；如果新设备没有本地桶则从 0 开始。自动创建第一个引继码时先写入 Settings，再由聊天流更新对应桶。对于同一设备上的代码切换，不把旧代码的本地数值复制到新代码，避免把两个用户混算；push/pull 的会话快照也不带本地统计。

SSE 解析新增 `SseEvent.Usage(totalTokens: Long)`。解析 `usage`、`usageMetadata` 及其 `total_tokens`/`totalTokens`/`totalTokenCount`，若没有总量则把 `prompt_tokens + completion_tokens`、`input_tokens + output_tokens` 等组合成总量。`ChatViewModel` 每次成功完成一条回复只累加一次：优先使用流中的 provider usage；没有 provider usage 时，用请求历史、推理文本和回复文本做保守估算。错误、中断和重试不会重复计数。

### 2. 自动取得与手动恢复

在应用启动的现有设置收集流程中增加轻量的 `HandoffBootstrap`：

- 已有 token：不请求创建，直接允许聊天；
- 没有 token：后台调用 `/api/handoff/create`，成功后同时写入 `SettingsRepository` 和聊天仓库；
- 失败：记录状态但不改变聊天起始路由，用户可以从侧栏角色行进入管理页重试。

完整引继码页增加代码输入框和“恢复”按钮，恢复时以输入代码调用 `pullHandoff`，成功后保存该代码并刷新本地会话。当前代码存在时仍显示 QR、复制/管理、push 和 pull；输入框是跨设备恢复的明确入口。

侧栏角色行点击打开 `HandoffSummaryDialog`，内容顺序为角色名、引继码、当前设备本地 Token 用量、IP 归属和“管理引继码”操作。摘要加载 IP 时不阻塞代码或用量；管理按钮导航到完整 Handoff 页面。

### 3. IP 归属

新增 `IpInfoMapper` 纯 Kotlin 逻辑，输入 `IpInfoDto`，输出 `IpAttribution`：

- `Hong Kong` → `中国香港`；`Macau/Macao` → `中国澳门`；`Taiwan` → `中国台湾`；
- `China` → 原网页的省名/城市名/ISP 映射，省市去重；
- 其他国家/地区 → 国家、region、city 和本地化 ISP；
- ISP 关键词按原网页映射中国移动、中国电信、中国联通、中国铁通、CERNET、CNNIC、阿里、腾讯、华为、百度、字节、京东云等，未命中则保留原组织名。

通过单独的 `IpInfoApi` Retrofit 客户端请求 `https://api.ip.sb/geoip`，不污染主服务端 API。缓存最近一次成功结果与时间，手动刷新/进入引继码 UI 时尝试更新；异常只影响 IP 区域，不能隐藏引继码和本地 Token 用量。

### 4. 入口与归档边界

- 删除 `ConversationSidebar.FunctionBar` 的知识库图标/文字/回调。
- 保留每条会话菜单的“归档”动作和 `ArchiveScreen`，将设置页入口改为“已归档会话”。
- 清理 Compose 界面中将会话归档误写为“知识库”的文案；仅保留真正知识库内容所需的模型/字段，若该页面已经不在 Compose 路由中则不新增替代页面。
- 侧栏底部角色行整体可点击打开摘要卡，设置图标仍保持独立点击目标。

### 5. 公告与玻璃胶囊

聊天页保持一个由 `repeatOnLifecycle(RESUMED)` 管理的刷新循环：进入前台先立即请求，随后每 30 秒请求一次；离开聊天页/后台时自动取消。公告 ViewModel 继续负责 mutex、去重、已读和关闭状态，避免重复请求覆盖本地状态。

把顶部栏的 capsule 参数复用到 `AnnouncementBanner`：API 传入同一个 `Backdrop`、`agslEnabled` 和 `backdropEnabled`，使用相同的 `LiquidGlassConfig`、半透明 surface、边框和 `RoundedCornerShape(23.dp)`。AGS​​L 可用时使用 `liquidGlass`，开关关闭/API 较低/主题切换窗口使用 `blurGlass` 或纯色 fallback。公告胶囊只调整视觉容器，不改变点击、关闭、详情历史和未读圆点行为。

### 6. 设置页全站 Token 信息卡

把 `/api/model-health` 的读取收拢到可复用的 `ModelUsageRepository`（或现有模型健康仓库的同一状态源）。设置页在 RESUMED 时立即刷新并按较长周期轮询，另提供手动刷新；请求失败显示上次成功值和“暂不可用”状态，而不是把 0 当作有效值。

信息卡内容：

- 标题：全站累计调用 Token；
- 主数字：`MaterialTheme.typography.displaySmall`（必要时按屏幕宽度降到 `headlineLarge`），使用本地化千分位格式；
- 辅助信息：数据更新时间和连接状态，使用 `titleSmall`/`labelMedium`；
- 右侧：刷新按钮和语义化描述。

排版遵循 Material 3 的 Typography type scale，不自定义夸张字号。参考：[Material 3 Typography type scale tokens](https://m3.material.io/styles/typography/type-scale-tokens)。

## 状态与错误策略

| 区域 | 初始/加载 | 成功 | 失败 |
| --- | --- | --- | --- |
| 引继码 | “正在获取”或无代码 | 显示代码、QR、管理动作 | 保持聊天可用，显示重试入口 |
| 本地 Token | 0 或读取中 | 显示当前代码桶的累计值 | DataStore 解析失败时回退 0，不影响会话 |
| IP 归属 | 查询中 | 显示 IP 与映射位置 | 显示“暂不可用”，不清空缓存的上一次值 |
| 公告 | 当前缓存 | 前台立即/30 秒内更新 | 保留旧公告，不打断聊天 |
| 全站 Token | 读取中 | 显示服务器值和时间 | 保留上次成功值并标记不可用；无历史则显示 `—` |

## 测试与验收

### 单元测试

- `SseParserTest`：usage-only 帧、总量字段、输入/输出字段、usage 与 delta 同帧、无 choices 时仍产生 Usage。
- `IpInfoMapperTest`：大陆省市去重、香港/澳门/台湾映射、未命中国家和 ISP 保留。
- `TokenUsageRepositoryTest` 或无 Android 依赖的 usage bucket codec 测试：按 token 分桶、累加、切换代码不串桶、坏 JSON 回退。
- `TokenUsageFormatterTest`：千分位、零、超大值和无数据展示。

### 集成/人工验收

1. 新安装或清除 DataStore 后进入应用，网络可用时自动出现引继码；断网仍能进入聊天并可在管理页重试。
2. 点击侧栏角色行出现摘要；能看到当前代码、本地 Token 和 IP 归属；点击管理进入完整页。
3. 在另一设备输入代码后恢复成功，当前代码切换且会话拉取完成。
4. 完成一次有 provider usage 的回复和一次无 usage 的回复，本地统计各只增加一次。
5. 服务端更新公告后回到聊天页立即刷新；前台等待一个轮询周期可看到更新；关闭和详情历史继续可用。
6. 设置页显示大数字全站 Token，刷新/失败状态正确；侧栏不再显示全站 Token 胶囊或知识库入口；会话仍可归档并在已归档会话页查看。
7. 执行 `./gradlew.bat :app:testDebugUnitTest`、`./gradlew.bat :app:assembleDebug`，并检查未修改文件的差异不被覆盖。
