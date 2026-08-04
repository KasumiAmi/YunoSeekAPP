# 手动检查更新与 Release 图片详情设计

## 目标

在“设置 → 关于”页提供显式的“检查更新”入口，并把 GitHub Release 的更新说明以可滚动详情弹窗展示，支持 Release body 中的 Markdown/HTML 图片，保持图片比例且限制展示尺寸。

## 现状与边界

- Android 端是 Jetpack Compose 项目，不使用 Expo。
- `MainActivity` 已经负责启动后的自动 APK 更新检查、`UpdateDialog` 和 APK 下载/安装流程。
- web 端 `ota-apk.js` 已经从 GitHub Release 读取 `release.body`，通过 `/api/apk/version` 返回 `changelog` 与 `githubReleaseUrl`。第一阶段不修改 web 项目。
- Android 当前的 Markdown 渲染器会把图片显示为 `[alt]` 占位文本，因此更新详情需要独立提取图片并使用 Coil 加载。

## 方案

### 入口与状态

“关于”页在版本/构建信息区域增加“检查更新”可点击行。更新检查的所有权保留在 Activity 根层，使自动检查和手动检查共享同一个 Repository、更新弹窗、下载器和安装流程；导航层只接收检查回调与“正在检查”状态。

手动检查与自动检查的差异：

- 自动检查继续尊重已跳过版本，并保持 Debug 版本不自动触发。
- 手动检查允许用户再次查看已跳过的版本。
- 手动检查过程中入口显示进度状态并防止重复请求。
- 无更新显示“当前已是最新版本”；网络错误显示可重试的错误对话框。

### Release body 数据

扩展 `ApkUpdateInfo` 读取服务端已经返回的 `githubReleaseUrl`。新增纯函数解析器，将 changelog 转换为：

- 去除图片标记后的 Markdown 正文，继续交给现有 `MarkdownRenderer`；
- 按出现顺序去重后的图片列表。

支持以下安全范围：

- Markdown：`![说明](https://...)`；
- HTML：`<img src="https://...">`；
- 仅加载 HTTPS URL，忽略其他协议；
- 图片加载失败时不阻塞正文和下载操作。

### 详情弹窗

把现有简单 `AlertDialog` 改为保持 Material 3 风格的自定义滚动弹窗：标题和操作区固定，中间内容区使用 `LazyColumn`，正文后纵向排列所有图片。

- 弹窗最大宽度约 420dp，并在小屏上保留左右边距；
- 弹窗最大高度约屏幕高度的 80%；
- 图片最大宽度为内容区宽度，最大高度 240dp；
- 使用 `ContentScale.Fit`，不裁剪、不拉伸，保持原始比例；
- 图片使用圆角裁剪和加载占位；
- Release 链接作为详情底部的可选入口；
- 保留“立即下载 / 稍后”操作和强制更新不可关闭规则。

## 错误处理

- 更新接口异常：自动检查静默结束，手动检查显示失败对话框。
- changelog 为空：显示现有版本提示文案。
- 图片 URL 非 HTTPS、解析失败或加载失败：跳过该图片，不影响其他内容。
- Release body 只有图片时：正文区域使用版本提示，图片仍然显示。
- 更新元数据没有版本号：按无可用更新处理，不进入下载流程。

## 测试与验收

- 单元测试覆盖 Markdown/HTML 图片提取、HTTPS 过滤、去重、正文清理和 `githubReleaseUrl` 映射。
- 单元测试覆盖手动检查不受已跳过版本影响，自动检查仍受原策略影响。
- 执行 Debug 单元测试、Debug/Release 构建。
- 在 Android 模拟器中打开“设置 → 关于”，确认入口、检查中状态、无更新提示；使用包含图片的模拟 Release body 确认正文可滚动、图片不变形且不撑破弹窗。

