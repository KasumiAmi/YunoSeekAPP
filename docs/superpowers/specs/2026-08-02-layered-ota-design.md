# YunoSeek 分层 OTA 与无感更新设计

**日期：** 2026-08-02

**状态：** 已确认方向，待分阶段实施

**适用项目：** `YunoSeekAPP` Kotlin/Compose Android 客户端与 `deepseek-chat-local` Node 服务端

## 1. 决策摘要

YunoSeek 采用三层更新模型：

1. 服务端即时更新：处理提示词、模型策略、接口兜底、公告和内容，不需要 APK。
2. 远程配置更新：处理白名单内的功能开关、资源版本和维护提示，客户端静默拉取并缓存。
3. APK 整包更新：只处理 Kotlin/Compose、权限、数据库、原生依赖和无法由前两层覆盖的修复。

官网/直链 APK 是主要分发渠道，因此不依赖 Google Play 应用内更新。当前项目不引入 Expo Updates，也不实现 Kotlin/Compose 运行时代码热补丁。

## 2. 当前基线

客户端当前已经有 APK 更新链路：

- [MainActivity.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt) 在 release 启动后检查更新；
- [ApkUpdateRepository.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdateRepository.kt) 请求 `/api/apk/version`；
- [ApkDownloader.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/data/apk/ApkDownloader.kt) 下载到缓存目录；
- [UpdateDialog.kt](../../../app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/UpdateDialog.kt) 展示更新提示；
- 下载完成后通过 `FileProvider` 调起 Android 系统安装器。

服务端 [ota-apk.js](<C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\ota-apk.js>) 已提供：

- `GET /api/apk/version?current=&abi=`；
- `GET /api/apk/download?abi=`；
- 遗留的 `GET /api/ota/manifest` 和 `GET /api/ota/assets` Expo Updates 端点。

当前 APK 更新存在以下边界：

- 更新清单主要依赖 GitHub Release body 中的 `versionCode` 注释；
- 客户端 DTO 尚未携带 APK 大小、SHA-256、下载版本和渠道信息；
- 下载完成后没有客户端 SHA-256 校验；
- 当前发布脚本仍带有旧 React Native/Expo 项目的路径假设；
- `/api/ota/manifest` 没有被 Kotlin/Compose 客户端消费。

服务端已经支持从配置文件加载角色系统提示词，客户端聊天请求携带 `profileKey`。因此角色提示词和模型路由类紧急修复已经可以不经过 APK。

## 3. 目标与非目标

### 目标

- 让服务端提示词、模型和内容修复立即对新请求生效；
- 增加安全、可缓存、可回退的客户端远程配置；
- 重大原生变更继续通过 APK 整包更新；
- 非必要情况下不弹出更新窗口，不阻塞用户使用；
- 对 APK 下载、校验、安装和回滚失败给出可诊断结果；
- 保持旧客户端可以继续访问现有 APK 端点。

### 非目标

- 不在运行时替换 Kotlin/Compose class、DEX 或 native library；
- 不为了 OTA 把原生项目迁回 Expo/RN；
- 不实现静默安装。官网直装版本仍受 Android 系统安装确认和未知来源权限限制；
- 不允许远程配置执行任意脚本、表达式或类名；
- 第一阶段不做 APK 差分补丁。当前 release APK 体积约 4.7 MB，完整 APK 更简单可靠。

## 4. 三层更新边界

| 更新层 | 适合内容 | 生效方式 | 失败回退 |
|---|---|---|---|
| 服务端即时更新 | 角色提示词、模型、provider、搜索策略、限流、公告 | 服务端下一次请求读取新配置 | 服务端旧配置或备用 provider |
| 远程配置 | 功能开关、维护提示、资源版本、客户端可控参数 | 客户端启动/回前台静默刷新 | 上一次缓存或内置默认值 |
| APK 整包 | Compose UI、原生逻辑、权限、Room schema、依赖升级 | 下载后系统安装，必要时重启 | 保留当前已安装版本；服务端回滚清单 |

紧急问题的处理规则：

- 如果问题在服务端、提示词或配置层，直接发布服务端修复，不提示用户；
- 如果问题在原生客户端但不影响安全和数据完整性，发布可选 APK 更新，后台预下载或下次自然时机提示；
- 如果问题涉及安全、数据损坏、服务端协议不兼容，使用 `mandatory=true` 强制引导更新；
- Android 不允许通过降低 `versionCode` 覆盖已安装 APK，因此 APK 回滚必须重新构建一个更高 `versionCode` 的修复版本；配置和提示词则可以直接回滚。

## 5. 远程移动清单

新增独立接口：

```text
GET /api/mobile/manifest
```

不复用现有 `/api/config`，避免把诊断配置和移动端行为策略耦合在一起；也不复用 Expo Updates manifest。

建议响应结构：

```json
{
  "schemaVersion": 1,
  "manifestVersion": 42,
  "generatedAt": "2026-08-02T12:00:00Z",
  "channel": "stable",
  "minSupportedVersionCode": 7,
  "maintenance": {
    "enabled": false,
    "blocking": false,
    "title": "",
    "message": ""
  },
  "content": {
    "contentVersion": 18,
    "assetVersion": "2026-08-02"
  },
  "featureFlags": {
    "enableRemoteContent": true
  },
  "apk": {
    "versionCode": 7,
    "versionName": "2.0.0",
    "updateKind": "none",
    "mandatory": false,
    "releaseNotes": "",
    "sha256": "",
    "size": 0,
    "downloadPath": "/api/apk/download?abi={abi}"
  }
}
```

字段规则：

