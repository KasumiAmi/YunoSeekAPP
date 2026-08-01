# UI Refinements Implementation Plan (2026-08-01)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复 7 项 UI 改进（呼吸光斑/Sidebar/Composer 开关/附件菜单/IME/降级模糊/设置页 MD3）

**Architecture:** 新增 `Modifier.blurGlass`（miuix drawBackdrop + blur-only，无折射）作为 `liquidGlass` 的降级搭档；三档玻璃策略统一（TopBar/Composer 开关切换，Sidebar 永远 blur-only）；设置页对齐 MD3 规范（两行 ListItem + AlertDialog 选择 + M3 TopAppBar + token 颜色）。

**Tech Stack:** Kotlin, Jetpack Compose, Material3, miuix-blur 0.9.3, Robolectric, AssertJ

**Spec:** docs/superpowers/specs/2026-08-01-ui-refinements-design.md

---

## File Structure

| 文件 | 改动 | Task |
|---|---|---|
| LiquidGlassModifier.kt | 新增 `Modifier.blurGlass` | 1 |
| GlassConfig.kt | 注释修正 | 1 |
| ChatScreen.kt（EmptyState） | 删呼吸光斑 + 背景渐变固定 | 2 |
| Splash.kt | 删呼吸光斑 + 浅色中段色加深 | 3 |
| ConversationSidebar.kt | 删 agslEnabled 分支，统一 blurGlass | 4 |
| ChatScreen.kt（ChatTopBar + Composer 调用） | TopBar fallback 改 blurGlass + Composer 传 agslEnabled + Sidebar 移除 agslEnabled | 4, 5 |
| Composer.kt | 加 agslEnabled + blurGlass fallback + 附件菜单去 border + border 上移 | 5, 6 |
| AndroidManifest.xml + ChatScreen.kt | IME 排查 | 7 |
| SettingsViewModel.kt | 加 setThemeMode/setLocale | 8 |
| Translations.kt | 7 desc + 主题/语言可读名 + back × 4 语言 | 8 |
| SettingsScreen.kt | 重写（M3 TopAppBar + 两行 ListItem + AlertDialog） | 9 |
| SettingsViewModelTest.kt | setThemeMode/setLocale 测试 | 8 |

---

## 编译/测试命令（PowerShell，用户名含空格需 TMP 前缀）

```powershell
# 编译
$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin
# 单元测试
$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest
# Debug APK
$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat assembleDebug
```

工作目录：`c:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP`

---

## Task 1: 新增 Modifier.blurGlass（基础设施）

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/LiquidGlassModifier.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfig.kt`

### Step 1: 在 LiquidGlassModifier.kt 新增 blurGlass 函数

在 [LiquidGlassModifier.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/LiquidGlassModifier.kt) 末尾（`liquidGlass` 函数之后）追加：

```kotlin
/**
 * 普通高斯模糊 Modifier（miuix drawBackdrop + blur-only，无 vibrancy/lens 折射）。
 *
 * 作为 liquidGlass 的降级搭档：关闭液态玻璃开关 / API<33 / Sidebar（折射不美观）时使用。
 * 保留 ForceOpaque shader（blur 仍需 alpha 除法保护，否则边缘方块问题复现）。
 *
 * @param backdrop miuix Backdrop（与 liquidGlass 共享同一源）
 * @param shape 面板形状
 * @param blurRadius 模糊半径（默认 8dp）
 * @param containerColor 表面色（半透明）
 */
@Composable
fun Modifier.blurGlass(
    backdrop: Backdrop,
    shape: CornerBasedShape,
    blurRadius: Dp = 8.dp,
    containerColor: Color = Color.Transparent,
): Modifier {
    val density = this.let { androidx.compose.ui.platform.LocalDensity.current }
    val fillColor = MaterialTheme.colorScheme.surface

    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            runtimeShaderEffect(
                key = "ForceOpaque",
                shaderString = """
                    uniform shader child;
                    uniform float4 fillColor;
                    half4 main(float2 xy) {
                        half4 c = child.eval(xy);
                        if (c.a < 0.001) return half4(fillColor);
                        return half4(c.rgb / c.a, 1.0);
                    }
                """,
                uniformShaderName = "child",
            ) {
                setFloatUniform("fillColor", fillColor.red, fillColor.green, fillColor.blue, 1f)
            }
            blur(with(density) { blurRadius.toPx() }, with(density) { blurRadius.toPx() })
            // 不调用 vibrancy() / lens() — 仅 blur，无折射
        },
        onDrawSurface = {
            if (containerColor != Color.Transparent) {
                drawRect(containerColor)
            }
        },
    )
}
```

- [ ] **Step 1 完成**

### Step 2: 修正 GlassConfig.kt 注释

[GlassConfig.kt:29-34](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfig.kt) 的 `isAgslEnabled` 函数注释，将 KDoc 第三段：

```kotlin
 * - 液态玻璃开关关闭：始终禁用（降级为高斯模糊）
 * - 液态玻璃开关开启：API 33+ 启用 AGSL 折射，API < 33 降级为高斯模糊（无折射）
