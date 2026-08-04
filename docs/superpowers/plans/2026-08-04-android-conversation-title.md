# Android 会话自动标题实施计划

## 目标

让 Android 首条用户消息在首个助手回复成功完成后，复用 web 端已经上线的 `POST /api/summarize`，由服务端配置的小模型生成会话标题并写入本地会话记录；标题生成失败不影响正常回复，仍保留默认标题。

## 约束与已确认事实

- 当前 Android 是原生 Jetpack Compose，不按 Expo 项目处理。
- `deepseek-chat-local/server.js` 已提供 `POST /api/summarize`，服务端负责选择标题模型、清洗标题并限制长度。
- Android 已有 Retrofit `YunoSeekApi.summarize` 和摘要 DTO，但 `ChatRepository`、`ChatViewModel` 尚未串起调用。
- 新会话是延迟创建的：`newConversation()` 只清空选中会话，首条消息发送时才创建 Room 会话。
- 标题请求必须只发送首条用户文本；图片-only 消息没有可供服务端摘要的文本时，不发起摘要请求。

## 实施步骤

1. 在 `ChatViewModelStreamingTest` 增加首条消息成功后调用摘要接口并更新会话标题的失败测试，同时覆盖摘要失败不改变聊天错误状态。
2. 调整 `SummarizeRequestDto` 以携带 web 端所需的 `locale`，保留已有 `model` 字段的兼容性；增加 `ChatRepository.summarizeConversation`，统一调用 API 并返回标题。
3. 让 `ChatViewModel.sendMessage` 在写入首条用户消息前记录是否为空会话；只有助手流正常结束且首条消息是非空文本时，后台请求摘要并调用 `updateConversationTitle`。摘要请求异常只记录为可忽略的后台失败，不覆盖助手回复状态。
4. 运行相关单元测试、全量 Android JVM 测试和 debug 构建；若构建成功，安装到现有 x86_64 模拟器，发送一条新消息并打开会话抽屉，确认默认标题被摘要标题替换。
5. 查看最终 diff 和 git 状态，保留用户已有未跟踪备份/截图文件不动，仅提交本次相关源文件、测试和计划文档。

## 验证标准

- 首条文本消息的 `/api/summarize` 请求包含 `messages` 和当前 `locale`，且不会把摘要失败显示成聊天失败。
- 第二条消息、重试消息不会重复触发自动标题。
- SSE 返回错误或被取消时不会写入摘要标题。
- 既有 `/api/summarize` DTO/API 测试、ChatViewModel 流式测试和构建全部通过。
