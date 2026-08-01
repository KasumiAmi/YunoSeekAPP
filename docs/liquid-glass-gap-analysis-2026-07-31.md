# YunoSeekAPP 液态玻璃效果差距分析

> 生成时间：2026-07-31  
> 对比参考：lyricon（`C:\Users\Toyama Kasumi\Desktop\lyricon`）  
> 目标效果：图三 lyricon 底部导航栏的液态玻璃 pill

---

## 1. 当前 YunoSeekAPP 状态（基于新截图）

### 已做到的

从最新两张截图可以看出，项目已经：

1. **成功让抽屉产生背景模糊/半透明**：Sidebar 后能隐约看到聊天内容（“你好”气泡、Assistant 回复）。
2. **切换到自定义抽屉**：代码中已用 `Box` + `AnimatedVisibility` 替换 `ModalNavigationDrawer`，并迁移到 Haze 新 API（`hazeSource` / `hazeEffect`）。
3. **Shader 有基础折射、rim light、alpha 保留**：`RefractionShader.kt` 较之前版本已有改进，中心清晰、边缘有轻微曲面和 rim light。
4. **Composer 也有玻璃质感**：底部输入卡片有圆角、半透明、模糊和边框。

### 还存在的明显问题

1. **玻璃感仍然像“毛玻璃 + 一点点扭曲”**，缺少真正的透镜/液态感。
2. **Sidebar 文字与背后内容发生重叠/渲染层次问题**：图一中 `New Conversation` 文字似乎和后面聊天内容叠在一起，层级不干净。
3. **Markdown 渲染出现 `nullnullnull...` 乱码**：图二，这是独立 bug，但与“糙”的整体感受叠加。
4. **没有 shape-aware 的折射**：所有面板都是整面统一模糊/扭曲，不像 lyricon 那样只在圆角边缘产生强烈的折射带。
5. **缺少辅助视觉元素**：没有内阴影、外发光、 Bloom 高光、活力（vibrancy）处理、设备陀螺仪高光等。

---

## 2. lyricon 的实现拆解

lyricon 的液态玻璃不是单一 shader，而是一套**分层效果系统**。

### 2.1 核心文件

| 文件 | 作用 |
|---|---|
| `app/compose/liquid/Lens.kt` | **圆角矩形 SDF 折射 lens**，真正的“液态玻璃”核心 |
| `app/compose/liquid/Vibrancy.kt` | 饱和度/对比度提升，让折射内容更鲜艳 |
| `app/compose/liquid/InnerShadow.kt` | 内阴影，增加玻璃厚度/深度 |
| `app/compose/liquid/CombinedBackdrop.kt` | 把多个 backdrop 层叠起来作为采样源 |
| `app/compose/FloatingBottomBar.kt` | 实际使用 lens + vibrancy + highlight + innerShadow 的底部栏 |
| `app/compose/effect/BgEffectBackground.kt` | 动态渐变背景，给玻璃提供可折射的丰富内容 |

### 2.2 lyricon 的液态玻璃效果配方

以 `FloatingBottomBar`（LiquidGlass 模式）为例，一个 pill 形底栏由以下层次叠加：

```
1. 背景层（Base layer）
   ├── drawBackdrop(backdrop)
   ├── vibrancy()              # 饱和度 ×1.5
   ├── blur(4dp)               # 轻量模糊
   ├── lens(refractionHeight=24dp, refractionAmount=24dp)  # 圆角边缘折射
   ├── highlight(BloomStroke)  # 白色边缘辉光/镜面高光
   └── drawRect(containerColor @ 0.4 alpha)  # 半透明表面色

2. 选中指示器层（Active indicator pill）
   ├── drawBackdrop(combinedBackdrop)
   ├── lens(refractionHeight=10dp×press, refractionAmount=14dp×press, depthEffect=true, chromaticAberration=0.5)
   ├── highlight(重力感应旋转的 BloomStroke)
   ├── innerShadow(...)        # 按压时产生内凹阴影
   └── 半透明黑色/白色填充

3. 容器修饰
   ├── dropShadow(...)         # 悬浮投影
   └── 按压时 scale/velocity 形变动画
```

### 2.3 `Lens.kt` 的技术要点

这是 lyricon 液态玻璃的灵魂，与 YunoSeekAPP 当前 shader 的关键差异：

1. **Rounded-Rect SDF（有向距离场）**
   - 精确计算当前像素到圆角矩形边界的距离 `sd`。
   - 只在 **边缘折射带**（`refractionHeight` 控制的 rim band）内做折射，中心完全保持清晰。

2. **`circleMap` 曲线**
   ```aglsl
   float circleMap(float x) { return 1.0 - sqrt(1.0 - x * x); }
   ```
   - 让折射强度按圆弧曲线过渡，模拟真实透镜曲面。

3. **梯度方向折射**
   - 用 `gradSdRoundedRect` 计算边缘法线。
   - `refractedCoord = coord + d * grad`，折射方向始终沿形状边缘法向，而不是屏幕中心径向。

4. **7 光谱色差（可选）**
   - 当 `chromaticAberration > 0` 时，分别采样红、橙、黄、绿、青、蓝、紫 7 个偏移点，再按光谱权重混合。
   - 这比简单的 R/B 通道分离更像“棱镜分光”。