- `schemaVersion` 只允许客户端支持的整数版本；未知字段必须忽略；
- `manifestVersion` 单调递增，用于判断内容是否变化；
- `channel` 第一阶段固定为 `stable`；
- `minSupportedVersionCode` 低于当前版本时只显示强制升级状态，不执行降级；
- `featureFlags` 只接受客户端内置白名单；
- `downloadPath` 只允许本站相对路径或已配置的 APK 域名；
- 清单不得包含 API key、provider secret、GitHub token 或本地文件路径；
- 清单响应使用 ETag，客户端以 `If-None-Match` 减少重复下载。

## 6. 客户端行为

### 启动与前台刷新

1. 应用先读取上一次有效的远程配置，不阻塞主界面；
2. 在启动完成或回到前台时发起刷新；
3. 默认刷新间隔为 6 小时，收到 `304 Not Modified` 时只更新检查时间；
4. 网络失败时继续使用缓存，缓存解析失败时使用内置默认值；
5. `blocking=true` 的维护信息才允许覆盖主要交互，普通公告不阻塞聊天。

### 配置应用

远程配置只影响明确允许的行为，例如：

- 是否启用某个已存在的实验功能；
- 是否展示维护提示；
- 远程内容或资源的版本标识；
- 客户端更新检查策略。

远程配置不能创建新的导航路由、改变任意类名、注入 Kotlin 代码或改变数据库 schema。

### APK 更新提示

- `updateKind=none`：不展示 APK 更新；
- `updateKind=major` 且 `mandatory=false`：在启动后的自然时机显示一次可稍后处理的更新；
- `mandatory=true`：显示不可绕过的更新说明，但仍由 Android 系统完成最终安装确认；
- 用户选择稍后时，当前 `versionCode` 在本地记录已忽略状态，避免每次启动重复打扰；
- APK 下载完成后先验证大小、SHA-256、包名和签名，再调起安装器；
- 更新下载和安装失败不清除当前可运行版本。

## 7. 服务端发布与回滚

### 服务端内容/配置发布

- 角色提示词：更新服务端提示词文件或配置，下一次聊天请求使用新内容；
- 公告：更新现有公告数据，客户端通过 `/api/announcement` 刷新；
- 移动清单：原子替换服务端 `mobile-manifest.json`，服务端按 ETag 提供新版本；
- 发布前校验 JSON schema，禁止把秘密字段写入公开响应。

### APK 发布

1. 使用当前 native Gradle 项目构建 release APK；
2. 读取 `versionCode`、`versionName`、文件大小和 SHA-256；
3. 上传 APK 到 GitHub Release 或稳定 CDN；
4. 生成并发布移动清单；
5. 从公网验证清单、版本比较、APK 下载和校验值；
6. 重大版本才让客户端展示普通更新提示。

现有 `scripts/publish-apk.js` 需要适配当前 `app/build.gradle.kts` 和实际输出目录；发布脚本不得再依赖旧 `android/app/` 结构。

### 回滚

- 服务端提示词、公告、远程配置：直接恢复上一份内容并递增 `manifestVersion`；
- APK：把清单指向已经验证的稳定版本；如果用户已经安装了更高 `versionCode`，不能通过旧 APK 直接覆盖，必须发布新的修复包；
- 每次发布至少保留当前稳定版本和上一稳定版本的元数据。

## 8. 安全与可靠性

- 所有更新请求必须使用 HTTPS；
- APK 下载完成后计算 SHA-256；
- 安装前检查 applicationId、versionCode、签名证书摘要；
- 远程清单设置大小上限和字段白名单；
- 远程资源 URL 使用域名白名单，不能由服务端配置跳转到任意地址；
- 清单服务异常时客户端 fail-open 到上一份缓存；
- 强制更新只由服务端清单控制，普通版本不能意外变成强制更新；
- 不把更新 URL、token、用户数据和本地路径写入普通日志。

## 9. 验收标准

### 服务端

- `/api/mobile/manifest` 返回符合 schema 的公开 JSON；
- ETag 命中返回 304；
- 清单不存在或损坏时不会泄露本地路径和秘密配置；
- 提示词和公告更新不需要重启服务端即可生效；
- APK 版本比较、ABI 选择和下载路径保持向后兼容。

### Android

- 远程配置成功时应用使用新值；
- 断网、超时、304、非法 JSON、未知字段均不会阻塞主界面；
- 缓存有效时冷启动仍可使用上次配置；
- 远程配置不能执行任意行为；
- APK 校验失败时不调起安装器；
- 可选更新不会阻塞聊天，强制更新显示明确原因；
- 现有 release 单元测试、APK 构建和设备安装回归继续通过。

## 10. 分阶段实施

### Phase OTA-1：服务端和内容层

不修改 APK。整理提示词、公告和移动清单的发布约定，先验证紧急服务端修复可以独立发布。

### Phase OTA-2：远程移动清单

新增 `/api/mobile/manifest`、Android DTO、缓存仓库、ETag 和安全字段白名单。先只接入维护提示与一个无风险 feature flag。

### Phase OTA-3：APK 更新加固

增加 SHA-256、签名和版本校验，修正发布脚本，补充下载/安装失败状态和回滚文档。

### Phase OTA-4：低打扰发布策略

增加前台刷新节流、用户稍后记录、可选预下载和重大版本提示。紧急安全版本保留强制更新能力。

## 11. 相关文件

客户端候选文件：

- `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/api/YunoSeekApi.kt`
- `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/`
- `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/`
- `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/datastore/`
- `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/apk/ApkDownloader.kt`
- `scripts/publish-apk.js`

服务端候选文件：

- `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\server.js`
- `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\ota-apk.js`
- `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\data\`
- `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local\test\`
