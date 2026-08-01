# 搜索结果展示设计

## 背景

Phase 5.8-B 的消息数据层已经将服务端 `yuno-search`/`search_results` 事件原样保存到 assistant 消息的 `searchResults` 字段，但消息气泡没有展示这部分信息。用户只能看到正文，无法确认回答引用了哪些网页，也无法回看搜索来源。

服务端当前发送的稳定形状是：

```json
{
  "status": "done",
  "sources": [
    {
      "title": "Example",
      "url": "https://example.com/article",
      "snippet": "A short summary",
      "site": "example.com",
      "date": "",
      "read": true,
      "content": ""
    }
  ]
}
```

客户端仍需要兼容历史缓存和其他兼容服务可能发送的裸数组、`results`/`items`/`data` 包裹对象，以及 `link`/`href` 等常见字段。

## 目标

1. 在 assistant 消息正文下方展示可读的搜索结果来源。
2. 让用户可以快速看到来源数量、标题、站点和摘要，并在需要时打开原网页。
3. 解析失败不得影响正文渲染、消息历史加载或流式结束流程。
4. 保持当前消息气泡的视觉层级，遵循 Material 3 的低干扰、可折叠和触控反馈规范。
5. 不把服务端原始 JSON 暴露给普通用户，也不让非网页协议链接触发外部跳转。

## 非目标

- 本阶段不改服务端搜索协议，不重新请求或刷新搜索结果。
- 本阶段不实现独立的全屏搜索详情页、网页预览或离线缓存。
- 本阶段不改变 assistant 正文中已有 Markdown 链接的行为。

## 方案

### 数据解析

新增纯 Kotlin 的 `SearchResultParser`，将原始 JSON 转为不可变的展示模型：

- `SearchResults`：`status`、`sources`。
- `SearchSource`：`title`、`url`、`snippet`、`site`、`date`、`read`。

解析规则：

- 支持顶层数组，以及顶层对象中的 `sources`、`results`、`items`、`data` 数组；必要时递归寻找第一个数组以兼容旧服务端包装。
- 标题按 `title` → `name` → URL → 本地化的未知标题回退。
- URL 按 `url` → `link` → `href` 读取；只允许 `http` 或 `https`，否则来源仍可展示但不可点击。
- 摘要按 `snippet` → `summary` → `description` → `content` → `text` → `page_content` 读取。
- 站点按 `site` → `source` → `source_name` → `publisher` 读取；为空时从 URL 的 host 推导。
- 结果按 URL 去重，最多展示 10 条；无 URL 的条目按标题去重。
- JSON 非法、空数组或字段类型不符时返回空来源列表，不抛异常。

解析器不依赖 Compose，便于用 JVM 单元测试覆盖协议变体。

### 消息 UI

新增 `SearchResultsCard`，放在 assistant 消息正文之后、时间戳之前：

- 默认收起，标题行显示搜索图标、`searchedPages` 数量和展开/收起箭头。
- 展开后以紧凑的 MD3 surface 容器呈现来源列表；每条来源包含标题、站点/host 和最多两行摘要。
- 有合法 `http(s)` URL 时，来源行可点击，通过 `LocalUriHandler` 打开；无效 URL 行保持静态，避免把不可信字段交给系统 Intent。
- 消息气泡宽度沿用现有 assistant 内容宽度，不额外占满屏幕。
- 展开状态按消息 ID 保存于该消息项的 Compose 状态中；列表回收后可重新收起，不写入数据库。
- `searchResults` 为空、解析失败或无可展示来源时不显示空卡片，保证旧消息视觉不变化。

### 本地化

复用现有 `searchResults`、`searchedPages`、`sourceLink` 词条；新增一个来源标题回退词条（四种语言），避免从原始数据拼接固定中文。公告等服务端获取内容不参与本阶段的 locale 刷新逻辑。

## 安全与稳定性

- 仅接受 `http`/`https` scheme，过滤 `javascript:`, `intent:`, `file:` 等协议。
- UI 层使用 `runCatching`/解析器安全返回，不在组合期间抛出 JSON 异常。
- 截断标题、站点和摘要的过长文本，避免异常服务端数据撑大消息列表。
- 不在日志中输出完整搜索 JSON。

## 验收标准

1. 服务端真实 `{status,sources}` JSON 能显示来源数量和来源卡片。
2. 裸数组、`results` 包装、别名字段、重复 URL 和非法 URL 有单元测试覆盖。
3. 非法 JSON 不抛异常且不显示空卡片。
4. 点击合法来源可以打开浏览器；非法协议不产生跳转。
5. assistant 正文、reasoning、附件、流式 spinner 的现有布局不回归。
6. JVM 测试、debug 编译通过，并在连接的测试机上安装后完成搜索结果截图验收。
