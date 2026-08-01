# YunoSeekAPP 液态玻璃效果修复报告

> 生成时间：2026-07-31  
> 基于截图：`Screenshot_2026-07-31-14-51-58-64_10001336e40fcbe.jpg`  
> 项目路径：`C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP`

---

## 1. 截图描述

这是一张 **Android 真机运行截图**（状态栏显示时间 14:51，电量 63%）。当前界面为聊天主界面的**左侧抽屉栏（ConversationSidebar）**。

### 1.1 可见元素

| 区域 | 内容 |
|---|---|
| 顶部标题栏 | 左侧 `历史对话`，右侧洋红色胶囊按钮 `+ 开启新对话` |
| 搜索区 | 搜索框，占位文字 `搜索对话内容...` |
| 功能栏 | `档案`、`Web 版`、右侧 `Token: 0`（红色） |
| 会话列表 | 分组标题 `今天`，两条 `New Conversation`；第一条为选中态（洋红半透明背景），第二条为普通态（白色文字） |
| 底部用户区 | 头像 + 用户名 `千石由乃` + 设置齿轮图标 |

### 1.2 关键视觉特征

- 抽屉背景呈现**纯黑/不透光的深色面板**。
- **看不到任何背景模糊、折射、毛玻璃或液态高光效果**。
- 选中态 `New Conversation` 像普通半透明色块，没有玻璃胶囊质感。

---

## 2. 相关源码定位

| 文件 | 作用 |
|---|---|
| `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt` | 抽屉 UI，`Column` 上应用 `.liquidGlass(...)` |
| `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt` | 使用 `ModalNavigationDrawer`，主内容 `Box` 上应用 `.haze(state = hazeState)` |
| `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt` | 底部输入卡片，同样应用 `liquidGlass` |
| `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/LiquidGlassModifier.kt` | 自定义 `liquidGlass` Modifier |
| `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/RefractionShader.kt` | AGSL 折射 shader |
| `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfig.kt` | 配置与 API 判断 |
| `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/GlassPanel.kt` | 通用毛玻璃面板 |
| `gradle/libs.versions.toml` | Haze 版本 `1.7.2` |

### 2.1 当前 Sidebar  glass 参数

```kotlin
.liquidGlass(
    hazeState = hazeState,
    config = LiquidGlassConfig(
        distortion = 0.1f,
        chromaticAberration = 0.15f,
        specularStrength = 0.4f,
        tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
    ),
    agslEnabled = agslEnabled
)
```

### 2.2 当前主题深色关键色

- `background` / `surface`：`#1D1F24`
- `onSurface`：`#E8EAED`
- `onSurfaceVariant`：`#9AA0A6`

---

## 3. 问题诊断

### P0：ModalNavigationDrawer 与 Haze 不兼容（最可能原因）

`ModalNavigationDrawer` 的 `drawerContent` 被渲染在**独立的合成层/窗口**中，并自带遮罩（scrim）。`hazeChild`/`hazeEffect` 需要与 `haze`/`hazeSource` 处于同一绘制层级才能采样背景。

**结果**：抽屉与主内容不在同一层，导致 `liquidGlass` 采样不到主内容，只能显示 tint 色（深色 surface 50% 透明度），视觉上接近不透明黑块。

### P1：Haze API 已弃用

项目使用 Haze `1.7.2`，但代码仍在使用旧 API：

- `haze(state = ...)` → 已弃用，应改为 `hazeSource(state = ...)`
- `hazeChild(state = ..., style = ...)` → 已弃用，应改为 `hazeEffect(state = ..., style = ...)`

旧 API 在 1.7.2 中仍可编译，但行为可能与新版不一致。

### P2：AGSL shader 强制 alpha = 1.0

`RefractionShader.kt` 中：

```aglsl
half4 color = half4(colorR.r, colorG.g, colorB.b, 1.0);
```

alpha 被硬编码为 `1.0`，导致即使 haze 层本身是半透明的，经过 RenderEffect 后也变得不透明。

### P3：背景内容太暗，玻璃感难以察觉

深色模式下主内容区（EmptyState 或消息列表）本身以 `#1D1F24` 为主。即便 haze 正常工作，模糊暗色内容仍会看起来像暗色块。此外 `tintColor = surface.copy(alpha = 0.5f)` 过闷，进一步压暗了玻璃面板。

### P4：效果不是“全局”

根据项目日志，用户此前已反馈“液态玻璃并不是全局”。当前只有 `Composer` 和 `Sidebar` 是玻璃面板，主内容区（消息列表）无效果。如果设计目标是全局液态玻璃背景，需要在更多面板上应用 `liquidGlass`。

---

## 4. 具体修复建议

### 修复 1：把 ModalNavigationDrawer 换成自定义抽屉（P0）

这是最关键的一步。改为 `Box` + `AnimatedVisibility` 的自定义抽屉，使 Sidebar 和主内容处于同一绘制层级。

**参考实现方向**：

