# 液态玻璃「还是怪怪的」形态诊断报告

> 背景：coding 模型已按参数报告把 sidebar 折射带收窄、blur 降低、加入 vibrancy/压暗/rim light/innerShadow，但用户反馈效果仍然怪异。本报告从「产品形态」角度分析根本原因，并提出可落地的替代方案。

---

## 一、当前代码已经做到位了

截至最新截图，`ConversationSidebar` 与 `RefractionShader` 已包含：

- `refractionHeight = 14.dp`、`refractionAmount = 10.dp`（已降）
- `blurRadius = 6.dp`（已降）
- AGSL shader 中：smoothstep 过渡、vibrancy 饱和度 1.3、压暗 15%、rim light 8%
- `innerShadow` 已接入（radius 10dp，黑色 12%）
- 自定义 drawer 与主内容同层，haze source/haze effect 架构正确

**技术层面已经没有明显错误。**

---

## 二、为什么还是觉得怪？

### 2.1 根本原因：侧边栏覆盖了「复杂内容」

液态玻璃（以及毛玻璃、亚克力）有一个基本前提：**背景内容要相对简单、有序，玻璃面板才会显得高级。**

 lyricon / iOS 26 的液态玻璃效果之所以好看，是因为它们通常覆盖在：
- 纯色或渐变壁纸
- 简单的图片/视频背景
- 大色块、少量文字的界面

而 YunoSeekAPP 的 sidebar 覆盖的是：
- 密集文字聊天记录（nullnullnull、markdown 示例、大段对话）
- 多个头像（圆形、高对比）
- 粉色/洋红色消息气泡
- 顶部 `YunoSeek` 标题、工具栏

这些内容被模糊+折射后，仍然具有高对比度和复杂形状。人眼会本能地尝试读取这些扭曲的文字和头像，结果玻璃面板看起来就像「蒙了一层脏膜」，而不是通透的材质。

### 2.2 侧边栏本身也是文字密集型

sidebar 里有：
- 标题「历史对话」
- 搜索框
- 档案 / Web 版 / Token: 0
- 多个「New Conversation」
- 用户头像和名称

玻璃背景中的扭曲文字 + sidebar 前景文字 = 视觉竞争，可读性天然差。

### 2.3 当前主题色（粉色/洋红）放大了问题

从截图看，界面整体是浅色模式，且 brandColor 为粉色/洋红。消息气泡、标题、选中态都带粉色。粉色是高饱和度颜色，被 vibrancy 提升、被 rim light 叠加后，会让玻璃区域呈现不均匀的粉斑，看起来像塑料或果冻，而不是冷冽的玻璃。

### 2.4 没有「玻璃应该有厚度的视觉锚点」

真正的玻璃/亚克力面板通常有：
- 明确的边缘高光
- 与背景之间的深度差
- 面板内部的微妙渐变

当前 sidebar 是一个完整的矩形，边缘只有 0.5dp 左右的白色边线，在复杂背景下几乎不可见，所以看起来像背景本身被扭曲，而不是一个悬浮的玻璃层。

---

## 三、推荐出路：不是继续调参，而是改变形态

### 方案 A：侧边栏回归「传统毛玻璃/半透明」，玻璃效果留给小面板（推荐）

这是 iOS 微信、Telegram、QQ 等 App 的选择：侧边栏不用强玻璃/折射，只用 subtle blur + 纯色半透明，保证可读性。把液态玻璃留给更适合的元素。

#### 具体改动

```kotlin
// ConversationSidebar.kt
Column(
    modifier = modifier
        .fillMaxHeight()
        .width(sidebarWidth)
        .background(
            if (isSystemInDarkTheme()) Color(0xCC1A1A1E) else Color(0xE6F5F5F7)
        )
        // 可选：极轻量 blur，不要折射
        .hazeEffect(
            state = hazeState,
            style = HazeStyle(
                blurRadius = 16.dp,
                tint = HazeTint(
                    if (isSystemInDarkTheme()) Color(0xCC1A1A1E) else Color(0xE6F5F5F7)
                )
            )
        )
        // 仅右侧边缘一条 subtle 高光，暗示玻璃厚度
        .border(0.5.dp, Color.White.copy(alpha = 0.06f), RectangleShape)
) { ... }
```

#### 液态玻璃保留给
- 底部 Composer 输入框
- 顶部 TopBar
- 选中态的消息气泡胶囊
- 设置/档案等小弹窗面板

这样：复杂内容区的 sidebar 可读性 OK，小面板上的玻璃效果因为背景相对简单（渐变/纯色），反而更出彩。

---

### 方案 B：给 sidebar 加「遮罩层」，让背后内容先变简单

如果坚持 sidebar 要用液态玻璃，需要先把背后的聊天内容压成「可折射但不抢戏」的状态。