```

改为：

```kotlin
 * - 液态玻璃开关关闭：始终禁用（降级为 miuix blur-only，无折射，调用方用 Modifier.blurGlass）
 * - 液态玻璃开关开启：API 33+ 启用 AGSL 折射，API < 33 降级为 blur-only（无折射）
```

- [ ] **Step 2 完成**

### Step 3: 编译验证

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3 完成**

### Step 4: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/LiquidGlassModifier.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassConfig.kt
git commit -m "feat(glass): add Modifier.blurGlass for blur-only fallback (no refraction)"
```

- [ ] **Step 4 完成**

---

## Task 2: 改进 1 — EmptyState 去呼吸光斑 + 背景渐变固定

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`（EmptyState 函数 445-572 行）

### Step 1: 删除 EmptyState 的呼吸光斑相关代码

在 [ChatScreen.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 的 `EmptyState` 函数内：

**删除以下代码块**（约 453-472 行）：

```kotlin
    // Breathing ambient opacity (0.3 ↔ 0.6 over 6s, reversed)
    val transition = rememberInfiniteTransition(label = "ambient")
    val ambientOpacity by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientOpacity"
    )

    // Brand color for alpha blending — built from RGB (no alpha) per spec
    val ambientColor = profile?.themeColorRgb?.let { (r, g, b) ->
        Color(r, g, b)
    } ?: Color(
        (brandColor.red * 255).toInt(),
        (brandColor.green * 255).toInt(),
        (brandColor.blue * 255).toInt()
    )
```

**同时删除文件顶部不再使用的 import**（若仅 EmptyState 用）：
- `androidx.compose.animation.core.RepeatMode`
- `androidx.compose.animation.core.animateFloat`
- `androidx.compose.animation.core.infiniteRepeatable`
- `androidx.compose.animation.core.rememberInfiniteTransition`
- `androidx.compose.animation.core.tween`

> ⚠️ 注意：`tween` 可能在文件其他地方（如 AnimatedVisibility）使用，删除前用 Grep 确认。`rememberInfiniteTransition`/`animateFloat`/`infiniteRepeatable`/`RepeatMode` 若仅 EmptyState 用则删。

- [ ] **Step 1 完成**

### Step 2: 背景渐变改固定 surface 色

将 EmptyState 的 `Box` modifier 背景（约 483-494 行）：

```kotlin
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ambientColor.copy(alpha = 0.3f * ambientOpacity),
                        Color.Transparent,
                        ambientColor.copy(alpha = 0.15f * ambientOpacity)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