```kotlin
val drawerOpen by remember { derivedStateOf { drawerState.isOpen } }

Box(modifier = Modifier.fillMaxSize()) {
    // 主内容（haze source）
    Scaffold(...) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .hazeSource(state = hazeState)
        ) {
            // ...
        }
    }

    // 自定义抽屉 overlay
    AnimatedVisibility(
        visible = drawerOpen,
        enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
        exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it })
    ) {
        Row {
            ConversationSidebar(
                modifier = Modifier.fillMaxHeight(),
                hazeState = hazeState,
                // ...
            )
            // 可选：右侧点击关闭区域
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .clickable { scope.launch { drawerState.close() } }
            )
        }
    }
}
```

**注意**：需要自行处理抽屉拖拽关闭手势，或保留 `ModalNavigationDrawer` 但把 haze source 也放进 drawer 内容层（不推荐，更复杂）。

### 修复 2：迁移 Haze API（P1）

把以下文件中的旧 API 全部替换：

- `LiquidGlassModifier.kt`
- `ChatScreen.kt`
- `GlassPanel.kt`

```kotlin
// 旧
.modifier.haze(state = hazeState)
.modifier.hazeChild(state = hazeState, style = HazeStyle(...))

// 新
.modifier.hazeSource(state = hazeState)
.modifier.hazeEffect(state = hazeState, style = HazeStyle(...))
```

### 修复 3：修复 AGSL shader 的 alpha（P2）

修改 `RefractionShader.kt`：

```aglsl
// 旧
half4 color = half4(colorR.r, colorG.g, colorB.b, 1.0);

// 新：保留原内容 alpha
half4 color = half4(colorR.r, colorG.g, colorB.b, colorG.a);
```

可选：让边缘稍微更透，增强玻璃感：

```aglsl
float alphaBoost = 1.0 - edgeMask * 0.2;
half4 color = half4(colorR.r, colorG.g, colorB.b, colorG.a * alphaBoost);
```

### 修复 4：调整 Sidebar 的 glass 参数（P3）

当前 `tintColor = surface.copy(alpha = 0.5f)` 在深色模式下太闷。建议：

```kotlin
LiquidGlassConfig(
    distortion = 0.08f,
    chromaticAberration = 0.12f,
    specularStrength = 0.35f,
    tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f) // 降低不透明度
)
```

并确保 fallback 路径的 tint 也是深色低透明：

```kotlin
tint = HazeTint(
    tintColor.takeIf { it != Color.Transparent }
        ?: MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
)
```

### 修复 5：增强主内容区视觉背景（P3）

为验证玻璃效果是否生效，可临时把背景换成更明显的内容（例如品牌色网格、渐变图片）。验证通过后再调回 subtle 风格。

当前 `EmptyState` 已有呼吸渐变，但可能过弱。可考虑：
- 增加渐变颜色饱和度。
- 添加 subtle 背景纹理或模糊光斑。

### 修复 6：让消息列表区域也参与 glass 效果（P4）

如果目标是“全局液态玻璃”，考虑：

- 给 `TopAppBar` 和 `Composer` 保持 glass。
- 给 `ConversationList` 的消息气泡背景使用半透明或玻璃材质。
- 或者给整个聊天背景加一层 subtle 纹理/渐变，使玻璃面板有东西可折射。

### 修复 7：增加调参开关/调试标记（建议）

在 `Settings` 或开发者菜单里加：

- `AGSL 强制红屏测试`：shader 直接 `return half4(1,0,0,1)`，确认 RenderEffect 是否生效。
- `显示 haze source 边界`：临时给 haze source 区域加彩色边框，确认 Sidebar 能采样到它。

---

## 5. 推荐修复顺序

1. **把 `ModalNavigationDrawer` 换成自定义抽屉**（P0，最可能解决截图里的纯黑问题）。
2. **迁移 Haze API**（P1）。
3. **修复 shader alpha**（P2）。
4. **调低 Sidebar tint 不透明度并优化参数**（P3）。
5. **真机验证**，必要时加调参开关。

---

## 6. 验证标准

修复后，截图中抽屉背景应能：

- 隐约看到背后主内容的模糊轮廓。
- 在 EmptyState 有品牌色渐变时，抽屉边缘能折射出彩色边缘光。
- 选中态 `New Conversation` 不再像单调色块，而像一块悬浮的玻璃胶囊。

---

## 7. 附录：历史调试背景

根据项目 `memory/2026-07-31.md` 日志，Phase 5.7 已解决：

- 启动闪退（8 个根因，提交 `6096c5b`）。
- “无任何视觉效果”的架构性缺陷（`hazeChild` 拉背景 + `RenderEffect` 折射）。
- AGSL shader 是否执行的诊断（纯红测试、edgeMask 可视化、resolution 早退标记）。
- `resolution` 为 0 导致的早退（添加默认值 + `onSizeChanged`）。
- 色差过强（参数已大幅降低：distortion 0.3→0.1，chromaticAberration 1.2→0.15，specularStrength 0.8→0.4）。

当前剩余问题即本报告所列：抽屉层级隔离、API 弃用、shader alpha、全局感不足。
