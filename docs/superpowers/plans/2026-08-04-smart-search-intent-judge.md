# 智能搜索模型辅助判定实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task with verification checkpoints.

**Goal:** 在 `deepseek-chat-local` 服务端为已开启的“智能搜索”增加模型辅助意图判断，覆盖模糊的时效性问题，同时保持 Android/web 共用的搜索授权边界。

**Architecture:** 新增 `smart-search-intent.js`，集中负责高置信度规则、模型提示词、结构化结果解析、配置规范化和轻量模型请求。`server.js` 在 `/api/chat` 中先调用这个模块，再把肯定结果接入现有的工具调用、AnySearch 查询和 `yuno-search` SSE 链路；未判断为需要搜索时不向主聊天请求提供搜索工具。`public/app.js` 和 Android 不新增本地判定，继续消费服务端的搜索事件。

**Tech Stack:** Node.js 18+、原生 `fetch`/`AbortController`、OpenAI-compatible Chat Completions、Node built-in `node:test`、现有 `server.js`/SSE/AnySearch 实现。

## Global Constraints

- 只有请求体 `webSearch` 为 `true` 时才允许调用意图模型或 AnySearch；关闭开关时两者都不得调用。
- 高置信度媒体进度规则必须直接覆盖“梦限大播到第几集了”，不依赖意图模型 API key 是否已配置。
- 意图模型只能返回 `need_search` 和可选 `confidence`；搜索查询始终来自清洗后的最后一条用户消息，不能由意图模型生成。
- 新配置使用独立的 `smartSearchIntentProvider`；`baseUrl` 可回退到 `titleProvider.baseUrl`，但绝不继承 `titleProvider.apiKey`。
- 意图模型默认使用 `sensenova-6.7-flash-lite`、非流式、temperature `0`、max tokens `64`、超时 `4000ms`；API key 在配置中保持空字符串，由用户部署时填写。
- 意图模型未配置、超时、HTTP 非 2xx、JSON 非法或字段类型错误时，必须 fail-closed 为“不搜索”，且不阻塞普通对话。
- 服务端是唯一搜索意图权威入口；不重新启用 `public/app.js` 当前固定为 `false` 的客户端预取，避免重复调用 `/api/search`。
- 修改 web 项目文件前将原文件备份到 `deepseek-chat-local/.backups/smart-search-intent-20260804/`；web 项目无 Git 仓库，不执行初始化 Git 或修改现有 Android 用户未跟踪文件。
- 每个生产逻辑改动先有失败测试，再写最小实现；测试不得读取真实配置、真实 API key 或访问真实 AnySearch。

---

### Task 1: 建立可测试的搜索意图模块

**Files:**
- Create: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/smart-search-intent.js`
- Create: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/test/smart-search-intent.test.mjs`

**Interfaces:**
- `extractLatestUserText(messages): string`：从消息数组中取最后一条 user 文本，支持字符串 content 和文本数组 content。
- `analyzeSmartSearchIntent(messages): { query: string, explicit: boolean, ruleMatched: boolean, shouldAskModel: boolean, shouldSearch: boolean, reason: string }`：只做本地规则判断，不调用网络。
- `buildSmartSearchIntentPrompt(messages): string`：提取最近最多 6 条消息，每条最多 600 个字符，只保留文本，生成给判断模型的被判断数据。
- `parseSmartSearchIntentResponse(content): { needSearch: boolean, confidence: "high"|"medium"|"low" }`：解析模型文本；任何非法结果返回 `{ needSearch: false, confidence: "low" }`。
- `resolveSmartSearchIntent(messages, { webSearchEnabled, judge }): Promise<{ query: string, explicit: boolean, shouldSearch: boolean, reason: string, modelAttempted: boolean }>`：`webSearchEnabled=false` 时立即返回 `reason: "disabled"`；规则命中时不调用 `judge`；规则无法确定时才调用 `judge`。
- `normalizeSmartSearchIntentProvider(source, titleProvider): SmartSearchIntentProvider`：生成独立配置，空 `source.baseUrl` 回退到标题 provider 的 base URL，API key 只读取 `source.apiKey`。
- `buildSmartSearchIntentRequest(provider, messages): { url, headers, body }` 和 `requestSmartSearchIntent(provider, messages, { fetchImpl, signal }): Promise<{ needSearch, confidence, attempted, reason }>`：构建并执行 OpenAI-compatible 非流式判断请求，失败返回不可用结果而不抛出业务错误。

- [ ] **Step 1: Write failing unit tests for direct rules and model gating.**

