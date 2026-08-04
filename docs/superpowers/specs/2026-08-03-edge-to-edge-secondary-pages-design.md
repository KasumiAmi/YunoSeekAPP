# 二级页面沉浸式系统栏与滚动顶栏设计

## 目标

修复所有使用 `OverlayScaffold` 的二级页面在 Android 手势导航下未真正延伸到手势区域的问题，并让固定顶栏的半透明渐变只在页面内容滚动经过顶栏时产生遮罩效果。三键导航仍需保留底部安全区，不能遮挡可操作内容。

## 当前根因

1. `MainActivity` 已调用 `enableEdgeToEdge()`，但 `OverlayScaffold` 使用 `WindowInsets.navigationBars` 作为所有页面的底部 padding。手势导航的 `navigationBars` 通常包含手势区域高度，因此页面内容被提前截断，无法绘制到手势条下方。
2. `OverlayScaffold` 将页面内容的顶部 padding 固定为 `0.dp`，而 `TopBarWithBack` 以固定 overlay 层绘制在内容上方。设置、关于、交接码、放送日程等页面的首个内容块因此一进入就与顶栏重叠。
3. 如果只修改 `OverlayScaffold` 的 `top` 值并继续让页面根容器使用外部 `Modifier.padding(padding)`，滚动容器会被缩短，内容不会在滚动时经过顶栏。顶部 inset 必须作为滚动内容的 `contentPadding` 或滚动内容内部 padding；三键导航的底部 inset 则要施加在外层滚动视口，才能真正缩小可见区域并避免内容进入系统导航按钮区域。

## 设计方案

### 1. 系统栏策略

继续保留 `enableEdgeToEdge()`，不改主题或引入 Expo/Web 依赖。

`OverlayScaffold` 读取 `WindowInsets.tappableElement` 的底部值，而不是 `WindowInsets.navigationBars`：

- 手势导航下 `tappableElement` 的底部区域为空，页面背景和滚动内容可以延伸到手势条下方；
- 三键导航下系统导航按钮区域属于可触摸系统元素，底部 inset 会被保留，避免页面底部按钮被遮挡；
- Snackbar 使用同一 inset，避免在手势导航下额外产生一段空白。

### 2. 顶栏与滚动内容

`OverlayScaffold` 将顶部内容 inset 定义为状态栏高度加 `TopBarWithBack` 的 58dp 内容高度。固定顶栏继续绘制在最上层并保留现有渐变背景。

各页面的滚动容器在手势导航下占满整个页面，把顶部 `PaddingValues` 放进滚动内容内部；底部 `tappableElement` inset 施加在外层滚动视口或承载页面内容的固定根区域：

- `LazyColumn` 使用 `contentPadding`；
- `Column.verticalScroll` 在 `verticalScroll` 之后应用 padding；
- 需要固定搜索栏或加载态的页面，根容器保持全屏；顶部 inset 只进入首个可见内容块或滚动内容，底部 inset 由根区域/滚动视口处理。

这样首屏内容从顶栏下方开始；用户向上滚动后，内容才会自然进入顶栏的渐变区域，达到“滑动经过时遮罩”的效果，不需要每个页面自行维护顶栏滚动状态。

### 3. 影响范围

- 公共组件：`OverlayScaffold.kt`、`TopBarWithBack.kt`（仅共享高度定义/布局契约）。
- 直接滚动页面：`SettingsScreen.kt`、`AboutScreen.kt`、`HandoffScreen.kt`、`ScheduleScreen.kt`。
- 结构化列表页面：`ArchiveScreen.kt`、`LicensesScreen.kt`，保持搜索/说明区域位于顶栏下方，并确保列表底部遵守系统 inset。
- 测试：扩展 `OverlayScaffoldTest.kt`，覆盖手势导航 `tappableElement = 0.dp`、三键导航 `tappableElement = 48.dp` 以及顶栏顶部 inset。

不修改聊天页已有的 Composer/侧边栏 inset 修复，不改导航动画、业务数据或其他并行 agent 的功能。

## 验证标准

1. 单元测试验证顶部 inset、手势导航底部 0dp、三键导航底部安全区三种契约。
2. `:app:testDebugUnitTest` 和 `:app:assembleDebug` 通过。
3. ADB 模拟器使用手势导航时，设置/关于等页面最后一张卡片可延伸到手势条下方，手势条位于内容之上；页面初始首个卡片不被顶栏标题遮挡，向上滑动后内容进入顶栏渐变区域。
4. 三键导航模式下，页面底部内容不进入三角形/圆形/方形按钮区域。
5. 检查崩溃日志与 `git diff --check`，不引入与本任务无关的修改。