#### 具体改动

1. 在 drawer 打开时，给主内容区加一层深色/浅色遮罩：

```kotlin
// ChatScreen.kt 的 scrim Box
Box(
    modifier = Modifier
        .fillMaxHeight()
        .weight(1f)
        .background(Color.Black.copy(alpha = 0.25f)) // 加暗 scrim
        .clickable { drawerOpen = false }
)
```

2. 让 sidebar 的 haze source 只采样被遮罩后的主内容。这样背景变暗、变简单，玻璃折射后不会脏。

3. 同时降低 sidebar tint alpha 到 0.18 左右，让它更通透。

**效果预期**：sidebar 后面是「模糊暗化的聊天界面」而不是「明亮清晰的聊天记录」，会立刻干净很多。

---

### 方案 C：把 sidebar 改成「浮层卡片」而不是全高抽屉

液态玻璃在小面积、圆角、悬浮的卡片上效果最好。可以把 sidebar 改为：
- 不是从左侧拉到全高
- 而是一个距屏幕边缘 12dp 的圆角浮层卡片（类似 iOS 控制中心）
- 高度约 60%～70%，宽度 260dp，圆角 28dp
- 背后主内容仍然可见但被暗化

这样玻璃材质感会强很多，因为：
- 圆角提供了明确的形态边界
- 小面积意味着背景内容更简单
- 悬浮感增强，不像贴了一层膜

```kotlin
Box(
    modifier = Modifier
        .padding(start = 12.dp, top = 60.dp, bottom = 60.dp)
        .width(260.dp)
        .clip(RoundedCornerShape(28.dp))
        .liquidGlass(
            hazeState = hazeState,
            shape = RoundedCornerShape(28.dp),
            config = LiquidGlassConfig(
                refractionHeight = 16.dp,
                refractionAmount = 12.dp,
                depthEffect = true,
                chromaticAberration = 0.08f,
                tintColor = surface.copy(alpha = 0.15f)
            )
        )
)
```

---

### 方案 D：彻底简化聊天主内容背景

如果目标是「全局液态玻璃」，需要让背景本身变成简单、高级的内容：
- 用渐变壁纸替代当前纯色背景
- 聊天消息气泡用更 subtle 的颜色（降低饱和度）
- 头像加轻微阴影/边框，减少零碎感

这样即使 sidebar 折射背景，看到的也是柔和的渐变和色块，而不是扭曲的文字。

---

## 四、最推荐的落地顺序

建议按以下顺序尝试，每一步都能看到明显变化：

### 第一步：给 scrim 加暗色遮罩（改动最小，见效最快）

在 `ChatScreen.kt` 里把右侧关闭区域的 `Color.Black.copy(alpha = 0.4f)` 改成覆盖整个主内容区的遮罩。注意：这个遮罩要在 haze source 之下或之上，需要测试。

更简单的方法：在 sidebar 的 hazeEffect 之前加一层局部暗化 tint，直接压暗采样到的背景。

### 第二步：侧边栏放弃强玻璃，改用 subtle 毛玻璃

把 sidebar 的 `liquidGlass` 换成普通 `hazeEffect` + 不透明背景色，立刻解决可读性问题。

### 第三步：把液态玻璃集中在 Composer 和 TopBar

这两个元素背景相对简单（主内容区或纯色），玻璃效果会更干净。

### 第四步：如果仍不满足，再试方案 C（浮层卡片）

---

## 五、一个关键判断

> 当前液态玻璃技术实现已经及格（60%～70%），但**应用场景选择错了**。
>
> 继续调 `refractionAmount`、`blurRadius`、`tint alpha` 只能让效果从「怪」变成「不那么怪」，很难变成「惊艳」。
>
> 真正的突破口是**减少 sidebar 背后的内容复杂度**，或者**把玻璃效果移到更适合的 UI 元素上**。

---

## 六、给 coding 模型的直接指令

如果希望立即改善观感，优先执行：

1. **在 `ChatScreen.kt` 的 scrim 上叠加暗色遮罩**，把主内容压暗到 60% 亮度。
2. **把 `ConversationSidebar` 的 `liquidGlass` 换成 `hazeEffect` + 纯色半透明背景**，不要折射。
3. **保留 `Composer` 的 `liquidGlass`**，但参数再保守一点：`refractionHeight=16dp`、`refractionAmount=12dp`。
4. **给 `ChatTopBar` 加与 Composer 同风格的 glass**，统一顶部和底部。
5. 截图验证后，再决定是否做方案 C 的浮层卡片 sidebar。

这样改完后，界面会从「复杂内容被扭曲的脏玻璃」变成「稳定可读的文字面板 + 精致的小面积玻璃元素」，整体质感会提升一个档次。