```js
test("treats anime episode progress as a high-confidence search rule", () => {
  const result = analyzeSmartSearchIntent([
    { role: "user", content: "梦限大播到第几集了" }
  ]);
  assert.equal(result.shouldSearch, true);
  assert.equal(result.shouldAskModel, false);
  assert.equal(result.reason, "media-progress");
});

test("asks the model for an ambiguous external question", async () => {
  const calls = [];
  const result = await resolveSmartSearchIntent(
    [{ role: "user", content: "这个番剧现在怎么样了" }],
    {
      webSearchEnabled: true,
      judge: async (messages) => {
        calls.push(messages);
        return { needSearch: true, confidence: "high" };
      }
    }
  );
  assert.equal(result.shouldSearch, true);
  assert.equal(result.reason, "model");
  assert.equal(calls.length, 1);
});

test("never calls the judge while smart search is disabled", async () => {
  let calls = 0;
  const result = await resolveSmartSearchIntent(
    [{ role: "user", content: "这个番剧现在怎么样了" }],
    { webSearchEnabled: false, judge: async () => { calls += 1; return { needSearch: true }; } }
  );
  assert.equal(result.shouldSearch, false);
  assert.equal(calls, 0);
});
```

Run: `node --test test/smart-search-intent.test.mjs`

Expected: FAIL because `smart-search-intent.js` and its exported functions do not exist.

- [ ] **Step 2: Implement text extraction and the conservative rule layer.**

Add patterns with these exact semantics:

```js
const explicitPattern = /(搜索|搜尋|搜一下|搜索一下|查资料|查資料|查一查|联网|聯網|给出处|給出處|引用来源|引用來源|search\s+(?:the\s+)?web|look\s*up|sources?|citations?)/i;
const mediaProgressPattern = /(播到|放送到|更新到|更新了吗|更新了嗎|第\s*[几幾\d]+\s*[集話话]|最新一集|下一集|放送时间|放送時間|播出时间|播出時間|放送日程|播出日程|播放进度|播出进度|连载到|連載到|next\s+episode|air(?:ing)?\s+schedule)/i;
const localWorkPattern = /(翻译|翻譯|translate|润色|潤色|proofread|改写|改寫|rewrite|总结|總結|summarize|概括|续写|續寫|创作|創作|作文|邮件|郵件|解释这段|解釋這段|分析这段|分析這段|附件|截图|截圖|图片|圖片)/i;
```

Preserve the existing fresh-topic behavior for weather/news/prices/releases, add `media-progress` as an independent high-confidence reason, and make greetings, simple arithmetic, empty messages, and short non-question text return `shouldAskModel: false`. Explicit requests are checked before local-work exclusions so “请联网查一下” remains authoritative.

`resolveSmartSearchIntent` must use `judge` only when the rule result is ambiguous. A judge result with `needSearch !== true` must become `shouldSearch: false`; a thrown/rejected judge must become `reason: "model-unavailable"` and `shouldSearch: false`.

- [ ] **Step 3: Run the focused tests and verify the red/green boundary.**

Run: `node --test test/smart-search-intent.test.mjs`

Expected: the direct-rule and gating tests pass after the implementation; tests for response parsing and provider requests remain red until Task 2 is complete.

- [ ] **Step 4: Commit the plan-side test/module checkpoint if the web project is still unversioned.**

The web project has no `.git` directory, so do not initialize a repository. Record the exact changed file list and keep the source copy in the backup directory; the enclosing Android repository only receives the implementation plan and later verification report.

### Task 2: Add the SenseNova intent-judge request and configuration contract

**Files:**
- Modify: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/smart-search-intent.js`
- Modify: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/test/smart-search-intent.test.mjs`
- Modify: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/server.js:548-640`
- Modify: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/config.json` (only after backup)

**Interfaces:**
- `SmartSearchIntentProvider` contains `enabled`, `baseUrl`, `apiKey`, `model`, `providerProtocol`, `apiProtocol`, `temperature`, `maxTokens`, and `timeoutMs`.
- `normalizeSmartSearchIntentProvider` returns `model: "sensenova-6.7-flash-lite"`, `temperature: 0`, `maxTokens: 64`, `timeoutMs: 4000`, and `apiProtocol: "chat-completions"` when omitted.
- `requestSmartSearchIntent` sends only the compact prompt, never attachments or the main chat system prompt.

- [ ] **Step 1: Add failing request and parser tests.**