5. **`depthEffect`**
   - 在法线中加入向心分量，让角落处折射更强，产生“玻璃凸起”的立体感。

### 2.4 其他增强元素

| 元素 | 作用 |
|---|---|
| `vibrancy()` | 提升背景饱和度 1.5 倍，让模糊后的内容更鲜活 |
| `BloomStroke` Highlight | 白色边缘辉光，模拟玻璃表面反射 |
| 重力感应高光 | 根据手机陀螺仪改变高光方向，交互时更灵动 |
| `innerShadow` | 玻璃边缘内侧的阴影，产生厚度和嵌入感 |
| `dropShadow` | 整体悬浮投影 |
| 按压形变动画 | 缩放、速度形变，让玻璃有弹性 |
| 动态背景 `BgEffectBackground` | 流动的彩色渐变，给玻璃提供丰富的折射源 |

---

## 3. 差距量化评估

如果把“真正的液态玻璃”设为 100%，YunoSeekAPP 当前大约完成 **30%～40%**。

| 维度 | YunoSeekAPP | lyricon | 完成度 |
|---|---|---|---|
| 背景采样（haze/backdrop） | ✅ 已能采样 | ✅ | ~90% |
| 基础模糊/半透明 | ✅ | ✅ | ~90% |
| 边缘折射（lens） | ⚠️ 整面轻微扭曲 | ✅ 精确圆角 SDF 边缘折射 | ~30% |
| 色差/色散 | ⚠️ 简单 R/B 分离 | ✅ 7 光谱采样 | ~20% |
| 镜面高光/Bloom | ⚠️ 简单 specular | ✅ BloomStroke + 重力感应 | ~20% |
| 内阴影/深度 | ❌ | ✅ InnerShadow | 0% |
| 活力/饱和度增强 | ❌ | ✅ vibrancy | 0% |
| 动态按压/形变 | ❌ | ✅ 弹性动画 | 0% |
| 动态背景内容 | ❌ | ✅ BgEffectBackground | 0% |
| 整体质感 | 像毛玻璃 | 像 iOS 26 / visionOS 液态玻璃 | — |

**结论**：基础架构（haze + shader）已经跑通，但距离“真正液体玻璃”还差 **形状感知的折射、光谱色散、Bloom 高光、内阴影、活力、动态交互** 这一套组合拳。

---

## 4. 要达到 lyricon 水准的最小改动集

### 方案 A：直接引入 lyricon 同款 lens 系统（推荐）

把 lyricon 的 `liquid/` 目录（`Lens.kt`、`Vibrancy.kt`、`InnerShadow.kt`、`CombinedBackdrop.kt`）以及依赖的 `miuix blur` 相关 API 适配后迁移到 YunoSeekAPP。

**优点**：效果最接近参考图，代码已经验证。
**缺点**：需要引入或替换部分 blur 基础设施（lyricon 用 `top.yukonga.miuix.kmp.blur`，YunoSeekAPP 用 `dev.chrisbanes.haze`）。

### 方案 B：在现有 haze + AGSL 架构上强化 shader

如果不换库，可以逐步补齐：

1. **Shape-aware shader**：把当前整面 radial shader 改成接受 `cornerRadii` uniform，用 SDF 计算边缘，只在边缘做折射。
2. **7 光谱色散**：替换简单 R/B 分离，模仿 lyricon `ROUNDED_RECT_REFRACTION_WITH_DISPERSION_SHADER`。
3. **添加 Bloom/Specular**：在 `drawBackdrop`/`graphicsLayer` 后叠加白色边缘辉光（可用 Compose `drawBehind` + blur）。
4. **添加 innerShadow**：实现或引入 lyricon 的 `innerShadow`。
5. **添加 vibrancy**：在 shader 里提升饱和度/对比度。
6. **动态背景**：给 EmptyState 或聊天背景加缓慢流动的品牌色渐变，让玻璃有东西可折射。
7. **按压/倾斜高光**：给 Composer、选中项等加交互时的高光动画。

---

## 5. 优先级建议

1. **P0 - 修复层级/文字重叠 bug**：图一 `New Conversation` 和背后内容叠在一起，先保证玻璃面板内容层级正确。
2. **P0 - 修复 `nullnullnull` Markdown 乱码**：这是独立 bug，但严重影响质感。
3. **P1 - 引入 shape-aware lens**：这是从“毛玻璃”跃迁到“液态玻璃”的最大一步。
4. **P1 - 添加 Bloom + innerShadow**：立刻提升玻璃质感和厚度。
5. **P2 - 7 光谱色散 + vibrancy**：进一步接近 lyricon。
6. **P2 - 动态背景/交互高光**：锦上添花。

---

## 6. 给另一个模型的转述要点

如果你要把这个差距分析转给另一个模型修复，重点说这三点：

1. **“现在不是 shader 有没有运行的问题，而是 shader 形态不对。”** 当前 shader 做整面径向扭曲，真正的液态玻璃应该是 **只在圆角边缘按形状法线做透镜折射**。
2. **参考 lyricon 的 `Lens.kt`**，它的 SDF + `circleMap` + 梯度方向折射就是标准答案。
3. **液态玻璃不是单一效果**，需要 **折射 + 色散 + Bloom 高光 + 内阴影 + vibrancy + 动态背景** 一起作用。
