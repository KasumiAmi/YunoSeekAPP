# 顶栏主题色可读性优化设计

日期：2026-08-03

## 背景

仲町阿拉蕾（黄色）和宫永野乃花（浅粉色）的浅色主题中，聊天页顶栏胶囊背景较浅，而 Logo 的 `Seek` 文本和公告胶囊的 Campaign 图标直接使用原始 `themeColor`/`MaterialTheme.colorScheme.primary`。前景与背景接近，导致文字和图标难以辨认。

项目的 `Profile` 已保存 `themeReadable` 与 `themeContrast`，Web 端也使用这两个字段处理品牌色可读性。本次只调整顶栏相关前景色，不改变角色主题背景、液态玻璃效果或整体主题色。

## 目标与非目标

目标：

- 新对话顶栏中的 `YunoSeek` 后半段在所有角色主题和浅/深色模式下保持清晰。
- 公告胶囊的 Campaign 图标与未读提示点使用可读的主题前景色。
- 保持角色品牌色风格，避免所有主题统一变成无色灰。
- 用纯函数测试颜色选择规则，覆盖浅色浅主题和深色浅主题的回退场景。

非目标：

- 不调整胶囊尺寸、布局、玻璃背景或动画。
- 不修改公告显示逻辑、公告内容渲染和主题切换流程。
- 不影响聊天页正文、输入框、侧栏和设置页的既有颜色。

## 方案

新增一个顶栏品牌前景色选择函数：

1. 浅色模式优先使用 `Profile.themeReadable`。
2. 深色模式优先使用 `Profile.themeContrast`。
3. 将候选色与当前 Material surface 计算对比度；若低于 4.0，则回退到 `MaterialTheme.colorScheme.onSurface`。这个阈值保留 Web 端已有的野乃花 `themeReadable` 品牌色，同时可以处理阿拉蕾和野乃花在深色模式下的深色 `themeContrast`，避免回退色本身再次不可读。
4. 无角色档案时继续使用 Material 主题的默认前景色。

## 代码接线

- 在 `ui/profile` 增加颜色选择与对比度计算的纯 Kotlin/Compose helper，并保留 `Profile` 的数据结构不变。
- `ChatScreen` 根据当前角色、Material surface 和明暗模式计算 `topBarBrandContentColor`。
- `ChatTopBar` 用该颜色渲染新对话状态下的 `Seek`。
- `AnnouncementBanner` 增加可选的主题前景色参数，Campaign 图标和未读点使用该颜色；调用方传入顶栏计算结果，其他调用方仍可使用 Material primary 默认值。

## 测试与验证

- 新增纯函数测试：浅色主题选择 `themeReadable`；深色主题对比色足够时选择 `themeContrast`；深色浅主题对比不足时回退到 `onSurface`。
- 运行全量 `:app:testDebugUnitTest`。
- 运行 `:app:assembleDebug` 与 `:app:assembleRelease`，确认资源和 R8 变体均正常。
- 通过 `git diff --check` 检查本次文本改动。
