# 侧边栏打开亮度跳变修复设计

## 背景

打开侧边栏时，界面会先短暂变暗，随后恢复亮度。当前实现把侧栏的玻璃效果绑定到抽屉动画状态：动画期间使用半透明纯色，动画结束后切换回 `blurGlass`。两条渲染路径的亮度不同，且侧栏外层 `graphicsLayer` 会缓存包含 backdrop blur 的内容，因此容易产生亮度跳变和旧采样残留。

## 目标

- 侧栏打开和关闭期间保持同一套玻璃渲染路径，不在动画中途切换纯色/模糊。
- 消除侧栏外层 `graphicsLayer` 对 backdrop 内容的缓存影响。
- 保留聊天卡片右移、scrim 遮罩和关闭动画。
- 不改变 `main` 分支，只修改当前 `feature/compose-rewrite` 实验性分支。

## 方案

侧栏始终使用 `blurGlass`（主题切换保护期间仍可使用现有 `backdropEnabled` 兜底）。侧栏不再同时动画 `alpha` 和 `translationX`，而是从屏幕外完整位置通过 `Modifier.offset` 滑入；这样侧栏在初始状态不可见，也不会创建包裹整个 backdrop 消费者的动画 layer。scrim 亮度直接由 `drawerSlide` 推导，和聊天卡片位移保持同一进度。

抽取纯函数 `drawerProgress` 与 `drawerOffsetPx`，用单元测试固定以下行为：关闭状态进度为 0、打开状态进度为 1；侧栏关闭时完全位于屏幕外；侧栏打开时位移为 0；动画过程中不切换玻璃渲染模式。

## 验证

- 先运行新增回归测试，确认当前实现无法满足稳定渲染路径的约束。
- 实现后运行该测试、全量 `testDebugUnitTest` 和 `assembleDebug`。
- 使用 `adb devices` 确认测试机，执行 `adb install -r app/build/outputs/apk/debug/app-debug.apk`。
- 由于当前环境没有可用模拟器，最终亮度效果以连接的实体测试机为准。
