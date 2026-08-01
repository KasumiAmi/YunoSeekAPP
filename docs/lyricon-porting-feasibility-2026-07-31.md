# lyricon 液态玻璃移植可行性评估

> 背景：用户查看最新两张效果图后认为仍未达到理想形态，询问是否可直接移植 lyricon 项目的相关实现。本报告基于 lyricon 源码（`FloatingBottomBar.kt`、`liquid/Lens.kt`、`liquid/Vibrancy.kt`、`liquid/InnerShadow.kt`、`liquid/CombinedBackdrop.kt`）与 YunoSeekAPP 当前 Haze 架构进行对比分析。

---

## 一、最新两张截图暴露的问题

### 图 1（左侧抽屉打开）

- **主题色/背景过亮**：抽屉与主内容都呈现粉白色调，说明当前配色被 profile 主题色（粉色）主导，深色/浅色模式下的玻璃质感被冲淡。
- **折射内容过于抢眼**：头像、大标题「我有点讨厌自说自话…」、甚至顶部 `YunoSeek` 文字都清晰透到了 sidebar 里，导致玻璃像一层脏污的塑料膜。
- **缺少暗部压制**：背景内容没有被压暗/柔化，前景文字与背景内容对比度不足，可读性差。
- **没有边缘高光/内阴影**：侧边栏边缘与背景融为一体，没有厚度感和悬浮感。
- **右侧 scrim 过灰**：关闭遮罩颜色生硬，没有配合玻璃氛围。

### 图 2（聊天主界面）

- **TopBar 没有玻璃化**：顶部还是普通不透明背景，与底部输入框/侧边栏风格割裂。
- **消息气泡无玻璃质感**：普通粉色气泡，没有折射、没有厚度。
- **底部输入框玻璃感微弱**：圆角输入框看起来只是半透明，缺少透镜折射和 Bloom 高光。
- **全局氛围不统一**：只有 sidebar 在尝试玻璃效果，其他区域仍是传统 Material Design。

---

## 二、lyricon 的实现依赖什么？

lyricon 的液态玻璃不是纯自研 shader，而是建立在 **miuix-blur-android** 库（`top.yukonga.miuix.kmp:miuix-blur-android:0.9.3`）之上。其核心 API 包括：

| lyricon 使用的 API | 所属库 | 作用 |
|---|---|---|
| `Backdrop` / `rememberLayerBackdrop()` | miuix-blur | 背景采样源，类似 Haze 的 `HazeState` |
| `Modifier.drawBackdrop(...)` | miuix-blur | 把 backdrop 采样到当前组件并应用 effects |
| `BackdropEffectScope.blur()` | miuix-blur | 模糊背景 |
| `BackdropEffectScope.colorControls()` | miuix-blur | vibrancy：亮度/对比度/饱和度调整 |
| `BackdropEffectScope.runtimeShaderEffect()` | miuix-blur | 运行自定义 AGSL shader |
| `BackdropEffectScope.lens()` | lyricon 自研 | 圆角矩形 SDF 折射 |
| `Modifier.layerBackdrop()` | miuix-blur | 把某个子组件注册为独立 backdrop 层 |
| `Highlight` / `BloomStroke` / `LightSource` | miuix-blur | 动态边缘高光 |
| `rememberDeviceTilt()` | miuix-blur | 重力感应光源 |

**结论**：lyricon 的 `liquid/Lens.kt`、`Vibrancy.kt`、`InnerShadow.kt`、`CombinedBackdrop.kt` 虽然文件本身看起来独立，但 `Lens.kt` 和 `Vibrancy.kt` 的函数签名是 `BackdropEffectScope` 的扩展函数，**直接复制到 YunoSeekAPP 无法编译**。

---

## 三、直接移植 lyricon 的两条路径

### 路径 A：引入 miuix-blur，整体移植 lyricon 架构（效果最像 lyricon，改动最大）

#### 需要做的事

1. **新增依赖**
   在 `gradle/libs.versions.toml` 中加入：

   ```toml
   [versions]
   miuixBlur = "0.9.3"

   [libraries]
   miuix-blur = { module = "top.yukonga.miuix.kmp:miuix-blur-android", version.ref = "miuixBlur" }
   ```

   在 `app/build.gradle.kts` 中加入：

   ```kotlin
   implementation(libs.miuix.blur)
   ```

2. **把 lyricon 的 `liquid/` 目录整体复制到 YunoSeekAPP**
   路径建议：`app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/lyricon/`
   包含文件：
   - `Lens.kt`（SDF 折射 shader）
   - `Vibrancy.kt`（饱和度/对比度增强）
   - `InnerShadow.kt`（内阴影，此文件不依赖 miuix，可独立使用）
   - `CombinedBackdrop.kt`（组合 backdrop）

