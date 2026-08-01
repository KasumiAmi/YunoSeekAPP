# 侧边栏交互与语言刷新修复设计

## 目标

修复当前实验分支上的三个 UI 问题：侧栏打开时点击右侧 scrim 会出现不需要的 ripple；底部设置入口触摸区域过小且靠近侧栏边界；切换语言后角色欢迎语等派生文案没有同步刷新。服务端公告属于远程内容，保持原文，不参与本次语言重绘。

## 已确认根因

- `ChatScreen` 的全屏 scrim 使用默认 `Modifier.clickable`，因此收起侧栏时会显示默认按压指示。
- `ConversationSidebar.BottomNav` 把点击直接挂在 `20.dp` 的设置图标上。虽然 Compose 可能提供最小触摸扩展，但实际语义边界仍贴近侧栏右缘，容易被 scrim 接管。
- `ChatUiState` 没有携带 `Settings.locale`。`ChatViewModel` 在生成状态时通过全局 `I18n` 计算 `welcomeTitle`，语言设置变更后状态值可能保持相等，导致角色欢迎语停留在旧语言；而输入框和侧栏中的 `t()` 文案已经刷新。

真机复现：从日语切换到简体中文后，输入框和侧栏变为中文，公告仍保持中文原文，但空聊天页欢迎语仍显示日语。

## 方案

### 抽屉交互

- scrim 继续消费点击和横向关闭手势，但关闭点击使用 `indication = null`，不显示 ripple。
- 设置入口改为 `IconButton`，保留至少 `48.dp` 的标准触摸目标，并在右侧留出内部安全边距，确保整个触摸目标位于侧栏内。
- 不改变 drawer 位移、scrim 透明度、预测返回和 backdrop 动画。

### 语言刷新

- `ChatUiState` 增加 `locale`，让 DataStore 的语言变化成为可观察 UI 状态变化。
- `I18n.t` 增加显式 locale 参数；角色本地化 helper 支持显式 locale，ViewModel 使用 `Settings.locale` 计算欢迎语，避免与 `LaunchedEffect` 同步全局语言时产生竞态。
- ChatScreen、ProfileModal、Splash 将当前 locale 传给角色名称/简介 helper；普通 `t()` 文案继续使用现有 Compose listener。
- 公告标题和正文继续直接渲染服务器返回内容，不做客户端翻译。

## 验证

- 单元测试验证显式 locale 翻译、ChatViewModel 语言状态变化、48dp 设置触摸目标常量。
- 运行全量 `:app:testDebugUnitTest :app:assembleDebug`。
- ADB 安装后自动打开侧栏，点击右侧 scrim 并确认关闭；点击设置按钮靠近右缘位置确认进入设置；切换日语/简体中文并确认欢迎语与界面文案刷新、公告原文保持不变；检查无 `FATAL EXCEPTION`。

## 范围约束

- 只修改 `feature/compose-rewrite`，不切换或修改 `main`。
- 保留工作树中既有设置页、侧栏和资源改动；本轮只提交相关文件。
