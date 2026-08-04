# Phase 6.3–6.4 Release Candidate 与交接报告

验证日期：2026-08-02
分支：`feature/compose-rewrite`
设备：`emulator-5554`（Android Studio Emulator）

## Android 测试与构建

### 全量单测

命令：

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

结果：Gradle `BUILD SUCCESSFUL`；JUnit XML 汇总为 56 suites、326 tests、0 failures、0 errors、0 skipped。

### Debug / Release

命令：

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleRelease --console=plain
```

结果：两项均退出码 0。

| 产物 | 绝对路径 | 字节数 | SHA-256 |
|---|---|---:|---|
| Debug | `C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP\app\build\outputs\apk\debug\app-debug.apk` | 76,013,175 | `F39B16CD1BD955B11A08B52299E24754653EB7ED20B5E846AA17C0E964C96487` |
| Release | `C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP\app\build\outputs\apk\release\app-release.apk` | 4,735,654 | `C5FB6549C3D7508290EB5E148B370940B05C2C99623F965A2828E6A8AA086DE7` |

Release `aapt2 dump badging` 确认：`package=asia.ownbangdream.yunoseek`、`versionCode=7`、`versionName=2.0.0`、`minSdkVersion=29`、`targetSdkVersion=37`。

### 签名

使用 Android SDK Build Tools 37.0.0 的 `apksigner verify --verbose --print-certs`：

- `Verifies`
- V1：false
- V2：true
- signer 数量：1
- DN：`CN=YunoSeek, OU=Development, O=OwnBangDream, L=Shanghai, ST=Shanghai, C=CN`
- 证书 SHA-256：`13784f2454d46ca0a46bca17f2000a795e162fe93057357d1fea5453d6929023`
- RSA 2048

`keytool -printcert -jarfile` 对当前仅含 APK Signature Scheme v2 的 APK 不适用；证书证据以 `apksigner --print-certs` 的签名验证输出为准。

## 模拟器 smoke gate

- `adb devices` 发现 `emulator-5554`；Debug APK 覆盖安装返回 `Success`。
- 清空 logcat 后冷启动，应用进程保持存活。
- 打开侧栏并进入交接摘要：确认当前交接码、二维码入口、当前代码用量、IP 归属和隐私说明可见。报告不记录实际交接码或 IP 值。
- 从摘要进入交接管理页：确认二维码、同步、恢复、输入交接码和返回入口可见。
- 返回并进入设置页：确认 Token 用量卡、外观、语言、交接码、已归档会话等分组可见。
- 进入已归档会话页：确认页面标题、搜索入口和返回入口可见。
- 按应用 PID 过滤 logcat 后，以下模式命中数均为 0：`FATAL EXCEPTION`、`AndroidRuntime`、`ANR`、`UnsatisfiedLinkError`、`NoSuchMethodError`。全局日志中的同名行来自 adb 辅助命令和系统服务，不计作应用异常。

## 服务端门禁

服务端目录 `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local` 的自动命令：

```powershell
npm test
```

结果：67 tests、58 pass、0 fail、9 skipped。跳过项是未启动本地 server 的 HTTP 集成检查；需要真实 API key 的手工 SenseNova 探测已从自动 `test` 脚本隔离，并保留 `test:all` 供审计。根目录 `test/` 的知识库、归档、交接、公告、搜索/聊天 SSE 和 failover 回归均通过。

## 变更与保护边界

本阶段新增或修改的核心文件包括：

- Android 交接取消传播与 IP 隐私说明：`HandoffViewModel.kt`、`HandoffScreen.kt`、`HandoffSummaryDialog.kt`、`Translations.kt` 及对应测试；
- Android API/SSE 契约测试：`YunoSeekApiTest.kt`、`SseParserTest.kt`、`I18nTest.kt`；
- 服务端 fallback/知识注入边界和自动测试脚本：`server.js`、`package.json`；
- Phase 6 设计、计划和本报告。

用户已有的截图、日志、资源、Room/迁移相关文件和其他未提交修改均未清理；未修改 Web 知识库文件或非本阶段页面功能。

## 回滚与 Phase 6.5 交接

如果合并后发现问题，优先把当前分支和本报告作为证据保留；代码回退参考本阶段前 commit `d8245df`，不要用破坏性工作区恢复覆盖用户文件。

Phase 6.1–6.4 已完成。本阶段没有执行以下 Phase 6.5 动作：

1. 用户确认后选择并 `git add` 本次应纳入的文件范围；
2. 创建最终 commit，并将 `feature/compose-rewrite` 合并到 `main`；
3. 创建 release tag、上传 GitHub Release/APK；
4. 部署服务端并做线上 smoke test、最终上线确认。

以上清单由用户亲自确认和跟进，本代理不代执行。