```js
test("builds an OpenAI-compatible non-streaming intent request", () => {
  const request = buildSmartSearchIntentRequest({
    enabled: true,
    baseUrl: "https://token.example.test/v1",
    apiKey: "intent-key",
    model: "sensenova-6.7-flash-lite",
    temperature: 0,
    maxTokens: 64
  }, [{ role: "user", content: "这个番剧现在怎么样了" }]);

  assert.equal(request.url, "https://token.example.test/v1/chat/completions");
  assert.equal(request.headers.authorization, "Bearer intent-key");
  assert.equal(request.body.stream, false);
  assert.equal(request.body.model, "sensenova-6.7-flash-lite");
  assert.equal(request.body.max_tokens, 64);
});

test("fails closed on malformed model output and HTTP failures", async () => {
  const malformed = await requestSmartSearchIntent(readyProvider, [], {
    fetchImpl: async () => new Response(JSON.stringify({ choices: [{ message: { content: "not json" } }] }), { status: 200 })
  });
  const failed = await requestSmartSearchIntent(readyProvider, [], {
    fetchImpl: async () => new Response("busy", { status: 503 })
  });
  assert.equal(malformed.needSearch, false);
  assert.equal(failed.needSearch, false);
});
```

Run: `node --test test/smart-search-intent.test.mjs`

Expected: FAIL because the request builder, response parser, and provider normalizer are not implemented.

- [ ] **Step 2: Implement provider normalization and the request builder.**

Use `source.baseUrl || titleProvider.baseUrl` for the URL, `source.apiKey || ""` for the key, and never use `titleProvider.apiKey`. Normalize the URL to end in `/chat/completions`; send `Authorization: Bearer <apiKey>` and `content-type: application/json`.

Build exactly this body shape:

```js
{
  model: provider.model,
  messages: [
    { role: "system", content: SMART_SEARCH_INTENT_SYSTEM_PROMPT },
    { role: "user", content: buildSmartSearchIntentPrompt(messages) }
  ],
  temperature: 0,
  max_tokens: 64,
  stream: false
}
```

If `enabled`, URL, API key, or model is missing, return `{ attempted: false, needSearch: false, confidence: "low", reason: "unconfigured" }` without calling `fetch`. For a configured request, compose the caller abort signal with an internal `AbortController`, abort after `timeoutMs`, parse `choices[0].message.content`, strip one Markdown JSON fence, and accept only an object whose `need_search` is a boolean. Never log the prompt, response content, URL query, or authorization header.

- [ ] **Step 3: Add the blank-key configuration block after `titleProvider`.**

After making a literal backup, add this object to `config.json` without changing any existing secret or route value:

```json
"smartSearchIntentProvider": {
  "enabled": true,
  "baseUrl": "",
  "apiKey": "",
  "model": "sensenova-6.7-flash-lite",
  "providerProtocol": "openai",
  "apiProtocol": "chat-completions",
  "temperature": 0,
  "maxTokens": 64,
  "timeoutMs": 4000
},
```

Validate the file with: `node -e "JSON.parse(require('fs').readFileSync('config.json', 'utf8')); console.log('config ok')"`

Expected: `config ok`; the new provider remains unavailable until the user fills only its `apiKey` value.

- [ ] **Step 4: Run the focused provider tests.**

Run: `node --test test/smart-search-intent.test.mjs`

Expected: provider construction, true/false JSON parsing, malformed output, HTTP error, unconfigured provider, and timeout tests pass.

### Task 3: Make `/api/chat` use the shared decision and preserve the existing search pipeline

**Files:**
- Modify: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/server.js:12-32` (module import), `548-640` (config), `4407-4451` (decision and tool gate), `5050-5080` (old rule functions/tool description)
- Modify: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/test/smart-search-intent.test.mjs`
- Create: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/.backups/smart-search-intent-20260804/manifest.txt`

**Interfaces:**
- `loadServerConfig()` exposes `smartSearchIntentProvider` to the server only; `/api/config` does not expose its URL, model, or key.
- `proxyChat()` calls `resolveSmartSearchIntent(clientMessages, { webSearchEnabled, judge })` once per request.
- `explicitSearchRequest` is `decision.explicit`; `fallbackSearchRequest` is `decision.shouldSearch`.

- [ ] **Step 1: Add failing server-orchestration tests.**

Use a fixture provider with `apiKey: "intent-key"`, a fake judge, and a fake chat/search transport. The tests must assert the request count and not only the final answer:

```js
test("a false model decision does not expose the search tool", async () => {
  const decision = await resolveSmartSearchIntent(
    [{ role: "user", content: "这个番剧现在怎么样了" }],
    { webSearchEnabled: true, judge: async () => ({ needSearch: false, confidence: "high" }) }
  );
  assert.equal(decision.shouldSearch, false);
  assert.equal(decision.explicit, false);
});

