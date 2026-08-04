# 公告横幅与放送气泡设计

## Goal

在当前 Jetpack Compose 聊天页补齐 Phase 5.8-B 第一项：可轮询、可标记已读的公告横幅，以及开播前倒计时/直播中的 Stream Bubble；不修改服务端协议，不影响现有聊天流式请求。

## Context

- 客户端已有 `YunoSeekApi.getAnnouncement()` 和 `AnnouncementDto(id/title/content/date)`。
- `SettingsRepository` 已有持久化字段 `announcementSeen`，可用于保存公告身份。
- 客户端已有 `ScheduleRepository` / `AnimeScheduleDto`，但放送气泡只需要确定的北京时间规则，不应因日程接口失败而消失。
- 原版 RN 逻辑使用单条公告接口、北京时间每周四 22:00 开播、开播后 24 分钟直播窗口、开播前 1 小时提醒。本阶段在 native Compose 中保留这些行为，但不搬运 RN 的多条轮播实现，因为 native API 当前返回单条 `AnnouncementDto`。

## Chosen approach

采用独立状态层：

1. `AnnouncementViewModel` 负责公告拉取、已读和当前页面关闭状态；ChatScreen 在可见生命周期内驱动 40 秒轮询，离开页面后自动停止。
2. `AnnouncementIdentity` 纯函数根据 `id/date/title/content` 生成稳定身份；公告内容变化即视为新公告。
3. `BroadcastSchedule` 纯函数负责 Asia/Shanghai 时间计算和倒计时格式化，UI 每 30 秒刷新一次。
4. `AnnouncementBanner` 和 `StreamBubble` 是无网络依赖的可组合 UI；ChatScreen 只负责装配和导航。

## Announcement behavior

- 首次进入聊天页立即后台请求 `/api/announcement`；ChatScreen 保持可见时每 40 秒刷新一次，离开页面后停止调度。
- 请求失败不清空上一次成功公告、不显示错误遮罩，也不阻塞聊天输入和发送。
- 横幅位于聊天顶栏下方，显示公告图标、标题、未读圆点和关闭按钮。
- 关闭按钮只隐藏当前页面实例；再次进入聊天页时根据已读状态重新决定是否显示。
- 点击横幅打开可滚动的 Material 3 对话框，同时将当前公告身份写入 `announcementSeen`。
- 对话框展示标题、日期和 HTML 内容的可读文本；关闭按钮与系统返回均可退出。
- 内容为空时不显示空横幅；公告标题为空时回退到公告内容前 80 个字符，再回退到本地化“公告”。

## Stream Bubble behavior

- 时区固定为 `Asia/Shanghai`，避免测试机系统时区影响结果。
- 每周四 22:00 开播。
- 开播前 1 小时内显示 `streamBubbleCountdown`，倒计时格式为 `HH:MM:SS`，超过一天时为 `Xd HH:MM:SS`。
- 开播后 24 分钟内显示 `streamBubbleAiring`。
- 其他时间不显示。
- 气泡位于汉堡按钮附近，点击进入已有放送日程页；UI 层不发起网络请求。
- ChatScreen 每 30 秒刷新一次当前时间；纯函数本身接受显式 `Instant`/毫秒参数，便于单元测试。

## Error handling and lifecycle

- 可见生命周期使用递归 `delay`，避免网络请求重叠；离开聊天页时自动取消，ViewModel 内的 `Mutex` 仍防止手动刷新与定时刷新重叠。
- 任何公告网络异常只记录到状态层，不向聊天页抛异常。
- 对话框显示期间仍允许系统返回；Predictive Back 的现有导航行为不改变。
- 公告状态和聊天流状态互相独立，公告请求不得修改 `ChatUiState.isStreaming` 或消息数据。

## Testing

- `AnnouncementIdentityTest`：身份稳定、内容/日期变化产生新身份、空数据回退。
- `BroadcastScheduleTest`：周四开播前、直播窗口、直播结束后、其他日期和倒计时格式。
- `AnnouncementViewModelTest`：首次成功加载、失败保留旧数据、打开详情标记已读、当前页面关闭不写已读。
- 现有 `testDebugUnitTest` 全量回归。
- 真机 ADB：打开聊天页并截图横幅；点击横幅截图对话框；关闭对话框；在可控时间状态下验证气泡 UI 与放送日程跳转；验证返回手势没有回归。

## Scope exclusions

- 不增加服务器端字段、不修改 `/api/announcement` 或 `/api/anime-schedule`。
- 不实现 RN 版多条公告轮播、复杂 HTML WebView 渲染或后台通知。
- 不修改 `main` 分支、不合并分支。
