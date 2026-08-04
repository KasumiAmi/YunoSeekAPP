# Phase 6：发布候选与合并准备设计

## 目标

在 `feature/compose-rewrite` 上把当前 Compose 应用推进到可交接的 Release Candidate 状态，完成 Phase 6.1–6.4 的代码、契约、构建和证据闭环。Phase 6.5 的最终合并、打 tag、发布和上线确认由用户亲自执行，本阶段不代执行。

## 当前基线

- Android 项目：`C:\Users\Toyama Kasumi\Desktop\ YunoSeekAPP`
- 服务端参考项目：`C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`
- 分支：`feature/compose-rewrite`
- `main` 不修改。
- 工作区已经包含用户已有的 Kotlin、资源、截图、日志和文档修改；不重置、不清理、不把无关文件纳入提交。
- Phase 5.8-B / 5.9 已完成：公告、附件、搜索来源、消息版本、代码块复制、全局用量、交接码同步和 Release 压缩均已有实现或历史验证。

## 范围

### Phase 6.1：范围冻结与基线审计

记录分支、最近提交、工作区文件、构建配置、签名文件和现有 Release 产物。把本阶段新增或修正的文件与用户原有修改区分开，形成可复核的变更清单。任何清理、提交、合并和发布操作都不自动执行。

### Phase 6.2：接口契约与隐私/错误边界

- 用 Android MockWebServer 测试当前服务端契约：`/api/model-health` 的 `chatQuota`、公告历史、交接码、聊天 SSE 和搜索来源路径。
- 用服务端自身 `npm test` 验证 `deepseek-chat-local` 的 handoff、公告、搜索及既有路由没有回归。
- 保留现有 `public/app.js` 的 `https://api.ip.sb/geoip` 查询和大陆、省市、港澳台映射；移动端 mapper 与该行为一致，不另造第二套地区政策。
- 交接操作捕获普通失败，但必须重新抛出 `CancellationException`，避免页面退出或协程取消被错误显示成失败。
- 在交接页说明 IP 归属的用途、查询来源、缓存范围和失败影响；不把 IP 或交接码写入日志，也不新增服务端持久化。

### Phase 6.3：Release Candidate 验证

重新执行全量单测、Debug/Release 构建和签名检查，记录 APK 体积、版本、证书指纹和校验和。若 `emulator-5554` 可用，安装最终 Debug APK 覆盖现有包，验证冷启动、数据迁移、交接页、设置页、公告、聊天发送和关键错误状态，并清空 logcat 后检查崩溃签名。

### Phase 6.4：合并前交接包

生成一份报告，包含：已验证需求、命令与结果、产物路径、变更范围、已知外部限制、回滚方式，以及交给用户执行的 Phase 6.5 清单。报告明确标注本阶段没有执行 `git merge`、`git tag`、GitHub Release 或生产部署。

## 设计原则

1. 先验证当前行为，再只修正能影响 Release Candidate 的问题。
2. 移动端与服务端协议以当前实际字段为准，旧字段保持兼容。
3. 未知用量、IP 查询失败和公告不可用都显示为可理解的降级状态，不伪造成功或零值。
4. 本阶段的证据必须能由用户在本机重新执行；截图和设备检查不能替代单元测试与构建检查。
5. 不触及知识库历史文件或 Web 端非本阶段功能；Compose 应用继续只保留已归档会话功能。

## 验收标准

- Android 全量 `testDebugUnitTest` 通过，失败数和错误数为 0。
- `assembleDebug` 与 `assembleRelease` 均成功，Release APK 可由当前签名验证。
- Android API contract tests 覆盖当前 `/api/model-health`、公告、交接码和聊天/搜索关键路径。
- `deepseek-chat-local` 的 `npm test` 通过。
- 交接取消回归测试通过，IP 隐私说明在四种语言中可解析。
- Release Candidate 报告写明 6.5 尚未执行，并列出用户可直接操作的命令。
