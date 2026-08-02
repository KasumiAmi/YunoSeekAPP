# 消息操作与回答版本设计

## 目标

在 Compose 聊天主页补齐原版已有的消息操作：用户消息复制/编辑，助手消息复制/重试/回答版本切换。行为必须在应用重启后保持，并能通过现有交接码同步链路保留回答版本。

## 范围与行为

- 用户消息操作栏显示“复制”和“编辑”。
- 助手消息在非流式且已有内容时显示“重试”和“复制”。
- 助手消息重试复用原用户消息和原助手消息，不额外插入一条用户消息或助手占位消息。
- 第一次重试把当前回答保存为版本 1，并在同一消息上生成新的当前回答；后续重试继续追加版本。
- 版本切换通过 `当前版本/总版本` 和左右箭头完成，边界版本的箭头不可用。
- 编辑会删除被编辑的用户消息及其后续消息，把文本和图片附件回填到 Composer，不自动发送；用户点击发送后按正常发送流程创建新消息。
- 流式消息不显示复制、编辑、重试和版本切换操作，避免对正在写入的 Room 行执行冲突操作。
- 复制使用 Android 系统剪贴板，并显示当前语言的短暂 Toast 反馈。
- 版本切换不改变消息在时间线中的 `createdAt`，避免消息排序发生变化。

## 方案选择

### 方案 A：内存版本列表

在 ViewModel 中保存版本快照。实现简单，但进程重启、数据库重载和交接码同步都会丢失版本，因此不采用。

### 方案 B：消息表中的 JSON 字段

给 `messages` 增加 `versions_json`。改动文件较少，但版本查询、Room 迁移、级联删除和 handoff 类型校验都变弱，且每次流式更新都可能重新序列化大字段，不采用。

### 方案 C：独立 `message_versions` Room 表（采用）

使用规范化版本表保存非当前快照，在 `messages` 表保存当前版本索引和总版本数。Repository 用 Room transaction 完成“保存当前快照 + 切换/创建目标版本”的原子操作。这样可以保留现有 `MessageWithAttachments` 查询结构，并为版本表增加明确的外键、唯一索引和级联删除。

## 数据模型

现有 `MessageEntity` 增加：

- `currentVersion: Int = 0`
- `versionCount: Int = 1`

新增 `MessageVersionEntity`：

- `id: String`：版本行 ID
- `messageId: String`：外键指向助手消息，删除消息时级联删除
- `versionIndex: Int`：从 0 开始，配合 `messageId` 唯一
- `content: String`
- `reasoning: String?`
- `searchResults: String?`

版本表不保存 `createdAt`，因为回答版本共享同一个时间线位置；也不保存附件，因为当前需求的附件属于用户消息，助手版本没有附件。

数据库从 v1 升到 v2：新增 `current_version`、`version_count` 两列，新增 `message_versions` 表和索引。现有数据默认每条消息为版本 0/共 1 个版本；迁移不能删除已有会话、消息和附件。数据库 builder 注册显式 `Migration(1, 2)`，继续保留 destructive migration 作为更旧未知版本的兜底。

交接码 `HandoffMessage` 与 `HandoffMessageDto` 增加 `currentVersion`、`versionCount` 和 `versions` 字段，版本快照使用独立的可序列化 DTO。旧服务端返回缺失字段时使用默认值，保持向后兼容。

## 数据流

### 普通发送

`ChatScreen → ChatViewModel.sendMessage → ChatRepository.createMessage / insertAttachments → chatStream`。现有流式节流和搜索来源持久化保持不变。

### 重试

`ConversationList` 回调助手消息 ID；ViewModel 找到前一个用户消息，调用 Repository 的事务方法：

1. 读取当前助手快照；
2. 写入 `message_versions` 的当前索引；
3. 将 `currentVersion` 指向下一个索引，`versionCount += 1`；
4. 清空当前内容、思考链和搜索来源并标记流式；
5. 使用同一用户消息构建请求历史，排除待重试的助手消息；
6. 将 SSE 增量写回原助手消息。

### 版本切换

Repository transaction 先把当前消息快照写回当前索引，再读取目标版本，更新消息的内容、思考链、搜索来源和 `currentVersion`。目标索引被限制在 `0..versionCount-1`，切换失败时不修改消息。

### 编辑

`ConversationList` 将用户消息文本与附件传给 `ChatScreen`；ChatScreen 先更新 Composer 草稿，再调用 ViewModel。Repository transaction 删除目标用户消息及其之后的所有消息，并级联删除相关附件和回答版本。发送按钮随后走普通发送流程。

## UI 与本地化

- `ConversationList` 的 `MessageBubble` 接收 `onCopy`、`onEdit`、`onRetry`、`onSwitchVersion` 回调。
- 操作按钮使用 Material 3 `IconButton`，提供 `contentDescription`；版本箭头提供“上一个回答/下一个回答”语义，并在边界禁用。
- 复制反馈使用既有 `copy` / `copied` 文案；新增版本切换和编辑回填所需的四语言文案。
- Assistant 的搜索来源卡片、思考链和时间戳继续按现有顺序显示；版本操作位于时间戳同一行。

## 错误处理

- 复制失败只显示当前语言的错误 Toast，不影响消息状态。
- 重试前若找不到对应用户消息、消息正在流式或会话已不存在，直接忽略并显示现有错误状态。
- 版本索引不存在时 Repository transaction 抛出受控异常，ViewModel 保持原消息不变。
- SSE 重试失败保留新版本的空/部分内容，并结束流式状态，允许再次重试；旧版本不被覆盖。
- 迁移和 handoff 对缺失版本字段使用默认值，对非法版本索引归一化为版本 0。

## 测试与验收

- Room DAO/Repository：迁移字段默认值、版本创建、快照保存、边界切换、事务失败不改写、编辑删除及附件/版本级联。
- Handoff converter：带多个回答版本的双向 round-trip，旧 payload 默认值兼容。
- ChatViewModel：重试复用用户消息、请求历史排除目标助手、编辑回填数据、流式中禁止操作。
- Compose/UI 语义：用户和助手操作按钮的 content description、版本计数和边界禁用状态。
- 运行 `:app:testDebugUnitTest`、`:app:assembleDebug`。
- 用 ADB 发现 x86_64 模拟器，安装 debug APK，执行聊天操作验证并保存截图和 UI dump；扫描应用进程 logcat，确认没有 `FATAL EXCEPTION` 或 `AndroidRuntime` 崩溃。

## 非目标

- 不改动原 `main` 分支或 Web/RN 实现。
- 不在本轮引入 Token 用量 UI 或交接码页面的视觉重构。
- 不改变现有 SSE 协议、搜索来源解析协议、图片压缩策略和主题/液态玻璃实现。
