# 公告历史浏览设计

## 目标

让用户可以在现有公告横幅的详情入口中翻阅服务端返回的全部历史公告，同时保持顶部横幅只展示最新公告，不改变现有已读、关闭和定时刷新行为。

## 现状与根因

`GET /api/announcement` 返回一个包含顶层当前公告和 `announcements` 历史数组的 envelope。当前客户端的 `AnnouncementViewModel.currentAnnouncement()` 使用 `firstOrNull()`，`AnnouncementUiState` 也只有一个 `announcement` 字段，因此其余历史记录在进入 UI 前就被丢弃。当前详情弹窗只能滚动单条正文，无法切换历史。

真实接口目前返回 15 条历史记录；顶层公告与列表第一条内容相同但顶层没有 id，需要在客户端归一化时去重。

## 方案

### 交互

- 顶部横幅继续只显示最新公告，即归一化列表的第一项。
- 点击横幅打开现有 MD3 `AlertDialog`。
- 对话框正文改为按最新到最旧排列的可滚动公告列表，每条显示标题、更新时间和正文。
- 使用 `LazyColumn` 限制对话框最大高度，历史较多时通过上下滑动浏览。
- 点击详情仍只将最新公告标记为已读；关闭横幅仍只隐藏当前最新公告，不改变历史数据。

### 数据流

- 新增纯函数 `AnnouncementDto.toAnnouncementHistory()`。
- 归一化规则：过滤空公告；优先保留 envelope 顶层公告；若顶层公告与数组记录内容/时间相同则视为重复，只保留数组记录；其余数组项保持服务端顺序；数组为空时回退到顶层公告。
- `AnnouncementUiState` 增加 `history: List<AnnouncementDto>`，`announcement` 继续作为最新项兼容现有横幅和已读逻辑。
- 请求失败时保留最近一次成功的完整历史列表。

### 错误与兼容

- 不修改 API、DTO 序列化协议或轮询周期。
- 空响应不显示横幅。
- 正文继续使用现有 HTML/Markdown 兼容处理。

## 验证

- 单元测试验证：数组历史完整保留、顶层重复项去重、数组为空时顶层回退、ViewModel 暴露最新项和完整历史。
- 运行 `:app:testDebugUnitTest` 与 `:app:assembleDebug`。
- 通过 ADB 安装 Debug APK，自动点击公告横幅、截图详情列表、向上滑动并确认较旧公告标题出现，再检查无 `FATAL EXCEPTION`。

## 范围约束

- 仅在 `feature/compose-rewrite` 实验分支工作。
- 不切换、不修改 `main`。
- 保留工作树中与本功能无关的既有用户改动。
