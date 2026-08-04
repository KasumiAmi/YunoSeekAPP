# 智能搜索意图判断验证记录

日期：2026-08-04

## 变更范围

- Web 服务新增 `smart-search-intent.js`，负责高置信度规则、模糊问题的模型判断、结构化结果解析和超时降级。
- `server.js` 在 `/api/chat` 中统一调用意图判断；判断为需要搜索时复用现有 AnySearch、工具调用和 `yuno-search` SSE 链路。
- `config.json` 新增 `smartSearchIntentProvider`。`apiKey` 保持空值，`baseUrl` 为空时沿用 `titleProvider.baseUrl`，由部署者填写意图模型密钥。
- `config.example.json` 增加同名空配置示例；备份保存在 Web 项目的 `.backups/smart-search-intent-20260804/`，未删除。
- Android 源码本轮未修改，因此不需要重新编译 APK。

## 行为验收

- “梦限大播到第几集了”等放送/剧集进度问题：命中 `media-progress`，不额外调用意图模型，进入现有搜索链路。
- 明确要求联网、搜索、引用来源：直接进入搜索链路。
- 新闻、天气、价格、版本等带明显时效性的主题：保留现有直接规则。
- 翻译、总结、写作、附件分析和闲聊：不调用意图模型，不搜索。
- 其他模糊问题：只在 `webSearch=true` 时调用一次意图模型；模型返回 true 才搜索，返回 false 不搜索。
- 意图模型未配置、超时、HTTP 错误、返回非法 JSON 或被取消：fail-closed，继续普通聊天，不阻断响应。
- 搜索开关关闭：不调用意图模型，也不调用 AnySearch。
- 工具调用缺少或返回非法 query 时：回退到最新用户消息，避免显式搜索静默失效。
- 未向 `/api/config` 暴露意图模型 URL、模型名或密钥。

## 验证结果

在 `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local` 执行：

- `node --test test/smart-search-intent.test.mjs`：23 通过，0 失败。
- `npm test`：147 测试，138 通过，0 失败，9 个因本地未启动 Bestdori/Museum 服务而按既有规则跳过。
- `node --check server.js; node --check smart-search-intent.js`：通过。
- `config.json` 与 `config.example.json` JSON 解析：通过。
- Android 仓库 `git diff --check`：通过。
- 备份校验：`server.js`、`config.json` 当前文件与备份文件均可读，且 SHA-256 与变更前记录不同，说明备份保留的是修改前原件。

## 部署前事项

1. 在部署机的 `config.json` 中仅填写 `smartSearchIntentProvider.apiKey`；若标题模型 base URL 不是目标 SenseNova 地址，再显式填写 `smartSearchIntentProvider.baseUrl`。
2. 重启 Web 服务后，用 `webSearch=true` 验证一个模糊问题和一个“播到第几集”问题；检查正常回答及 `yuno-search` 来源事件。
3. `.backups/smart-search-intent-20260804/` 含修改前配置备份，不应加入发布包或提交到版本库；Web 项目的 `.gitignore` 已补充忽略 `.backups/`。
