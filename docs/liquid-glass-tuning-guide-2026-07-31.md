# 液态玻璃精调任务书

> 目标：把当前「有折射但不干净」的玻璃面板，进一步调校到接近 lyricon / iOS 26 Liquid Glass 的通透、边缘透镜感与可读性平衡。
> 依据：用户最新截图（18:28）+ 当前 `LiquidGlassModifier.kt` / `RefractionShader.kt` / `ConversationSidebar.kt` / `Composer.kt` 参数。

---

## 一、当前参数快照

### `ConversationSidebar.kt`（左侧抽屉）

```kotlin
.liquidGlass(
    hazeState = hazeState,
    shape = RoundedCornerShape(0.dp),
    config = LiquidGlassConfig(
        refractionHeight = 24.dp,
        refractionAmount = 24.dp,
        depthEffect = true,
        chromaticAberration = 0.15f,
        tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f)
    ),
    agslEnabled = agslEnabled
)
```

### `Composer.kt`（底部输入卡片）

```kotlin
.liquidGlass(
    hazeState = hazeState,
    shape = RoundedCornerShape(20.dp),
    config = LiquidGlassConfig(
        refractionHeight = 24.dp,
        refractionAmount = 24.dp,
        depthEffect = true,
        chromaticAberration = 0.15f,
        tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f)
    ),
    agslEnabled = agslEnabled
)
```

### `LiquidGlassModifier.kt` 内部 hazeEffect 基座

```kotlin
// AGSL 路径
HazeStyle(blurRadius = 12.dp, tint = HazeTint(tintColor))

// 降级路径
HazeStyle(blurRadius = 20.dp, tint = HazeTint(...))
```

---

## 二、从最新截图看到的问题

1. **折射/模糊过强**  
   背后主内容（头像、大标题文字）透过 sidebar 被扭曲得过于明显，甚至能看到 `YunoSeek` 标题透到搜索框区域，导致玻璃显脏、干扰阅读。

2. **面板整体偏乳白/粉白**  
   sidebar 看起来像一块磨砂亚克力，缺少通透感。核心原因是 hazeEffect `blurRadius = 12.dp` 偏大 + `tintColor alpha = 0.2f` 仍显闷。

3. **缺少高光与厚度层**  
   没有边缘 rim light、内阴影、Bloom，玻璃显得单薄，没有 lyricon 那种悬浮的「透镜」质感。

4. **色散在当前场景几乎不可见或过重**  
   `chromaticAberration = 0.15f` 在深色背景下可能表现为微弱的脏边，而不是精致彩虹边缘。

5. **直角 sidebar 与圆角 composer 质感不统一**  
   sidebar 使用 `RoundedCornerShape(0.dp)`，折射带沿着矩形边缘产生；composer 是 20dp 圆角。两者都没错，但参数完全照搬 lyricon 底栏的 `24dp / 24dp`，对全高 sidebar 来说折射带比例不同。

---

## 三、推荐参数（直接复制使用）

### 3.1 抽屉 `ConversationSidebar.kt`

```kotlin
.liquidGlass(
    hazeState = hazeState,
    shape = RoundedCornerShape(0.dp),
    config = LiquidGlassConfig(
        refractionHeight = 18.dp,      // 原 24 → 18，收窄折射带
        refractionAmount = 14.dp,      // 原 24 → 14，降低透镜扭曲强度
        depthEffect = true,            // 保留角落凸起感
        chromaticAberration = 0.08f,   // 原 0.15 → 0.08，微弱色散即可
        tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f) // 0.2 → 0.12
    ),
    agslEnabled = agslEnabled
)
```

同步修改 `LiquidGlassModifier.kt` 中 AGSL 路径的 hazeEffect 基座：

```kotlin
.hazeEffect(
    state = hazeState,
    style = HazeStyle(
        blurRadius = 8.dp,           // 原 12 → 8，降低底层模糊
        tint = HazeTint(tintColor)
    )
)
```

### 3.2 输入卡片 `Composer.kt`

圆角元素需要比直角更明显的折射带才显圆润，但同样要降总量：

```kotlin
.liquidGlass(
    hazeState = hazeState,
    shape = RoundedCornerShape(20.dp),
    config = LiquidGlassConfig(
        refractionHeight = 20.dp,      // 原 24 → 20
        refractionAmount = 16.dp,      // 原 24 → 16
        depthEffect = true,
        chromaticAberration = 0.10f,   // 原 0.15 → 0.10
        tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.14f)
    ),
    agslEnabled = agslEnabled
)
```

---

## 四、关键 Shader 微调

当前 `RefractionShader.kt` 在中心区域直接返回原内容，逻辑正确。但折射带的过渡曲线和 alpha 还有优化空间。

