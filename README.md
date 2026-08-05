# YunoSeek APP

<p align="center">
  <img src="./app/src/main/res/drawable/ic_launcher_foreground.png" alt="YunoSeek" width="120" />
</p>

<p align="center">
  <strong>YunoSeek APP</strong> · 基于 Kotlin + Jetpack Compose 重构的梦限大原生 Android 聊天应用
</p>

<p align="center">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.3.21-7F52FF?logo=kotlin&logoColor=white" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=android&logoColor=white" />
  <img alt="Android API" src="https://img.shields.io/badge/Android%20API-37-3DDC84?logo=android&logoColor=white" />
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" />
  <img alt="License" src="https://img.shields.io/badge/license-MIT-blue" />
</p>

---

YunoSeek APP 是 [YunoSeek 网页版](https://yunoseek.ownbangdream.asia) 自托管后端的原生 Android 客户端。当前分支已完成从 Expo / React Native 到 Kotlin + Jetpack Compose 的原生重构，内置 6 位 BanG Dream! YUME∞MITA（喜报，这是梦限大）角色与 DeepSeek 风格对话 UI，提供流式响应、深度思考、智能搜索、图片识图、Markdown / 公式 / 代码高亮、引继码同步、账号登录、放送日程、知识库归档、公告以及 APK 自更新等功能。

**⚠️BanG Dream!、BanG Dream! YUME∞MITA 的所有权为 Bushiroad 所有**

> 本仓库仅包含 Android 客户端代码。后端服务（Node.js `server.js`）及网页端独立部署，不在本仓库范围内。当前客户端以 Gradle 原生构建为准，不依赖 Expo / React Native 运行时。

## 目录

- [功能特性](#功能特性)
- [技术栈](#技术栈)
- [项目结构](#项目结构)
- [快速开始](#快速开始)
- [构建与发布](#构建与发布)
- [OTA 与 APK 更新](#ota-与-apk-更新)
- [关键约定](#关键约定)
- [许可证](#许可证)
- [致谢](#致谢)

## 功能特性

- **6 位梦限大角色对话**　头像、立绘、主题色、声优资料与多语言文案内置，对话内可切换角色
- **流式 SSE 响应**　支持 `think` 深度思考折叠、`yuno-search` 搜索结果徽章、增量渲染与空 delta 防护
- **Markdown / 公式 / 代码**　CommonMark + GFM 表格、KaTeX 公式、Prism4j 代码高亮，代码块支持复制
- **图片识图**　相机或系统图片选择器添加附件，由后端 `vision` 能力处理
- **DeepSeek 风格输入卡片**　胶囊式输入框、附件面板、深度思考与智能搜索开关
- **沉浸式 edge-to-edge 布局**　顶栏 / 底部输入区覆盖在消息列表之上，支持角色主题色、渐变遮罩、液态玻璃与系统栏适配
- **对话历史侧栏**　搜索、时间分组、用户卡片、长按菜单、归档与返回手势
- **消息操作与多版本**　编辑、重试、复制；重新生成会保留回答版本，可在多个版本之间切换
- **本地优先存储**　Room 保存会话、消息、附件和回答版本，DataStore 保存设置、引继码、登录会话与用量信息
- **引继码与账号双向同步**　引继码使用带本地快照的服务端合并接口；三方授权登录后使用同一套账户快照合并逻辑，前台按生命周期执行 best-effort 同步
- **账号登录**　支持后端配置的 GitHub、Microsoft、QQ 授权登录，移动端通过 `yunoseek://auth/callback` 接收回调并交换服务端会话令牌
- **知识库 / 放送日程 / 公告**　放送日程包含简介、剧集图片、番组 Logo、倒计时与开播通知；公告支持富媒体内容、历史记录与未读状态
- **应用内 APK 更新**　启动时检查，也可从「设置 → 关于」手动检查；显示 Release 更新说明与图片，支持流式下载、校验、进度展示和系统安装器接管

## 技术栈

| 类别 | 选型 |
|------|------|
| 应用框架 | Kotlin 2.3.21 · Jetpack Compose · Material 3 · 单 Activity |
| 路由 / 生命周期 | Navigation Compose · ViewModel · Lifecycle `collectAsStateWithLifecycle` |
| 状态与依赖注入 | Hilt · StateFlow · Repository 分层 |
| 本地数据 | Room 2.7.1（会话 / 消息 / 附件 / 版本）· DataStore Preferences（设置 / 账号 / 用量） |
| 网络 | Retrofit 2.11 · OkHttp 4.12 · kotlinx.serialization · 专用 SSE / 短超时 / 下载客户端 |
| Markdown / 公式 / 代码 | CommonMark · GFM Tables · KaTeX（内置资源）· Prism4j |
| 图片与视觉 | Coil · Haze · Miuix Blur · Material 3 |
| 更新与安装 | OkHttp 下载 · FileProvider · Android 系统安装器 · GitHub Release 元数据 |
| 构建与压缩 | Gradle 9.3.1 · AGP 9.1.1 · KSP · R8 混淆 · 资源压缩 |
| 测试 | JUnit 4 / JUnit 5 · Robolectric · MockWebServer · AssertJ · kotlinx-coroutines-test |

## 项目结构

```
YunoSeekAPP/
├── app/
│   ├── build.gradle.kts                 ← Android 构建、版本、R8 / 资源压缩配置
│   └── src/
│       ├── main/
│       │   ├── kotlin/asia/ownbangdream/yunoseek/
│       │   │   ├── MainActivity.kt      ← 单 Activity、主题、更新、登录与同步入口
│       │   │   ├── data/
│       │   │   │   ├── local/           ← Room 数据库、Entity、DAO、迁移
│       │   │   │   ├── remote/           ← Retrofit API、DTO、OkHttp SSE 解析
│       │   │   │   ├── repository/      ← 聊天、日程、更新、用量等数据仓库
│       │   │   │   ├── auth/             ← 三方授权回调、会话与账号同步
│       │   │   │   ├── handoff/          ← 引继码转换、合并与同步
│       │   │   │   └── notification/    ← 放送提醒计划、接收器与通知跳转
│       │   │   ├── ui/
│       │   │   │   ├── screens/chat/    ← 聊天、侧栏、输入区、搜索结果
│       │   │   │   ├── screens/schedule/← 放送日程详情、图片、Logo、倒计时
│       │   │   │   ├── screens/settings/← 设置、账号、用量与分类
│       │   │   │   ├── screens/about/   ← 关于页与手动检查更新
│       │   │   │   ├── markdown/        ← Markdown、公式、代码块渲染
│       │   │   │   ├── glass/           ← 液态玻璃、模糊与渐变效果
│       │   │   │   └── components/      ← 顶栏、公告、更新弹窗等共用组件
│       │   │   ├── i18n/                ← 中文 / 繁中 / 日文等本地化
│       │   │   └── di/                  ← Hilt 数据库、网络、Repository 模块
│       │   ├── assets/katex/             ← KaTeX JS、CSS 与必要字体
│       │   └── res/                      ← Android 图标、主题、FileProvider 路径
│       └── test/                         ← JVM 单元测试、Room / SSE / 更新 / UI 逻辑测试
├── gradle/libs.versions.toml             ← 依赖与插件版本集中管理
├── gradlew / gradlew.bat                 ← Gradle Wrapper
├── scripts/                              ← 服务端 APK / OTA 兼容及发布辅助脚本
├── docs/                                 ← 重构、测试与发布记录
├── keystore/                             ← 本地签名配置（凭据不提交）
├── build.gradle.kts                      ← 根项目插件声明
├── settings.gradle.kts                   ← Gradle 项目设置
└── README.md
```

## 快速开始

### 环境要求

- Windows / macOS / Linux 均可，推荐 Android Studio（含 Android SDK 与 JDK 17）
- Android SDK Platform 37、Build-Tools，以及可运行 API 29+ 的设备或模拟器
- Git 与 Gradle Wrapper；首次构建需要网络下载 Gradle 和 Maven 依赖
- 已部署的 YunoSeek 后端（默认 `https://yunoseek.ownbangdream.asia`）

### 安装

```bash
git clone <repo-url> YunoSeekAPP
cd YunoSeekAPP
```

无需 `npm install`。当前客户端是独立的 Android Gradle 工程，依赖版本统一由 `gradle/libs.versions.toml` 管理。

### 本地开发

```powershell
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

也可以在 Android Studio 中打开仓库根目录，等待 Gradle 同步后运行 `app` 配置。常用测试命令：

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

### 自定义 API 地址

默认后端地址位于 [NetworkModule.kt](app/src/main/kotlin/asia/ownbangdream/yunoseek/di/NetworkModule.kt) 的 `DEFAULT_BASE_URL`，必须以 `/` 结尾。设置页的「自定义 API」是模型代理配置，不是客户端后端 Base URL；修改生产后端地址时应同步调整网络模块及授权回调配置。

## 构建与发布

### 本地 Debug / Release 编译（Windows）

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
```

产物位于：

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

当前版本为 `versionName = 2.0.1_0805`、`versionCode = 8`，`minSdk = 29`、`targetSdk = 37`。Release 构建启用 `isMinifyEnabled = true` 与 `isShrinkResources = true`，由 R8 移除不可达代码并压缩资源；当前输出为单 APK，不再按 Expo / RN 或 ABI 目录生成多个包。

### CI / 云端构建

云端环境直接执行与本地相同的 Gradle Wrapper 命令即可：

```bash
./gradlew :app:assembleRelease
```

发布前请确认 `keystore/keystore.properties` 仅存在于本地或 CI Secret，不要提交签名凭据。

### 发布到 GitHub Release

Release body 需要保留版本号标记，服务端通过它判断是否有新版本：

```text
<!-- versionCode: 8 -->
本次更新说明……
```

上传当前 Gradle 生成的 `app-release.apk` 后，再在 Release body 中补充更新说明和可选图片。`/api/apk/version` 会返回版本号、更新说明、Release 链接和资源可用状态；客户端的「关于 → 检查更新」与启动检查共用该接口。

> `scripts/publish-apk.js` 和 `scripts/ota-apk.js` 仍保留旧版 ABI / OTA 服务端兼容逻辑。当前原生客户端以单 APK Gradle 产物为准，若继续使用旧服务端代理发布流程，需要先确认 Release asset 命名与服务端 ABI 查找策略一致。

## OTA 与 APK 更新

当前原生 Android 客户端不再加载 Expo `expo-updates`，因此不把 JS OTA 作为客户端升级路径；主升级通道是 APK 整包更新。

| 通道 | 用途 | 现状 |
|------|------|------|
| APK 自更新 | 原生层版本升级 | 已接入 `GET /api/apk/version?current=N&abi=xxx` 与 `GET /api/apk/download?abi=xxx`，支持启动检查、手动检查、Release 说明 / 图片、下载校验与系统安装器 |
| OTA 兼容端点 | 历史 Expo 客户端或服务端兼容 | 代码仍在 `scripts/ota-apk.js`，不属于当前原生客户端运行时 |

客户端更新流程：检查版本 → 可选 / 强制更新提示 → 展示 Release 说明与图片 → OkHttp 流式下载到应用缓存 → 校验 APK → 通过 `FileProvider` 交给系统安装器。用户暂缓的可选版本会记录在本地，手动检查仍可再次查看。

服务端 APK 代理使用 GitHub Release 作为来源，并支持镜像 fallback、5 分钟 Release 元数据缓存和按版本号的磁盘缓存。服务端部署时需要配置：

| 变量 | 必填 | 说明 |
|------|------|------|
| `GITHUB_REPO` | ✅ | `owner/repo` |
| `GITHUB_TOKEN` | ❌ | GitHub PAT，用于提高 API 限额 |
| `GITHUB_MIRRORS` | ❌ | 自定义镜像列表，逗号分隔 |
| `OTA_DIR` | ❌ | 历史 OTA 资源目录，默认 `./ota` |

## 关键约定

- **原生构建为准**　当前分支是 Kotlin + Compose Android 工程，使用 `gradlew` / `gradlew.bat`；README 不再以 Expo CLI、EAS 或 `npm` 作为构建入口。
- **后端地址**　客户端默认 Base URL 在 `NetworkModule.kt`，后端 API、三方授权回调、引继码和账号快照接口需要保持同一部署环境。
- **本地优先**　Room 是会话和消息的本地权威存储；同步采用带本地快照的服务端合并，网络失败时不清空本地数据，并由下一次前台同步重试。
- **账号与引继码**　登录账号和引继码不是两套聊天数据；账号同步使用账户快照合并，引继码用于未登录或跨设备迁移，二者都通过同一套 Room ↔ Payload 转换逻辑。
- **消息流解析**　SSE 按增量事件解析 `think`、正文、搜索结果和结束事件；空 / null delta 必须忽略，不能直接拼接到消息文本。
- **Markdown / 公式资源**　KaTeX JS、CSS 和字体随 APK 内置，避免运行时下载导致公式离线失败；公式 WebView 只在内容或主题实际变化时刷新。
- **同步并发**　引继码同步与账号同步共用互斥保护，均为前台 best-effort 操作，不阻塞聊天主流程。
- **更新安全**　APK 下载后先做归档 / 文件校验，再通过 `FileProvider` 启动系统安装器；不要把安装包直接交给浏览器 URL。
- **Release 压缩**　Release 已启用 R8 混淆和资源压缩；新增依赖或资源后应重新检查 APK 体积和启动 / Markdown / 公式等关键路径。
- **系统栏与沉浸**　页面使用 edge-to-edge，顶栏和底部输入区必须结合 status bar / navigation bar insets，兼容手势导航和三键导航。
- **凭据**　`credentials.json`、`keystore/` 下的签名配置和本地环境文件均不得提交。

## 许可证

[MIT](LICENSE)

## 致谢

- [Jetpack Compose](https://developer.android.com/jetpack/compose) · Android 原生 UI
- [AndroidX Room](https://developer.android.com/training/data-storage/room) · 本地数据持久化
- [Retrofit](https://square.github.io/retrofit/) / [OkHttp](https://square.github.io/okhttp/) · 网络与流式请求
- [Hilt](https://dagger.dev/hilt/) · 依赖注入
- [CommonMark](https://commonmark.org/) · Markdown 解析
- [KaTeX](https://katex.org/) · 数学公式渲染
- [Prism4j](https://github.com/noties/Prism4j) · 代码高亮
- [Coil](https://coil-kt.github.io/coil/) · 图片加载
