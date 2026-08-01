# UI Refinements Design (2026-08-01)

> **状态**：设计已确认，待写实现计划
> **分支**：feature/compose-rewrite
> **前置**：Phase 5.7 液态玻璃（miuix-blur drawBackdrop 架构已就位）、Phase 5.8 UI 打磨

## 背景与目标

用户真机验证 Phase 5.8 + 2026-08-01 液态玻璃方块修复后，反馈 7 项 UI 改进意见。核心痛点：

1. 浅色模式背景氛围看不见，呼吸光斑与液态玻璃冲突
2. 侧边栏液态玻璃折射不美观
3. 关闭液态玻璃时 Composer 仍有折射（开关不生效）
4. 附件菜单与输入框通透度不一致 + 左右双线"藕断丝连"
5. 输入法上抬过度（composer 被抬到屏幕中部靠上）
6. 关闭液态玻璃时降级"高斯模糊"实际是纯色，模糊未生效
7. 设置页 MD 风格需重新实现（对照 MD3 规范）

**目标**：7 项改进全部修复，统一三档玻璃策略，设置页对齐 MD3 规范。

---

## 核心架构决策：三档玻璃策略统一

所有玻璃面板（TopBar 胶囊 / Composer 卡片 / Sidebar）共享 miuix `Backdrop` 源，按液态玻璃开关 + 组件策略选择 effects 链：

| 组件 | 液态玻璃开启（API 33+） | 液态玻璃关闭 / API<33 |
|---|---|---|
| TopBar 胶囊 | `liquidGlass`（vibrancy + blur + lens 折射）— 现状 | `blurGlass`（仅 blur，无折射） |
| Composer 卡片 | `liquidGlass` — 现状 | `blurGlass` |
| Sidebar | **永远 `blurGlass`**（折射不美观） | `blurGlass` |

### 新增 `Modifier.blurGlass`

[LiquidGlassModifier.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/LiquidGlassModifier.kt) 新增：

```kotlin
@Composable
fun Modifier.blurGlass(
    backdrop: Backdrop,
    shape: CornerBasedShape,
    blurRadius: Dp = 8.dp,
    containerColor: Color = Color.Transparent,
): Modifier
```

- 调用 `drawBackdrop(backdrop, shape, effects = { blur(...) })`，**不调用** `vibrancy()` / `lens()`
- 保留 ForceOpaque shader（blur 仍需 alpha 除法保护，否则边缘方块问题复现）
- 与 `liquidGlass` 共享 backdrop 源，切换开关只是 effects 链不同
- 关闭液态玻璃时：TopBar/Composer/Sidebar 统一用 `blurGlass`，**真正模糊背景**（非纯色）

### GlassConfig 注释修正

[GlassConfig.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfig.kt) `isAgslEnabled` 注释从"降级为高斯模糊"修正为"降级为 miuix blur-only（无折射）"，与实际行为一致。

---

## 改进 1：去呼吸光斑 + 背景渐变固定

### 现状