### 4.1 让折射带更柔和

在 `REFRACTION_AGSL` 的 `main` 中，当前用 `circleMap`：

```aglsl
float d = circleMap(1.0 - (-sd) / refractionHeight) * refractionAmount;
```

改为带平滑步进的曲线，让折射从边缘向中心衰减得更自然：

```aglsl
float t = 1.0 - (-sd) / refractionHeight;
t = t * t * (3.0 - 2.0 * t); // smoothstep
float d = circleMap(t) * refractionAmount;
```

### 4.2 保留玻璃透明度

当前 shader 返回的 `half4` 来自 `content.eval(...)`，alpha 基本保持原内容 alpha。若发现折射带不透明，可在末尾乘以轻微 alpha 衰减：

```aglsl
half4 final = content.eval(refractedCoord);
float alphaFade = 1.0 - t * 0.15; // 边缘最多减 15% 不透明度
return half4(final.rgb, final.a * alphaFade);
```

### 4.3 压暗折射背景以提升可读性

玻璃背后的内容如果太亮/对比度过高，会抢前景文字。在 shader 里对折射采样结果做一次亮度抑制（仅在 AGSL 路径）：

```aglsl
half4 final = content.eval(refractedCoord);
final.rgb *= 0.92; // 整体压暗 8%，让前景文字更突出
return final;
```

> 注意：此改动只影响折射带，中心清晰区域不受影响（因为中心早退）。

---

## 五、质感层补齐（下一步）

参数调好后，仍需叠加辅助层才能达到 lyricon 级别：

### 5.1 边缘 Rim Light（高优先级）

在 `liquidGlass` Modifier 之后给面板加一个半透明白色内发光边框：

```kotlin
.border(
    width = 1.dp,
    color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f),
    shape = shape
)
```

对圆角 composer，再加一层外侧柔和投影：

```kotlin
.shadow(
    elevation = 8.dp,
    shape = shape,
    ambientColor = Color.Black.copy(alpha = 0.15f),
    spotColor = Color.Black.copy(alpha = 0.10f)
)
```

### 5.2 内阴影 / Inner Shadow（中优先级）

代码注释里提到「GraphicsLayer.record API 在当前 Compose 版本签名不同」。如果暂时无法接入，可用一个叠加在上层的半透明渐变描边模拟：

```kotlin
Box(
    modifier = Modifier
        .matchParentSize()
        .border(
            width = 2.dp,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent
                )
            ),
            shape = shape
        )
)
```

### 5.3 顶部 Bar 与 Sidebar 质感统一

当前 `ChatTopBar` 用的是：

```kotlin
HazeStyle(blurRadius = 20.dp, tint = HazeTint(MaterialTheme.colorScheme.surface))
```

这会让 TopBar 变成不透明面板。建议也改用 `liquidGlass`，与 sidebar/composer 统一：

```kotlin
ChatTopBar(
    modifier = Modifier.liquidGlass(
        hazeState = hazeState,
        shape = RoundedCornerShape(0.dp),
        config = LiquidGlassConfig(
            refractionHeight = 16.dp,
            refractionAmount = 12.dp,
            depthEffect = false,
            chromaticAberration = 0f,
            tintColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.10f)
        ),
        agslEnabled = agslEnabled
    )
)
```

### 5.4 Vibrancy / 饱和度增强

lyricon 的 `Vibrancy.kt` 会让折射内容更「通透」。当前 shader 没有这一步。如需补齐，在折射采样后对 RGB 做轻微饱和度提升：

```aglsl
half3 luminanceWeights = half3(0.299, 0.587, 0.114);
float luminance = dot(final.rgb, luminanceWeights);
float saturationBoost = 1.08;
final.rgb = saturate(luminance + (final.rgb - luminance) * saturationBoost);
```

---

## 六、验证步骤

1. **先只改参数**（3.1 / 3.2），截图确认 sidebar 不再显脏、文字可读。
2. **再加 rim light / 边框**（5.1），确认玻璃厚度出来。
3. **再尝试 shader smoothstep + 压暗**（4.1 / 4.3），确认边缘过渡自然。
4. **最后考虑内阴影 / vibrancy**（5.2 / 5.4），避免一次改动过多难以定位问题。

---

## 七、预期效果

按以上参数调整后：

- 抽屉背景应呈现「隐约可见但不过分扭曲」的主内容。
- 搜索框、功能栏文字清晰，不被背景干扰。
- 面板边缘有细腻的透镜折射带，不再是整面均匀毛玻璃。
- 输入卡片顶部与侧边栏质感统一，都有淡淡的玻璃高光边框。
- 整体从「亚克力板」向「液态玻璃」再进一步。