3. **重构 `ChatScreen.kt`：用 miuix Backdrop 替换 HazeState**

   当前：

   ```kotlin
   val hazeState = remember { HazeState() }
   Box(...) {
       Scaffold(...) {
           Box(Modifier.hazeSource(state = hazeState)) { ... }
       }
       ConversationSidebar(Modifier.liquidGlass(hazeState = hazeState, ...))
   }
   ```

   改为：

   ```kotlin
   import top.yukonga.miuix.kmp.blur.rememberBackdrop
   import top.yukonga.miuix.kmp.blur.drawBackdrop

   val backdrop = rememberBackdrop() // 或 rememberLayerBackdrop()
   Box(...) {
       Scaffold(...) {
           Box(Modifier.drawBackdrop(backdrop = backdrop, ...)) { ... }
       }
       ConversationSidebar(
           Modifier.drawBackdrop(
               backdrop = backdrop,
               shape = { RectangleShape },
               effects = {
                   vibrancy()
                   blur(8.dp.toPx(), 8.dp.toPx())
                   lens(refractionHeight = 18.dp.toPx(), refractionAmount = 14.dp.toPx())
               },
               onDrawSurface = { drawRect(containerColor) }
           )
       )
   }
   ```

4. **处理 miuix 主题冲突**
   lyricon 里大量调用 `MiuixTheme.colorScheme`，YunoSeekAPP 用的是 Material3 `MaterialTheme`。需要把 lyricon 里的颜色引用全部替换为 `MaterialTheme.colorScheme` 或自定义常量。

5. **处理 `FloatingBottomBar.kt` 的移植**
   这个文件 500+ 行，包含 DampedDragAnimation、InteractiveHighlight、选中态 pill、重力感应光源等。它高度依赖 miuix 的 `layerBackdrop`、`Highlight`、`BloomStroke`、`rememberDeviceTilt`。**不建议整体移植到 sidebar**，因为 sidebar 不是 tab bar，交互模型不同。但可以借鉴其「选中态 pill + 高光」思想，为 sidebar 的选中项做一个玻璃胶囊指示器。

#### 优点

- 效果最接近 lyricon（因为用的就是同一套 runtime 和 shader）。
- `vibrancy`、`BloomStroke`、`innerShadow` 等辅助层全部可用。
- 重力感应光源、按压形变等高级效果开箱即用。

#### 风险

- 引入第三方库 miuix-blur，与现有 Haze 功能重复。
- miuix-blur 可能与其他依赖或 Compose 版本有冲突，需要 Gradle 调优。
- 需要学习一套新的 `Backdrop` API，重构 `ChatScreen` 和 `Composer`。
- 包体积增加。

---

### 路径 B：保留 Haze，把 lyricon 的 shader + 质感层改写到现有架构（改动中等，效果可接近 80%）

这是**当前更推荐**的路径。YunoSeekAPP 已经用 Haze 的 `hazeEffect` + `RenderEffect` 实现了 lyricon 的 SDF 折射 lens，核心问题不是 shader 不存在，而是**辅助层缺失**和**参数过重**。

#### 需要做的事

1. **把 lyricon 的 `InnerShadow.kt` 直接复制过来**
   这个文件不依赖 miuix，只需要把包名改成 `asia.ownbangdream.yunoseek.ui.glass.innershadow`，即可给 sidebar、composer、选中项加内阴影。

2. **扩展 `RefractionShader.kt`，在 AGSL 里加入 vibrancy 色彩控制**
   lyricon 的 `vibrancy()` 本质就是：

   ```aglsl
   // brightness = 0, contrast = 1, saturation = 1.5
   half3 vibrancy(half3 color) {
       half3 luminanceWeights = half3(0.299, 0.587, 0.114);
       float luminance = dot(color, luminanceWeights);
       color = luminance + (color - luminance) * 1.5; // saturation
       // brightness 0 表示整体压暗？
       return color;
   }
   ```

   实际上 lyricon 的 `colorControls(brightness=0, contrast=1, saturation=1.5)` 会让背景更饱和、更暗（在 dark mode 下）。对应到 shader：

   ```aglsl
   final.rgb = saturate(luminance + (final.rgb - luminance) * 1.5);
   final.rgb *= 0.88; // 压暗，提升前景可读性
   ```

3. **在 shader 中加入边缘 Bloom 高光**
   不需要 miuix 的 `Highlight`，可以在 SDF 折射带外缘根据 `sd` 计算一个 white rim：

   ```aglsl
   float rim = 1.0 - (-sd) / refractionHeight;
   rim = pow(rim, 2.0);
   final.rgb += half3(1.0) * rim * 0.08; // 8% 白色边缘光
   ```