- [EmptyState](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 第 453-494 行：`ambientOpacity` 6s 0.3↔0.6 无限循环，驱动 `linearGradient(ambientColor 0.3 → transparent → ambientColor 0.15)` 叠加
- [Splash](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt) 第 81-90 行：`ambientOpacity` 1500ms 0.2↔0.5 无限循环，第 146-152 行叠加 `brandSpotBrush` 层
- 浅色模式下 ambientColor 透明度本就低（0.3 * 0.3 = 0.09），叠加后几乎不可见
- 呼吸光斑会与液态玻璃冲突：已实现液态玻璃的 Composer/TopBar 被染上动态色块

### 方案

**EmptyState**（[ChatScreen.kt:445-494](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt)）：
- 删除 `rememberInfiniteTransition` + `ambientOpacity` + `ambientColor` 计算
- 背景渐变改固定 `linearGradient(surface 0.15 → transparent → surface 0.08)`
  - 浅色：surface #F5F6F8，0.15/0.08 透明度足够可见但不抢眼
  - 深色：surface #1D1F24，0.15/0.08 保持氛围
- 删除 `brandSpotBrush` 相关代码
- 右下角立绘保留（不动）

**Splash**（[Splash.kt:81-90, 105-110, 146-152](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt)）：
- 删除 `ambientOpacity` infiniteTransition
- 删除 `brandSpotBrush` 与第 146-152 行的叠加 Box
- 保留 `backgroundBrush`（verticalGradient page → mid → page）
- 浅色模式中段色从 `#E8E9EC` 加深到 `#DDE0E5`（提高可见度）
- 入场动画序列（Logo/立绘/文字/版本号/淡出）不动

---

## 改进 2：Sidebar 永远 blur-only

### 现状

[ConversationSidebar.kt:99-123](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt)：
```kotlin
val glassModifier = if (agslEnabled) {
    Modifier.shadow(2.dp, sidebarShape)
        .liquidGlass(backdrop, sidebarShape, LiquidGlassConfig(...), surface@0.5)
        .clip(sidebarShape).border(1.5.dp, sidebarBorder, sidebarShape)
} else {
    Modifier.shadow(2.dp, sidebarShape)
        .clip(sidebarShape)
        .background(surface.copy(0.92f))  // 纯色，无模糊
        .border(1.5.dp, sidebarBorder, sidebarShape)
}
```

液态玻璃折射在抽屉全高直角面板上不美观；关闭时纯色无模糊。

### 方案

删除 `if (agslEnabled)` 分支，统一用 `blurGlass`：

```kotlin
val glassModifier = Modifier
    .shadow(2.dp, sidebarShape)
    .blurGlass(
        backdrop = backdrop,
        shape = sidebarShape,
        blurRadius = 8.dp,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
    )
    .clip(sidebarShape)
    .border(1.5.dp, sidebarBorder, sidebarShape)
```

- Sidebar 不再需要 `agslEnabled` 参数（[ChatScreen.kt:285](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 调用处移除）
- 不论液态玻璃开关，Sidebar 永远是 blur-only（无折射）

---

## 改进 3 + 6：Composer 加 agslEnabled + blurGlass fallback

### 现状（确认 bug）

[Composer.kt:113-131](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt)：
- `Composer` 函数签名**没有** `agslEnabled` 参数
- Column modifier 直接 `.liquidGlass(...)`，开关关了也照常折射
- [ChatScreen.kt:212-232](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 调用 Composer 时未传 agslEnabled

[GlassConfig.kt:33](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfig.kt) 注释说"降级为高斯模糊"，但 TopBar/Sidebar 的 fallback 实际是 `.background(surface.copy(0.92f))` **纯半透明色，根本没模糊**。

### 方案

**Composer.kt**：
- 函数签名加 `agslEnabled: Boolean` 参数
- Column modifier：
  ```kotlin
  val cardModifier = if (agslEnabled) {
      Modifier.shadow(2.dp, cardShape)
          .liquidGlass(backdrop, cardShape, LiquidGlassConfig(
              refractionHeight = 20.dp, refractionAmount = 16.dp,
              blurRadius = 4.dp, depthEffect = false, chromaticAberration = 0f
          ), surface.copy(0.5f))
  } else {
      Modifier.shadow(2.dp, cardShape)
          .blurGlass(backdrop, cardShape, blurRadius = 8.dp, surface.copy(0.6f))
  }
  ```
- [ChatScreen.kt:212-232](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 调用处传 `agslEnabled = agslEnabled`

**ChatTopBar**（[ChatScreen.kt:328-350](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt)）：
- fallback 从半透明纯色改为 `blurGlass`：
  ```kotlin
  } else {
      Modifier.shadow(2.dp, capsuleShape)
          .blurGlass(backdrop, capsuleShape, blurRadius = 8.dp, surface.copy(0.6f))
          .border(1.5.dp, capsuleBorder, capsuleShape)
  }
  ```

---

## 改进 4：附件菜单统一延续卡片

### 现状

[Composer.kt:301-341](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt)：
- input card Box 有 `.border(1.5.dp, cardBorder, cardShape)`（第 138 行）
- 附件菜单独立 `.border(1.dp, sheetBorder, RoundedCornerShape(16.dp))`（第 315 行）
- 两条 border 在垂直堆叠时，左右两侧形成两条平行垂直线（中间隔 8dp padding）→ "藕断丝连"
- 通透度不一致：卡片走 liquidGlass(containerColor surface@0.5)，附件菜单走纯色 sheetBg@0.92

### 方案

**附件菜单去掉自己的 border + 圆角对齐 + 通透度对齐**：

```kotlin
// 附件菜单：去掉独立 border，圆角改 20dp（与 cardShape 一致），背景改 surface@0.5
Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp)
        .clip(RoundedCornerShape(20.dp))  // 16dp → 20dp
        // 去掉 .background(sheetBg) — 通透度由外层 liquidGlass/blurGlass 的 containerColor 决定
        // 去掉 .border(1.dp, sheetBorder, ...)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    ...
)
```

**input card 的 border 上移到 Column 外层**（统一包住 input card + 附件菜单）：

```kotlin
Column(
    modifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .then(cardModifier)  // liquidGlass 或 blurGlass（含 shadow）
        // border 从 input card Box 上移到这里，统一包住整列
        .border(1.5.dp, cardBorder, cardShape)
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            // 去掉这里的 .border(1.5.dp, cardBorder, cardShape)
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
    ) { ... }
    // 附件菜单（无独立 border）
    AnimatedVisibility(...) { Row(...) }
}
```

效果：
- 整列共享同一个 liquidGlass/blurGlass 折射背景 + 同一条 border
- 左右双线消失（只有一条连续 border）
- 附件菜单通透度与输入框一致（共享 containerColor）
- 附件菜单与 input card 之间保留 8dp 间距，无 border 分割

---

## 改进 5：IME 上抬过度

### 现状

[ChatScreen.kt:229-232](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt)：
```kotlin
Composer(
    ...,
    modifier = Modifier
        .align(Alignment.BottomCenter)
        .imePadding()
)
```

用户反馈：唤起输入法时 composer 被抬到屏幕中部靠上（视觉估算），明显多抬了一倍。

### 排查方向（实现阶段用 systematic-debugging）

`MainActivity.kt` 用 `enableEdgeToEdge()`，AndroidManifest 未设 `windowSoftInputMode`（默认 adjustResize）。

怀疑根因：`enableEdgeToEdge()` + 默认 `adjustResize` + Compose `imePadding()` 在某些 Android 版本双倍消费 IME insets（系统 adjustResize 已抬升窗口内容，Compose imePadding 又抬一次）。

### 方案（实现阶段验证）

按以下顺序尝试，真机验证每次改动：

1. **AndroidManifest 显式 `windowSoftInputMode="adjustResize"`**（消除默认行为歧义）
2. Composer modifier 从 `.imePadding()` 改为 `.windowInsetsPadding(WindowInsets.ime)`
3. 若仍双倍：AndroidManifest 改 `windowSoftInputMode="adjustNothing"`（系统不调整，Compose 全权处理 IME）
4. 验证：IME 弹出后 Composer 底部紧贴 IME 顶部，无多余空白

**验证标准**：IME 弹出时 Composer 底边距 IME 顶部 0px（紧贴），无中间空白。

---

## 改进 7：设置页 MD3 重写

### 现状诊断（对照 MD3 规范）

| # | 现状 | MD3 规范 | 问题 |
|---|---|---|---|
| 1 | 主题/语言 `cycleThemeMode()`/`cycleLocale()` 循环切换 | — | 体验差，显示 enum 名（"ZH_CN"） |
| 2 | ListItem 一行（仅 headlineContent） | 两行 72dp（headline + supporting） | 缺说明文字 |
| 3 | leading icon 未指定尺寸 | 视觉 24dp、触达 48dp | icon 偏小 |
| 4 | Switch 自定义色 `secondaryContainer`/`onSecondary` | M3 默认 `primary` track + `onPrimary` thumb | 旧版配色 |
| 5 | GroupHeader 间距 top=16/bottom=8 | 分组间 top=24dp | 层次不够 |
| 6 | `HorizontalDivider` 默认色 | `outlineVariant`，1dp，inset 16dp | 未对齐 token |
| 7 | 自定义 `TopBarWithBack` | M3 `TopAppBar` 56dp + `headlineSmall` | 应用标准 M3 |
| 8 | 主题/语言 trailing 显示 enum 名 | 当前值可读名 + caret | trailing 混乱 |

### MD3 规范要点（浏览器查阅 m3.material.io 所得）

- **ListItem**：一行 56dp / 两行 72dp / 三行 88dp；水平 padding 16dp；leading/trailing icon 触达 48dp（视觉 24dp）；`titleMedium` 16sp/500
- **Switch**：轨道 52×32dp 全圆角；thumb 选中 24dp / 未选中 16dp / 按下 28dp；M3 默认 `primary` track + `onPrimary` thumb + `outline` unchecked border
- **Divider**：厚度 1dp，`outlineVariant`，inset 16dp
- **TopAppBar**：小型 56dp，title `headlineSmall`，水平 padding 16dp
- **Type scale**：`titleMedium` 16sp/500、`titleSmall` 14sp/500、`bodyMedium` 14sp/400、`labelMedium` 12sp/500
- **Color tokens**：背景 `surfaceContainerLowest`、条目 `surface`、标题 `onSurface`、副标题/图标 `onSurfaceVariant`、分隔线 `outlineVariant`

### 方案

#### A. 交互重构：主题/语言用 AlertDialog 单选列表

```kotlin
var showThemeDialog by remember { mutableStateOf(false) }
if (showThemeDialog) {
    AlertDialog(
        onDismissRequest = { showThemeDialog = false },
        title = { Text(t("theme")) },
        text = {
            Column {
                ThemeMode.values().forEach { mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.setThemeMode(mode); showThemeDialog = false
                        }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == settings.themeMode, onClick = {
                            vm.setThemeMode(mode); showThemeDialog = false
                        })
                        Spacer(Modifier.width(12.dp))
                        Text(t(themeModeKey(mode)))
                    }
                }
            }
        },
        confirmButton = {}  // 点击项即应用，无确认按钮
    )
}
```

- 主题项点击弹 Dialog，选项"跟随系统/浅色/深色"（i18n 可读名），点击即应用
- 语言项点击弹同款 Dialog，选项"简体中文/繁體中文(港)/繁體中文(台)/日本語"
- trailing 改为：当前值可读名（如"跟随系统"）+ `KeyboardArrowRight` caret
- ViewModel 加 `setThemeMode(mode)` / `setLocale(locale)` 直接设值（保留 cycle 备用）

#### B. ListItem 升级两行 + supporting text

| 设置项 | headline | supporting text（i18n key） |
|---|---|---|
| 主题 | `t("theme")` | `t("themeDesc")` |
| 语言 | `t("language")` | `t("languageDesc")` |
| 液态玻璃 | `t("liquidGlass")` | `t("liquidGlassDesc")` |
| 引继码 | `t("handoff")` | `t("handoffDesc")` |
| 归档 | `t("archive")` | `t("archiveDesc")` |
| 放送日程 | `t("schedule")` | `t("scheduleDesc")` |
| 关于 | `t("about")` | `t("aboutDesc")` |

所有 ListItem 升级为两行 72dp（`headlineContent` + `supportingContent`），leading icon 加 `Modifier.size(24.dp)`，icon tint 用 `onSurfaceVariant`。

#### C. 颜色 token 对齐

```kotlin
Scaffold(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    topBar = { ... }
)

GroupHeader: Text(style = titleSmall, color = onSurfaceVariant, padding top=24dp bottom=8dp)

HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = padding(horizontal=16.dp))

Switch(checked, onCheckedChange)  // 去掉自定义 colors，用 M3 默认（primary track + onPrimary thumb）

Icon(icon, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = size(24.dp))
```

#### D. TopAppBar 用 M3 标准

```kotlin
TopAppBar(
    title = { Text(t("settings")) },  // M3 默认 headlineSmall
    navigationIcon = {
        IconButton(onClick = { navController.popBackStack() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("back"))
        }
    },
    colors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    )
)
```

#### E. i18n 新增条目（4 语言 × 7 条 desc + 主题/语言可读名）

[Translations.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt) 新增：

- `themeDesc` / `languageDesc` / `liquidGlassDesc` / `handoffDesc` / `archiveDesc` / `scheduleDesc` / `aboutDesc`（7 条 × 4 语言）
- `themeSystem` / `themeLight` / `themeDark`（主题可读名 × 4 语言）
- `langZhCn` / `langZhHk` / `langZhTw` / `langJaJp`（语言可读名 × 4 语言）
- `back`（返回按钮 contentDescription × 4 语言，若不存在）

#### F. 分组结构

```
── 外观 ──
  主题（Dialog）        跟随系统 >
  语言（Dialog）        简体中文 >
── 性能 ──
  液态玻璃（Switch）    [开关]
── 对话 ──
  引继码              >
  归档                >
  放送日程             >
── 关于 ──
  关于                >
```

### 改动文件

| 文件 | 改动 |
|---|---|
| [SettingsScreen.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt) | 重写：M3 TopAppBar + 两行 ListItem + AlertDialog 选择 + token 对齐 |
| [SettingsViewModel.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt) | 加 `setThemeMode()` / `setLocale()` 直接设值方法 |
| [Translations.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt) | 7 条 desc + 主题/语言可读名 + back（× 4 语言） |
| [SettingsViewModelTest.kt](../../../app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModelTest.kt) | 加 setThemeMode/setLocale 测试 |

---

## 改动文件汇总

| 文件 | 改动项 |
|---|---|
| [LiquidGlassModifier.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/LiquidGlassModifier.kt) | 新增 `Modifier.blurGlass`（仅 blur，无 vibrancy/lens） |
| [GlassConfig.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfig.kt) | 注释修正 |
| [Splash.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt) | 删呼吸光斑 + 浅色中段色加深 |
| [ChatScreen.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) | EmptyState 删呼吸光斑 + Composer 传 agslEnabled + TopBar fallback 改 blurGlass + Sidebar 移除 agslEnabled + IME 排查 |
| [Composer.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt) | 加 agslEnabled + fallback blurGlass + 附件菜单去 border + border 上移 |
| [ConversationSidebar.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt) | 删 agslEnabled 分支，统一 blurGlass |
| [SettingsScreen.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt) | 重写（M3 TopAppBar + 两行 ListItem + AlertDialog + token 对齐） |
| [SettingsViewModel.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt) | 加 setThemeMode/setLocale |
| [Translations.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt) | 7 desc + 主题/语言可读名 + back（× 4 语言） |
| [AndroidManifest.xml](../../../app/src/main/AndroidManifest.xml) | windowSoftInputMode（IM E 排查） |
| [SettingsViewModelTest.kt](../../../app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModelTest.kt) | setThemeMode/setLocale 测试 |
| [GlassConfigTest.kt](../../../app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfigTest.kt) | blurGlass 相关测试（若需） |

---

## 验证标准

| 改进 | 验证方法 |
|---|---|
| 1 | EmptyState/Splash 背景渐变浅色模式清晰可见，无动态色块；液态玻璃面板不被染色 |
| 2 | Sidebar 不论液态玻璃开关都是 blur-only（背景模糊无折射），无折射扭曲 |
| 3 | 关闭液态玻璃时 Composer 无折射（仅模糊）；开启时有折射 |
| 4 | 附件菜单与输入框通透度一致，左右无双线，整列一条 border |
| 5 | IME 弹出 Composer 底边紧贴 IME 顶部，无多余空白 |
| 6 | 关闭液态玻璃时 TopBar/Composer/Sidebar 都有真实高斯模糊（非纯色） |
| 7 | 设置页对照 MD3 规范：两行 ListItem + AlertDialog 选择 + M3 TopAppBar + token 颜色 + 分组间距 |

## 风险与回退

- **miuix blurGlass 在 API<33 仍依赖 RuntimeShader**：blur() 内部用 RuntimeShader，API<33 会被 `isRuntimeShaderSupported()` 守卫跳过 → fallback 到纯色。需验证 API<33 设备的 fallback 行为（可能仍纯色，但这是 miuix-blur 限制，非本 spec 范围）
- **IME 排查可能需要多次尝试**：systematic-debugging Phase 1 重新调查，3 个方案依次验证
- **AlertDialog 在小屏可能遮挡**：4 个选项 + title 应能容纳，但需验证横屏
- **回退**：所有改动在 feature/compose-rewrite 分支，未提交前可整体 stash；提交后可 revert 对应 commit
