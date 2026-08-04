# 顶栏遮罩与放送通知设计规格

## 目标

将设置及相关页面的 Material3 实体顶栏改为与对话窗口一致的半透明渐变遮罩，让内容可以滚动到顶栏下方；同时让放送日程在开播时间通过 Android 系统通知提醒用户，并在首次启动时以当前角色的语气申请通知权限。

## 现状与约束

- `ChatScreen` 已经通过 edge-to-edge 内容、顶部渐变遮罩和悬浮顶栏实现目标视觉。
- `TopBarWithBack` 及 `SettingsScreen` 仍使用 `Scaffold(topBar = ...)`，因此内容被默认顶栏的内边距截断，并显示实体背景/分割线。
- Web 端的权威放送规则是北京时间每周四 22:00，直播窗口 24 分钟；文案包括“放送日程”“新一话开播啦”。
- Android `targetSdk = 37`；Android 13 及以上需要运行时通知权限。
- 当前工作区有其他 agent 的未提交修改。本次不重置、不合并、不提交，并只修改本规格涉及的文件。

## 方案

### 1. 统一顶栏

新增 `OverlayScaffold`，负责内容层、底部导航栏安全区和 Snackbar 宿主；`TopBarWithBack` 改为纯 overlay 组件：

- 内容层使用 `PaddingValues(top = statusBarHeight + 58.dp, bottom = navigationBarHeight)`，保证页面初始内容不被遮住，滚动后可以自然滑入顶栏下方。
- 顶部覆盖层高度为状态栏加 58.dp，颜色使用对话页现有的 `surface` 渐变：顶部 alpha 0.9、中段 alpha 0.5、底部透明。
- 顶栏不再使用 `TopAppBar`、tonal elevation 或 bottom divider。
- 返回按钮使用 46.dp 的悬浮圆形/胶囊触控区域，标题居中；点击和无障碍语义保持不变。
- About、Archive、Handoff、Licenses、Schedule、Settings 等页面统一使用该 scaffold。ChatScreen 保留现有专用四胶囊顶栏。

### 2. 通知调度

新增 `ScheduleNotificationScheduler`、`ScheduleNotificationReceiver` 和通知文案纯函数：

- 应用启动时，若通知权限可用，调用现有 `ScheduleRepository` 获取日程，根据 `scheduleCountdownStateAt` 的目标时间安排下一次闹钟。
- Android 12+ 若 `canScheduleExactAlarms()` 为 true，使用 `setExactAndAllowWhileIdle`；否则使用 `setAndAllowWhileIdle` 降级，仍可在后台和 Doze 中唤醒。
- 闹钟触发后 Receiver 无条件发布通知，不判断 Activity 是否在前台；通知发布后按目标时间加一周安排下一次。
- Receiver 处理 `BOOT_COMPLETED`、`TIME_SET`、`TIMEZONE_CHANGED` 和 `MY_PACKAGE_REPLACED`，从持久化记录恢复或重排闹钟。
- 通知点击携带 `Routes.SCHEDULE` 深链，MainActivity 消费后导航到放送日程。
- 删除 ScheduleScreen 的开播 Snackbar，避免系统通知与前台 Snackbar 重复。

### 3. 权限与文案

- Manifest 声明 `POST_NOTIFICATIONS` 和 `RECEIVE_BOOT_COMPLETED`。
- MainActivity 在 Splash 完成后、Android 13+ 且权限未授权时显示一次 `NotificationPermissionDialog`；“开启提醒”先标记已展示再调用系统权限请求，“暂时不用”关闭并记录已展示。
- 设置中增加“放送提醒”入口，展示当前授权状态，点击打开系统应用通知设置，给拒绝过权限的用户恢复入口。
- 文案由当前 `Profile.key` 与 locale 选择。通知正文保留 Web 端“新一话开播啦”的语义，并附集数/标题；权限说明使用角色化短句，例如由乃采用克制、略懒散的语气，而阿拉蕾采用热情语气。

## 数据流

```text
MainActivity + Settings
        │
        ├─ permission dialog → Android POST_NOTIFICATIONS
        │
        └─ ScheduleRepository.getAnimeSchedule()
             │
             └─ ScheduleNotificationScheduler.scheduleNext()
                    │
                    └─ AlarmManager → ScheduleNotificationReceiver
                                      │
                                      ├─ NotificationManager.notify()
                                      └─ schedule next weekly target
```

## 错误处理

- 日程接口失败不影响页面启动；保留已有页面错误态，调度器忽略本次同步，下一次启动/系统事件再尝试。
- 通知权限被拒绝时不创建无效通知；设置入口仍可跳转系统设置。
- 精确闹钟能力不可用时降级为可休眠唤醒闹钟，不阻塞应用启动。
- Receiver 缺少或损坏的持久化记录时安全退出，不发布空通知。

## 验证标准

- 单元测试覆盖：顶栏尺寸计算、角色权限文案、通知标题/正文、闹钟目标、下一周重排和无效记录。
- Debug 编译、全量 JVM 单元测试通过。
- ADB 验证：设置/关于/放送日程内容能滚动到顶栏下方；首次启动显示角色化权限说明；授权后能安排闹钟；模拟前台、后台、强制停止进程后到点均能在 `dumpsys notification` 看到通知；点击通知进入放送日程。