```

改为：

```kotlin
    val surfaceColor = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = 0.15f),
                        Color.Transparent,
                        surfaceColor.copy(alpha = 0.08f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
```

- [ ] **Step 2 完成**

### Step 3: 编译验证

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin`
Expected: BUILD SUCCESSFUL（若有 unused import 警告，按 Step 1 提示清理）

- [ ] **Step 3 完成**

### Step 4: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
git commit -m "fix(ui): remove breathing ambient in EmptyState, use fixed surface gradient"
```

- [ ] **Step 4 完成**

---

## Task 3: 改进 1 — Splash 去呼吸光斑 + 浅色中段色加深

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt`

### Step 1: 删除 Splash 的呼吸光斑

在 [Splash.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt)：

**删除**第 81-90 行的 `ambientOpacity` infiniteTransition：

```kotlin
    // 呼吸光斑：ambientOpacity 0.2 ↔ 0.5，1500ms easeInOut
    val ambientOpacity by rememberInfiniteTransition(label = "ambient").animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientOpacity"
    )
```

**删除**第 105-110 行的 `brandSpotBrush`：

```kotlin
    // 主题色光斑叠加：[brand 0.3, transparent, brand 0.15]，alpha 由 ambientOpacity 驱动
    val brandSpotBrush = remember(brand) {
        Brush.verticalGradient(
            listOf(brand.copy(alpha = 0.3f), Color.Transparent, brand.copy(alpha = 0.15f))
        )
    }
```

**删除**第 146-152 行的主题色光斑叠加 Box：

```kotlin
        // 主题色光斑叠加（呼吸驱动）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(brandSpotBrush)
                .alpha(ambientOpacity)
        )
```

- [ ] **Step 1 完成**

### Step 2: 浅色模式中段色加深

将第 98-103 行的 `backgroundBrush`：

```kotlin
    val backgroundBrush = remember(isDark) {
        val top = if (isDark) Color(0xFF1D1F24) else Color(0xFFF5F6F8)
        val mid = if (isDark) Color(0xFF2A2D35) else Color(0xFFE8E9EC)
        val bottom = if (isDark) Color(0xFF1D1F24) else Color(0xFFF5F6F8)
        Brush.verticalGradient(listOf(top, mid, bottom))
    }
```

改为（浅色 mid 从 #E8E9EC 加深到 #DDE0E5）：

```kotlin
    val backgroundBrush = remember(isDark) {
        val top = if (isDark) Color(0xFF1D1F24) else Color(0xFFF5F6F8)
        val mid = if (isDark) Color(0xFF2A2D35) else Color(0xFFDDE0E5)
        val bottom = if (isDark) Color(0xFF1D1F24) else Color(0xFFF5F6F8)
        Brush.verticalGradient(listOf(top, mid, bottom))
    }
```

- [ ] **Step 2 完成**

### Step 3: 清理不再使用的 import

删除 Splash.kt 顶部不再使用的 import（用 Grep 确认是否仅此处用）：
- `androidx.compose.animation.core.RepeatMode`
- `androidx.compose.animation.core.animateFloat`
- `androidx.compose.animation.core.infiniteRepeatable`
- `androidx.compose.animation.core.rememberInfiniteTransition`

> `tween`/`FastOutSlowInEasing` 在入场动画仍用，保留。

- [ ] **Step 3 完成**

### Step 4: 编译验证

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4 完成**

### Step 5: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/Splash.kt
git commit -m "fix(ui): remove breathing spot in Splash, deepen light mid gradient color"
```

- [ ] **Step 5 完成**

---

## Task 4: 改进 2 — Sidebar 统一 blurGlass + TopBar fallback 改 blurGlass

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`（ChatTopBar + Sidebar 调用处）

### Step 1: ConversationSidebar 统一 blurGlass，移除 agslEnabled 参数

在 [ConversationSidebar.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt)：

**函数签名**（第 71-90 行）删除 `agslEnabled: Boolean,` 参数：

```kotlin
@Composable
fun ConversationSidebar(
    conversations: List<ConversationEntity>,
    selectedConversationId: String?,
    searchQuery: String,
    onSearch: (String) -> Unit,
    onSelect: (String) -> Unit,
    onNewChat: () -> Unit,
    onPin: (String, Boolean) -> Unit,
    onArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    brandColor: Color,
    profileAvatar: String?,
    profileName: String?,
    onSettings: () -> Unit,
    onOpenArchive: () -> Unit = {},
    onOpenWebVersion: () -> Unit = {},
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    modifier: Modifier = Modifier
) {
```

**替换 glassModifier**（第 99-123 行）：

```kotlin
    val sidebarBorder = if (isDark) Color(0x14FFFFFF) else Color(0x14000000)

    // Sidebar 永远 blur-only（液态玻璃折射在抽屉全高面板不美观）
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

**import 调整**：删除 `import asia.ownbangdream.yunoseek.ui.glass.LiquidGlassConfig` 和 `import asia.ownbangdream.yunoseek.ui.glass.liquidGlass`，新增 `import asia.ownbangdream.yunoseek.ui.glass.blurGlass`。

- [ ] **Step 1 完成**

### Step 2: ChatScreen.kt 调用处移除 agslEnabled

在 [ChatScreen.kt:257-287](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 的 `ConversationSidebar(...)` 调用，删除 `agslEnabled = agslEnabled,` 一行。

- [ ] **Step 2 完成**

### Step 3: ChatTopBar fallback 改 blurGlass

在 [ChatScreen.kt:328-350](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 的 `capsuleModifier`：

```kotlin
    val capsuleModifier = if (agslEnabled) {
        Modifier
            .shadow(2.dp, capsuleShape)
            .liquidGlass(
                backdrop = backdrop,
                shape = capsuleShape,
                config = LiquidGlassConfig(
                    refractionHeight = 15.dp,
                    refractionAmount = 12.dp,
                    blurRadius = 4.dp,
                    depthEffect = false,
                    chromaticAberration = 0f,
                ),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
            .border(1.5.dp, capsuleBorder, capsuleShape)
    } else {
        Modifier
            .shadow(2.dp, capsuleShape)
            .clip(capsuleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.75f else 0.85f))
            .border(1.5.dp, capsuleBorder, capsuleShape)
    }
```

`else` 分支改为 `blurGlass`：

```kotlin
    } else {
        Modifier
            .shadow(2.dp, capsuleShape)
            .blurGlass(
                backdrop = backdrop,
                shape = capsuleShape,
                blurRadius = 8.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            )
            .border(1.5.dp, capsuleBorder, capsuleShape)
    }
```

**import 调整**：ChatScreen.kt 顶部新增 `import asia.ownbangdream.yunoseek.ui.glass.blurGlass`。

- [ ] **Step 3 完成**

### Step 4: 编译验证

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4 完成**

### Step 5: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
git commit -m "fix(ui): Sidebar always blur-only, TopBar fallback uses blurGlass instead of solid color"
```

- [ ] **Step 5 完成**

---