test("a true model decision enters the existing fallback search path", async () => {
  const decision = await resolveSmartSearchIntent(
    [{ role: "user", content: "这个番剧现在怎么样了" }],
    { webSearchEnabled: true, judge: async () => ({ needSearch: true, confidence: "high" }) }
  );
  assert.equal(decision.shouldSearch, true);
  assert.equal(decision.reason, "model");
});
```

Run: `node --test test/smart-search-intent.test.mjs`

Expected: FAIL until the server imports and calls the shared decision path.

- [ ] **Step 2: Normalize and attach the provider in `loadServerConfig`.**

Read `fileConfig.titleProvider` first, then call `normalizeSmartSearchIntentProvider(fileConfig.smartSearchIntentProvider, titleProvider)`. Add the resulting object to the returned server config. Do not add any key, URL, or model field to the public `/api/config` JSON response.

- [ ] **Step 3: Replace the old search booleans in `proxyChat`.**

After `prepareMessagesForChat` and before building the provider request, use:

```js
const searchDecision = await resolveSmartSearchIntent(clientMessages, {
  webSearchEnabled,
  judge: (judgeMessages) => requestSmartSearchIntent(
    serverConfig.smartSearchIntentProvider,
    judgeMessages,
    { signal: requestAbort.signal }
  )
});
const explicitSearchRequest = searchDecision.explicit;
const fallbackSearchRequest = searchDecision.shouldSearch;
const smartSearchToolRound = fallbackSearchRequest &&
  serverConfig.providerProtocol !== "anthropic" &&
  serverConfig.providerProtocol !== "gemini" &&
  serverConfig.apiProtocol !== "responses";
```

This keeps explicit requests on `tool_choice: function`, lets rule/model-positive requests use the existing automatic tool selection plus compatibility fallback, and sends ordinary messages directly as a normal stream. Do not change `performSmartSearch`, `normalizeSmartSearchQuery`, `writeSmartSearchEvent`, or the result-injection path except for the tool description’s wording.

- [ ] **Step 4: Update the tool description and remove duplicate server regex ownership.**

Change the tool description to explicitly mention current public facts, broadcast/episode progress, release status, and schedule verification. Remove or stop calling the old `smartSearchWasExplicit`/`smartSearchLikelyNeeded` implementations after the new module is imported, so future rule changes have one source of truth.

- [ ] **Step 5: Run server syntax and focused integration tests.**

Run:

```powershell
node --check server.js
node --check smart-search-intent.js
node --test test/smart-search-intent.test.mjs
```

Expected: all focused tests pass; a `webSearch: false` request performs no judge/AnySearch call, a direct “请联网查一下” request skips the judge, “梦限大播到第几集了” searches without the judge, and a model-positive ambiguous question emits the existing `yuno-search` event.

### Task 4: Full verification and Android/web handoff

**Files:**
- Modify only as needed after test evidence: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/test/smart-search-intent.test.mjs`
- Create: `C:/Users/Toyama Kasumi/Desktop/ YunoSeekAPP/docs/reports/2026-08-04-smart-search-intent-verification.md`
- Preserve: `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local/.backups/smart-search-intent-20260804/`

**Interfaces:**
- Web service returns the same SSE `event: yuno-search` contract already parsed by `SseParser`.
- Android production code remains unchanged; the app’s current `ChatRequestDto.webSearch` and `SseEvent.SearchResults` paths are the compatibility surface.

- [ ] **Step 1: Run the complete web test suite.**

Run from `C:/Users/Toyama Kasumi/Desktop/deepseek-chat-local`:

```powershell
npm test
```

Expected: all existing tests and the new smart-search tests pass. If a pre-existing test relies on `webSearch: true` always exposing tools, update that test to the new explicit/rule/model-positive contract rather than weakening the implementation.

- [ ] **Step 2: Verify the no-key deployment behavior locally.**

With `smartSearchIntentProvider.apiKey` still empty, verify through the mock tests that media progress uses the rule path and an ambiguous question proceeds as ordinary chat without an intent-model request. Do not insert a real key into the repository or verification report.

- [ ] **Step 3: After the user fills the deployment key, restart the web service and test the real route.**

Use the deployed configuration with the new provider key, then send:

1. `梦限大播到第几集了` with smart search on — expected `yuno-search` source event and current search-backed answer.
2. `这个番剧现在怎么样了` with smart search on — expected intent-model request followed by search when the judge returns true.
3. The same ambiguous question with smart search off — expected no intent-model/AnySearch activity.
4. `帮我总结这段文字` with smart search on — expected no search.

- [ ] **Step 4: Install/open the existing Android debug APK and capture adb evidence.**

Use the running emulator, install the built debug APK only if Android source/build artifacts changed, open the app, enable “智能搜索”, send the media-progress question, and capture a screenshot plus UI XML showing the search source card. Since this feature changes only the server contract, do not fabricate an Android rebuild if no Android files changed; use the installed app for protocol compatibility verification.

- [ ] **Step 5: Write the verification report and inspect the final worktrees.**

Record commands, pass/fail results, server deployment key omission, and screenshot paths in `docs/reports/2026-08-04-smart-search-intent-verification.md`. Run `git status --short --branch` in the Android repo and confirm only the plan/spec/report intended by this task are tracked; confirm the web backup contains every modified original file.