4. **给 sidebar 加一个 subtle 外侧投影 + 白色边框**
   用 Compose 原生 Modifier：

   ```kotlin
   Modifier
       .shadow(8.dp, RectangleShape, ambientColor = Color.Black.copy(0.15f), spotColor = Color.Black.copy(0.10f))
       .border(0.5.dp, Color.White.copy(alpha = 0.08f), RectangleShape)
   ```

5. **把 TopBar 也玻璃化**
   当前 `ChatTopBar` 用的是 `hazeEffect` + `HazeTint(MaterialTheme.colorScheme.surface)`，这是不透明效果。应改为与 sidebar 相同的 `liquidGlass`。

6. **把消息气泡也加一层 subtle glass**
   不需要很强的折射，只需 `hazeEffect` + 低透明度 tint + 白色边框即可统一氛围。

#### 优点

- 不引入新库，避免依赖冲突和包体积增加。
- 架构变动小，现有 `HazeState`、`hazeSource`、`hazeEffect` 继续可用。
- 风险低，可逐步迭代。

#### 缺点

- 无法直接复用 miuix 的 `layerBackdrop`、`Highlight`、`rememberDeviceTilt` 等高级效果。
- 重力感应光源、Bloom 高级高光需要手写 shader 模拟，效果可能略逊。

---

## 四、为什么不建议直接复制 lyricon 文件？

| lyricon 文件 | 能否直接复制 | 原因 |
|---|---|---|
| `Lens.kt` | ❌ 不能直接复制 | 函数是 `BackdropEffectScope.lens()`，依赖 miuix-blur 的 `runtimeShaderEffect` 和 `downscaleFactor` |
| `Vibrancy.kt` | ❌ 不能直接复制 | 函数是 `BackdropEffectScope.vibrancy()`，依赖 miuix-blur 的 `colorControls` |
| `InnerShadow.kt` | ✅ 可以复制 | 纯 Compose GraphicsLayer 实现，不依赖 miuix |
| `CombinedBackdrop.kt` | ❌ 不能直接复制 | 依赖 miuix-blur 的 `Backdrop` 接口 |
| `FloatingBottomBar.kt` | ❌ 不能直接复制 | 500+ 行，重度依赖 miuix 的 layerBackdrop、Highlight、BloomStroke、device tilt，且交互模型是 tab bar，不适合 sidebar |

**直接复制文件不可行，但复制「思想」和「部分不依赖 miuix 的代码」可行。**

---

## 五、推荐方案

**推荐路径 B（保留 Haze + 补齐 lyricon 质感层）**，理由：

1. YunoSeekAPP 已经把 lyricon 的 SDF lens shader 移植到了 Haze 架构上（`RefractionShader.kt` 与 `Lens.kt` 的 shader 几乎一致），核心折射已经跑通。
2. 当前主要差距不在「有没有折射」，而在**参数过重 + 缺少辅助层**。补齐 vibrancy、压暗、rim light、inner shadow、TopBar 统一即可大幅提升。
3. 引入 miuix-blur 需要重构架构，对于当前项目来说边际收益不高，且可能带来兼容性问题。

如果用户**坚持要 100% lyricon 效果**，再考虑路径 A。

---

## 六、具体下一步行动清单

按优先级排序：

1. **立刻降低 sidebar 折射强度**（效果最好、风险最低）
   - `refractionHeight` 24dp → 14dp
   - `refractionAmount` 24dp → 10dp
   - `blurRadius` 12dp → 6dp
   - `tintColor alpha` 0.2f → 0.12f
   - 在 shader 中对折射采样结果 `*= 0.85` 压暗背景

2. **给 shader 加 vibrancy + rim light**（质感跃迁）
   - 饱和度提升到 1.3
   - 边缘加 6% 白色 rim light
   - 中心区域保持清晰

3. **引入 `InnerShadow.kt`（复制自 lyricon）**
   - 给 sidebar 边缘加 1px 白色内发光
   - 给 composer 加 subtle 内阴影

4. **TopBar 也玻璃化**
   - 把 `hazeEffect` 的 `HazeTint(surface)` 改为 `liquidGlass`

5. **消息气泡 subtle glass**
   - 仅对 AI/用户气泡加低强度 hazeEffect + 白色边框

6. **（可选）引入 miuix-blur 走路径 A**
   - 如果路径 B 做到头仍不满意，再评估引入 miuix。

---

## 七、一句话结论

**不能直接复制 lyricon 文件**，因为 lyricon 的液态玻璃建立在 miuix-blur 的 `Backdrop` 架构上，与 YunoSeekAPP 的 Haze 架构不兼容。但 **lyricon 的核心 shader 和不依赖 miuix 的 `InnerShadow.kt` 可以借鉴**。当前最划算的做法是**保留 Haze，降低折射参数，补齐 vibrancy、rim light、inner shadow，并把 TopBar/气泡统一玻璃化**，这样可以用最小改动接近 lyricon 的 80% 效果。
