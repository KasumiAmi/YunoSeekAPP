# Phase 6.1 基线与范围审计

审计日期：2026-08-02
Android 工作区：`C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP`
服务端参考目录：`C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`

## 分支与工作区

- 当前分支：`feature/compose-rewrite`
- 最近提交：`d8245df build(release): enable shrinking and minification`
- 后续提交记录仍包括 token quota、代码块复制和消息版本等既有功能提交。
- 基线命令 `git status --short` 显示的当前工作区条目数为 140；其中包含既有 Kotlin、测试、文档、截图、资源和本阶段文件。
- 没有执行 `git reset`、`git checkout --`、递归删除、提交、合并或 tag；用户已有文件全部保留。

## 发布配置

来自 `app/build.gradle.kts`：

- `versionCode = 7`
- `versionName = "2.0.0"`
- `minSdk = 29`，`targetSdk = 37`
- Release `isMinifyEnabled = true`、`isShrinkResources = true`
- Release signing config 读取 `keystore/keystore.properties`
- `keystore/release.keystore` 存在
- 基线时已有 Release APK：`app/build/outputs/apk/release/app-release.apk`
- 基线 APK 体积：4,653,734 bytes；该文件在本阶段 RC 重建前仅作为历史产物记录

## 服务端边界

`server.js` 当前实际处理以下 Android 相关路由：

- `/api/announcement`
- `/api/model-health`
- `/api/handoff/`
- `/api/search`
- `/api/chat`

IP 归属的 Web 参考实现仍使用 `https://api.ip.sb/geoip`；Android `IpInfoApi` 继续使用相同来源。Android mapper 保留中国大陆省、市和 ISP 映射，并对 Hong Kong、Macau/Macao、Taiwan 分别输出 `中国香港`、`中国澳门`、`中国台湾`。

## 测试基线与边界修复

初次运行服务端根目录 `npm test` 的结果为 153 tests、135 pass、9 fail、9 skipped：

- 4 个 `museum-web` TypeScript 测试被根目录 Node runner 直接加载，因独立的 TS resolver/路径别名而失败；
- `test-sensenova.mjs` 是要求真实 API key 的手工探测脚本，不应作为无参数自动测试；
- 4 个 `zen-responses` 失败分别定位为自定义 provider 知识注入、fallback auth 池耗尽响应和 rate-guard 等待边界。

已完成的最小边界修复：

- 自定义 provider 不再注入本地知识库上下文；
- fallback 认证失败在 key 池耗尽时返回脱敏 502，并按连续失败更新 outage 状态；
- rate guard 的最大等待时间不再小于一个合法启动间隔；
- 根 `package.json` 的 `test` 只运行根 `test/` 下的 `.test.js/.test.mjs`，另保留 `test:all` 复现原始全量发现行为。

修复后自动门禁 `npm test` 为 67 tests、58 pass、0 fail、9 skipped；跳过项是需要独立运行服务的 HTTP 集成检查。Phase 6.3 仍需重新执行 Android 全量测试、Debug/Release 构建、签名和设备门禁。

## 本阶段不纳入范围

- 不删除或改写 `deepseek-chat-local` 的 Web 知识库文件和非 Phase 6 页面功能。
- 不自动执行 `main` 合并、commit、tag、GitHub Release、生产部署或线上最终确认。
- 不把截图、日志、缓存和用户已有未提交文件清理出工作区。