## Task 5: 改进 3+6 — Composer 加 agslEnabled + blurGlass fallback

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`（Composer 调用处）

### Step 1: Composer 函数签名加 agslEnabled

在 [Composer.kt:69-84](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt) 的 `Composer` 函数签名，在 `backdrop` 参数前加 `agslEnabled: Boolean,`：

```kotlin
@Composable
fun Composer(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    isStreaming: Boolean,
    reasoningEnabled: Boolean,
    webSearchEnabled: Boolean,
    onToggleReasoning: () -> Unit,
    onToggleWebSearch: () -> Unit,
    brandColor: Color,
    brandContrast: Color = Color.White,
    modifier: Modifier = Modifier,
    agslEnabled: Boolean,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
) {
```

- [ ] **Step 1 完成**

### Step 2: Column modifier 按开关分支

将 [Composer.kt:113-131](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt) 的 Column modifier：

```kotlin
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(2.dp, cardShape)
            .liquidGlass(
                backdrop = backdrop,
                shape = cardShape,
                config = LiquidGlassConfig(
                    refractionHeight = 20.dp,
                    refractionAmount = 16.dp,
                    blurRadius = 4.dp,
                    depthEffect = false,
                    chromaticAberration = 0f,
                ),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
    ) {
```

改为：

```kotlin
    val cardModifier = if (agslEnabled) {
        Modifier
            .shadow(2.dp, cardShape)
            .liquidGlass(
                backdrop = backdrop,
                shape = cardShape,
                config = LiquidGlassConfig(
                    refractionHeight = 20.dp,
                    refractionAmount = 16.dp,
                    blurRadius = 4.dp,
                    depthEffect = false,
                    chromaticAberration = 0f,
                ),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )
    } else {
        Modifier
            .shadow(2.dp, cardShape)
            .blurGlass(
                backdrop = backdrop,
                shape = cardShape,
                blurRadius = 8.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
            )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .then(cardModifier)
    ) {
```

**import 调整**：Composer.kt 顶部新增 `import asia.ownbangdream.yunoseek.ui.glass.blurGlass`。

- [ ] **Step 2 完成**

### Step 3: ChatScreen.kt 调用处传 agslEnabled

在 [ChatScreen.kt:212-232](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 的 `Composer(...)` 调用，在 `backdrop = backdrop,` 前加 `agslEnabled = agslEnabled,`：

```kotlin
        Composer(
            text = composerText,
            onTextChange = { composerText = it },
            onSend = {
                if (composerText.isNotBlank()) {
                    viewModel.sendMessage(composerText.trim())
                    composerText = ""
                }
            },
            onStop = viewModel::stopStreaming,
            isStreaming = uiState.isStreaming,
            reasoningEnabled = uiState.reasoningEnabled,
            webSearchEnabled = uiState.webSearchEnabled,
            onToggleReasoning = { viewModel.toggleReasoning() },
            onToggleWebSearch = { viewModel.toggleWebSearch() },
            brandColor = brandColor,
            agslEnabled = agslEnabled,
            backdrop = backdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
        )
```

- [ ] **Step 3 完成**

### Step 4: 编译验证

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4 完成**

### Step 5: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
git commit -m "fix(ui): Composer respects liquidGlass toggle, fallback uses blurGlass"
```

- [ ] **Step 5 完成**

---

## Task 6: 改进 4 — 附件菜单统一延续卡片（去双线 + 通透度对齐）

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt`

### Step 1: input card 的 border 上移到 Column 外层

在 [Composer.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt)（Task 5 改后的状态），将 Column modifier 末尾加 border：

```kotlin
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .then(cardModifier)
            .border(1.5.dp, cardBorder, cardShape)
    ) {
```

然后 input card Box（第 134-140 行）删除自己的 border：

```kotlin
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
        ) {
```

- [ ] **Step 1 完成**

### Step 2: 附件菜单去掉独立 border + 圆角对齐 + 去掉纯色背景

将 [Composer.kt:309-319](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt) 的附件菜单 Row modifier：

```kotlin
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(sheetBg)
                    .border(1.dp, sheetBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
```

改为（圆角 16dp→20dp，去掉 background 与 border）：

```kotlin
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
```

- [ ] **Step 2 完成**

### Step 3: 清理不再使用的变量

删除 [Composer.kt:103-109](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt) 的 `sheetBg`/`sheetBorder` 变量（不再使用）：

```kotlin
    // Attachment sheet uses the same style as the card but at 0.92 alpha.
    val sheetBg = if (isDark) {
        Color(0x1E1E24).copy(alpha = 0.92f)
    } else {
        Color(0xFFFFFF).copy(alpha = 0.92f)
    }
    val sheetBorder = cardBorder
```

> ⚠️ `cardBorder` 仍在 Column border 使用，保留。仅删 sheetBg/sheetBorder。

- [ ] **Step 3 完成**

### Step 4: 编译验证

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4 完成**

### Step 5: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/Composer.kt
git commit -m "fix(ui): attachment sheet shares card border+gradient, remove double vertical lines"
```

- [ ] **Step 5 完成**

---

## Task 7: 改进 5 — IME 上抬过度排查（systematic-debugging）

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt`

> 本任务需真机验证。每步只改一处，真机测 IME 弹出后 Composer 位置。验证标准：Composer 底边紧贴 IME 顶部，无多余空白。

### Step 1: AndroidManifest 显式 windowSoftInputMode=adjustResize

在 [AndroidManifest.xml:26-29](../../../app/src/main/AndroidManifest.xml) 的 `<activity>` 标签加 `android:windowSoftInputMode="adjustResize"`：

```xml
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.YunoSeek"
            android:windowSoftInputMode="adjustResize">
```

- [ ] **Step 1 完成**

### Step 2: 编译 + 真机验证（方案 A）

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat assembleDebug`
安装到真机，进入聊天页，点击输入框唤起 IME，观察 Composer 位置。

**判断**：
- 若 Composer 底边紧贴 IME 顶部 → ✅ 修复，跳到 Step 6
- 若仍中部靠上（双倍抬高）→ 继续 Step 3

- [ ] **Step 2 完成**

### Step 3: Composer modifier 改 windowInsetsPadding(WindowInsets.ime)

在 [ChatScreen.kt:229-232](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt) 的 Composer modifier：

```kotlin
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
```

改为：

```kotlin
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.ime)
```

**import**：ChatScreen.kt 顶部加 `import androidx.compose.foundation.layout.windowInsetsPadding`（`WindowInsets` 已 import）。

- [ ] **Step 3 完成**

### Step 4: 编译 + 真机验证（方案 B）

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat assembleDebug`
真机验证 IME 弹出后 Composer 位置。

**判断**：
- 紧贴 IME 顶部 → ✅ 修复，跳到 Step 6
- 仍双倍 → 继续 Step 5

- [ ] **Step 4 完成**

### Step 5: AndroidManifest 改 adjustNothing（方案 C）

将 AndroidManifest 的 `android:windowSoftInputMode="adjustResize"` 改为：

```xml
            android:windowSoftInputMode="adjustNothing">
```

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat assembleDebug`
真机验证。

> 若三方案均未修复，回退 Step 1 改动（删除 windowSoftInputMode 属性）+ Step 3 改回 `imePadding()`，并记录现象到 memory，转入 systematic-debugging 深入排查（怀疑 EmptyState 无 imePadding 导致视觉错位，或 Scaffold padding 重复消费）。

- [ ] **Step 5 完成**

### Step 6: 提交（采用生效的方案）

根据实际生效的方案，提交对应文件。若方案 A 生效：

```powershell
git add app/src/main/AndroidManifest.xml
git commit -m "fix(ui): explicit windowSoftInputMode=adjustResize to prevent IME double-padding"
```

若方案 B 生效：

```powershell
git add app/src/main/AndroidManifest.xml app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
git commit -m "fix(ui): use windowInsetsPadding(ime) instead of imePadding to avoid double IME consumption"
```

若方案 C 生效：

```powershell
git add app/src/main/AndroidManifest.xml app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
git commit -m "fix(ui): windowSoftInputMode=adjustNothing + Compose imePadding for single IME consumption"
```

- [ ] **Step 6 完成**

---

## Task 8: 改进 7-A — SettingsViewModel 加 setThemeMode/setLocale + i18n 条目

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModelTest.kt`

### Step 1: 写 setThemeMode/setLocale 测试（TDD）

在 [SettingsViewModelTest.kt](../../../app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModelTest.kt) 的 `toggleLiquidGlass` 测试之后追加：

```kotlin
    @Test
    fun `setThemeMode directly sets the given mode`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(themeMode = ThemeMode.SYSTEM)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.setThemeMode(ThemeMode.DARK); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.themeMode).isEqualTo(ThemeMode.DARK)
    }

    @Test
    fun `setLocale directly sets the given locale`() = runTest(dispatcher) {
        fakeRepo.settings.value = Settings(locale = Locale.ZH_CN)
        val vm = SettingsViewModel(fakeRepo)
        advanceUntilIdle()
        vm.setLocale(Locale.JA_JP); advanceUntilIdle()
        assertThat(fakeRepo.settings.value.locale).isEqualTo(Locale.JA_JP)
    }
```

- [ ] **Step 1 完成**

### Step 2: 运行测试确认失败

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest --tests "*SettingsViewModelTest*"`
Expected: FAIL，"Unresolved reference: setThemeMode"

- [ ] **Step 2 完成**

### Step 3: SettingsViewModel 加 setThemeMode/setLocale

在 [SettingsViewModel.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt) 的 `cycleLocale()` 之后追加：

```kotlin
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repo.setThemeMode(mode)
    }

    fun setLocale(locale: Locale) = viewModelScope.launch {
        repo.setLocale(locale)
    }
```

- [ ] **Step 3 完成**

### Step 4: 运行测试确认通过

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest --tests "*SettingsViewModelTest*"`
Expected: PASS（含新增 2 个测试）

- [ ] **Step 4 完成**

### Step 5: Translations.kt 新增 i18n 条目

先用 Grep 确认现有条目位置：`Grep "groupAppearance" Translations.kt -n`，找到 ZH_CN 块。

在 [Translations.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt) 4 个语言块（ZH_CN/ZH_HK/ZH_TW/JA_JP）的设置相关条目区，各新增以下条目（key 相同，值按语言）：

**ZH_CN**:
```kotlin
        "themeDesc" to "应用界面配色",
        "languageDesc" to "界面显示语言",
        "liquidGlassDesc" to "实验性折射效果，关闭降级为高斯模糊",
        "handoffDesc" to "跨设备同步会话",
        "archiveDesc" to "查看归档知识库",
        "scheduleDesc" to "番组放送时间表",
        "aboutDesc" to "版本信息与开源许可",
        "themeSystem" to "跟随系统",
        "themeLight" to "浅色",
        "themeDark" to "深色",
        "langZhCn" to "简体中文",
        "langZhHk" to "繁體中文（香港）",
        "langZhTw" to "繁體中文（台灣）",
        "langJaJp" to "日本語",
        "back" to "返回",
```

**ZH_HK**:
```kotlin
        "themeDesc" to "應用介面配色",
        "languageDesc" to "介面顯示語言",
        "liquidGlassDesc" to "實驗性折射效果，關閉降級為高斯模糊",
        "handoffDesc" to "跨裝置同步對話",
        "archiveDesc" to "檢視歸檔知識庫",
        "scheduleDesc" to "番組放送時間表",
        "aboutDesc" to "版本資訊與開源授權",
        "themeSystem" to "跟隨系統",
        "themeLight" to "淺色",
        "themeDark" to "深色",
        "langZhCn" to "简体中文",
        "langZhHk" to "繁體中文（香港）",
        "langZhTw" to "繁體中文（台灣）",
        "langJaJp" to "日本語",
        "back" to "返回",
```

**ZH_TW**:
```kotlin
        "themeDesc" to "應用介面配色",
        "languageDesc" to "介面顯示語言",
        "liquidGlassDesc" to "實驗性折射效果，關閉降級為高斯模糊",
        "handoffDesc" to "跨裝置同步對話",
        "archiveDesc" to "檢視歸檔知識庫",
        "scheduleDesc" to "番組放送時間表",
        "aboutDesc" to "版本資訊與開源授權",
        "themeSystem" to "跟隨系統",
        "themeLight" to "淺色",
        "themeDark" to "深色",
        "langZhCn" to "简体中文",
        "langZhHk" to "繁體中文（香港）",
        "langZhTw" to "繁體中文（台灣）",
        "langJaJp" to "日本語",
        "back" to "返回",
```

**JA_JP**:
```kotlin
        "themeDesc" to "アプリの配色",
        "languageDesc" to "インターフェースの表示言語",
        "liquidGlassDesc" to "実験的な屈折効果、オフ時はガウシアンぼかにダウングレード",
        "handoffDesc" to "デバイス間で会話を同期",
        "archiveDesc" to "アーカイブライブラリを表示",
        "scheduleDesc" to "番組放送スケジュール",
        "aboutDesc" to "バージョン情報とオープンソースライセンス",
        "themeSystem" to "システムに従う",
        "themeLight" to "ライト",
        "themeDark" to "ダーク",
        "langZhCn" to "简体中文",
        "langZhHk" to "繁體中文（香港）",
        "langZhTw" to "繁體中文（台灣）",
        "langJaJp" to "日本語",
        "back" to "戻る",
```

> ⚠️ 实现时先 Read Translations.kt 找到每个语言块的结尾 key，在结尾前追加。若 `back` 已存在则跳过。

- [ ] **Step 5 完成**

### Step 6: 编译 + 测试

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest`
Expected: BUILD SUCCESSFUL，全部测试通过

- [ ] **Step 6 完成**

### Step 7: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModelTest.kt
git commit -m "feat(settings): add setThemeMode/setLocale + i18n desc/readable-name entries"
```

- [ ] **Step 7 完成**

---

## Task 9: 改进 7-B — SettingsScreen 重写（M3 TopAppBar + 两行 ListItem + AlertDialog）

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt`

### Step 1: 重写 SettingsScreen.kt

将 [SettingsScreen.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt) 整个文件替换为：

```kotlin
package asia.ownbangdream.yunoseek.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import asia.ownbangdream.yunoseek.i18n.Locale
import asia.ownbangdream.yunoseek.i18n.t
import asia.ownbangdream.yunoseek.ui.navigation.Routes
import asia.ownbangdream.yunoseek.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavHostController,
    vm: SettingsViewModel = hiltViewModel()
) {
    val settings by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val degradedHint = t("liquidGlassDegradedHint")

    var showThemeDialog by remember { mutableStateOf(false) }
    var showLocaleDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("settings")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t("back")
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // ── 外观 ──
            item { GroupHeader(t("groupAppearance")) }
            item {
                SettingsRow(
                    title = t("theme"),
                    supporting = t("themeDesc"),
                    icon = Icons.Filled.DarkMode,
                    trailing = { Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            t(themeModeKey(settings.themeMode)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            Icons.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } },
                    onClick = { showThemeDialog = true }
                )
            }
            item { Divider() }
            item {
                SettingsRow(
                    title = t("language"),
                    supporting = t("languageDesc"),
                    icon = Icons.Filled.Language,
                    trailing = { Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            t(localeKey(settings.locale)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            Icons.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } },
                    onClick = { showLocaleDialog = true }
                )
            }

            // ── 性能 ──
            item { GroupHeader(t("groupPerformance")) }
            item {
                SwitchRow(
                    title = t("liquidGlass"),
                    supporting = t("liquidGlassDesc"),
                    icon = Icons.Filled.AutoAwesome,
                    checked = settings.liquidGlassEnabled,
                    onToggle = {
                        val turningOn = !settings.liquidGlassEnabled
                        vm.toggleLiquidGlass()
                        if (turningOn && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            scope.launch { snackbarHostState.showSnackbar(degradedHint) }
                        }
                    }
                )
            }

            // ── 对话 ──
            item { GroupHeader(t("groupConversation")) }
            item {
                SettingsRow(
                    title = t("handoff"),
                    supporting = t("handoffDesc"),
                    icon = Icons.Filled.Sync,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.HANDOFF) }
                )
            }
            item { Divider() }
            item {
                SettingsRow(
                    title = t("archive"),
                    supporting = t("archiveDesc"),
                    icon = Icons.Filled.Folder,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.ARCHIVE) }
                )
            }
            item { Divider() }
            item {
                SettingsRow(
                    title = t("schedule"),
                    supporting = t("scheduleDesc"),
                    icon = Icons.Filled.DateRange,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.SCHEDULE) }
                )
            }

            // ── 关于 ──
            item { GroupHeader(t("groupAbout")) }
            item {
                SettingsRow(
                    title = t("about"),
                    supporting = t("aboutDesc"),
                    icon = Icons.Filled.Info,
                    trailing = { Caret() },
                    onClick = { navController.navigate(Routes.ABOUT) }
                )
            }
        }
    }

    // ── 主题选择 Dialog ──
    if (showThemeDialog) {
        SelectionDialog(
            title = t("theme"),
            options = ThemeMode.values().toList(),
            selected = settings.themeMode,
            optionLabel = { themeModeKey(it) },
            onSelect = { mode ->
                vm.setThemeMode(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    // ── 语言选择 Dialog ──
    if (showLocaleDialog) {
        SelectionDialog(
            title = t("language"),
            options = Locale.values().toList(),
            selected = settings.locale,
            optionLabel = { localeKey(it) },
            onSelect = { locale ->
                vm.setLocale(locale)
                showLocaleDialog = false
            },
            onDismiss = { showLocaleDialog = false }
        )
    }
}

@Composable
private fun GroupHeader(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, end = 8.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Divider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun Caret() {
    Icon(
        Icons.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    supporting: String = "",
    trailing: @Composable () -> Unit = {}
) {
    ListItem(
        headlineContent = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = if (supporting.isNotBlank()) {
            { Text(supporting, style = MaterialTheme.typography.bodyMedium) }
        } else null,
        leadingContent = {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        },
        trailingContent = trailing,
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SwitchRow(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit,
    supporting: String = ""
) {
    ListItem(
        headlineContent = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = if (supporting.isNotBlank()) {
            { Text(supporting, style = MaterialTheme.typography.bodyMedium) }
        } else null,
        leadingContent = {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
    )
}

@Composable
private fun <T> SelectionDialog(
    title: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onSelect(option) }
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(t(optionLabel(option)))
                    }
                }
            }
        },
        confirmButton = {}
    )
}

private fun themeModeKey(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "themeSystem"
    ThemeMode.LIGHT -> "themeLight"
    ThemeMode.DARK -> "themeDark"
}

private fun localeKey(locale: Locale): String = when (locale) {
    Locale.ZH_CN -> "langZhCn"
    Locale.ZH_HK -> "langZhHk"
    Locale.ZH_TW -> "langZhTw"
    Locale.JA_JP -> "langJaJp"
}
```

- [ ] **Step 1 完成**

### Step 2: 编译验证

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat compileDebugKotlin`
Expected: BUILD SUCCESSFUL

> 若 `surfaceContainerLowest`/`outlineVariant` 报 Unresolved，确认 Material3 版本 ≥ 1.2.0（[gradle/libs.versions.toml](../../../gradle/libs.versions.toml) 应已满足，Phase 5.7 已用 surface 等 token）。

- [ ] **Step 2 完成**

### Step 3: 全量测试

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest`
Expected: BUILD SUCCESSFUL，全部测试通过

- [ ] **Step 3 完成**

### Step 4: 提交

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt
git commit -m "feat(settings): rewrite with M3 TopAppBar, two-line ListItem, AlertDialog selection, token colors"
```

- [ ] **Step 4 完成**

---

## Task 10: 集成验证 + Debug APK + 日志

**Files:**
- Modify: `memory/2026-08-01.md`（追加进展）

### Step 1: 全量编译 + 测试

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat testDebugUnitTest`
Expected: BUILD SUCCESSFUL，全部测试通过

- [ ] **Step 1 完成**

### Step 2: Debug APK

Run: `$env:TMP="C:/afunixtest"; $env:TEMP="C:/afunixtest"; .\gradlew.bat assembleDebug`
Expected: BUILD SUCCESSFUL，APK 产出在 `app/build/outputs/apk/debug/app-debug.apk`

- [ ] **Step 2 完成】

### Step 3: 往 memory/2026-08-01.md 追加进展

在 [memory/2026-08-01.md](../../../memory/2026-08-01.md) 末尾追加：

```markdown
## UI Refinements（7 项改进）

| 改进 | 改动 | 验证 |
|---|---|---|
| 1 去呼吸光斑 | EmptyState 删 infiniteTransition + 固定 surface 渐变；Splash 删 ambientOpacity + 浅色 mid #E8E9EC→#DDE0E5 | 浅色渐变可见，液态玻璃面板不被染色 |
| 2 Sidebar blur-only | 删 agslEnabled 分支，统一 blurGlass(blurRadius=8dp, surface@0.6) | 抽屉无折射扭曲，背景模糊 |
| 3 Composer 开关生效 | Composer 加 agslEnabled 参数，fallback 用 blurGlass | 关闭开关时 Composer 无折射 |
| 4 附件菜单延续卡片 | input card border 上移 Column 外层，附件菜单去 border+圆角 20dp+去纯色背景 | 双线消失，通透度一致 |
| 5 IME 上抬 | AndroidManifest windowSoftInputMode + windowInsetsPadding(ime)（真机验证生效方案） | Composer 紧贴 IME 顶部 |
| 6 降级真实模糊 | TopBar/Composer/Sidebar fallback 从纯色改 blurGlass | 关闭开关时真实高斯模糊 |
| 7 设置页 MD3 | M3 TopAppBar + 两行 ListItem + AlertDialog 选择 + token 颜色 + GroupHeader top=24dp | 对照 MD3 规范 |

### 关键架构：三档玻璃策略
- 新增 `Modifier.blurGlass`（miuix drawBackdrop + blur-only，无 vibrancy/lens）
- TopBar/Composer：液态玻璃开启用 liquidGlass，关闭用 blurGlass
- Sidebar：永远 blurGlass（折射不美观）

### 修改文件
- LiquidGlassModifier.kt / GlassConfig.kt
- Splash.kt / ChatScreen.kt / Composer.kt / ConversationSidebar.kt
- SettingsScreen.kt / SettingsViewModel.kt / Translations.kt
- AndroidManifest.xml（IME 排查）
- SettingsViewModelTest.kt

### Git
未提交（待用户决定）。分支：feature/compose-rewrite
```

> 实际填写时，IME 排查记录真机生效的方案；若某项真机验证失败，记录现象与下一步。

- [ ] **Step 3 完成**

### Step 4: 通知用户真机验证

告知用户：7 项改进已全部实现，Debug APK 已产出，请安装真机验证以下 7 项：
1. EmptyState/Splash 浅色模式背景渐变可见，无动态色块
2. Sidebar 无折射扭曲，背景模糊
3. 关闭液态玻璃开关，Composer 无折射
4. 附件菜单无双线，通透度与输入框一致
5. IME 弹出 Composer 紧贴 IME 顶部
6. 关闭液态玻璃，TopBar/Composer/Sidebar 真实模糊
7. 设置页 M3 风格：两行 ListItem + AlertDialog + M3 TopAppBar

- [ ] **Step 4 完成】

---

## 并行执行建议

- **第一批并行**：Task 1（blurGlass 基础设施）
- **第二批并行**（Task 1 完成后）：Task 2 / Task 3 / Task 4 / Task 7（IME 独立）/ Task 8（ViewModel+i18n 独立）
- **第三批**（Task 4/5 完成后）：Task 5 依赖 Task 1，Task 6 依赖 Task 5（同改 Composer.kt）
- **第四批**（Task 8 完成后）：Task 9（SettingsScreen 依赖 i18n）
- **最后**：Task 10 集成验证

> 注意文件冲突：Task 4 与 Task 5 都改 ChatScreen.kt（不同函数，可并行但需合并）；Task 5 与 Task 6 都改 Composer.kt（顺序执行）。
