# 移动端 Bearer 会话修复设计

## 背景

网页端登录使用 `yunoseek_session` HttpOnly Cookie，Compose Android 登录完成 mobile ticket exchange 后使用 `Authorization: Bearer <sessionToken>`。当前服务端只从 Cookie 读取会话，导致 Android 登录后首次账户快照同步返回 401；Android 网络拦截器又把任意 401 当作会话失效并清空 DataStore，于是出现账户名称短暂显示后自动退出。

## 目标与边界

- 让服务端同时接受现有 Web Cookie 和 Android Bearer 会话。
- 让 Android 网络层不再因任意接口的 401 清除本地会话。
- 在账户快照同步这一明确的认证边界处理真正的 401，避免无效会话无限保留。
- 保持现有 OAuth provider、mobile ticket、Web Cookie、匿名模式和 Room 数据不变。
- 不记录或输出 session token。

## 方案

服务端在 `getSessionFromRequest` 内集中解析请求凭证：优先读取规范格式的 `Authorization: Bearer <token>`，没有 Bearer 时继续读取 `yunoseek_session` Cookie；后续仍使用同一套 token hash、过期和账户查找逻辑。这样 Web 与 Android 共享会话校验，不复制认证逻辑。

Android 的 `AuthSessionInterceptor` 只读取 DataStore 并添加 Bearer header，401 响应原样交给 Retrofit。`AuthSyncCoordinator` 只对账户快照同步抛出的 HTTP 401 清除会话；网络异常、服务端 5xx、解析失败等仍保留本地 session，等待下一次前台同步。主聊天 API 或公开认证接口的 401 不再误触发退出。

## 测试与验收

- Node：已建立的账号通过 Bearer 请求可被 `getSessionFromRequest` 识别；Cookie 路径继续通过；无效或过期 Bearer 仍返回空会话。
- Android：保存 session 后仍附加 Bearer；任意 API 401 不清除 session；账户同步明确收到 401 时才清除；普通同步异常保留 session。
- 运行 Node 全量测试、Android 相关 JVM 测试与 Debug 编译。
- 真机通过 Microsoft 登录回到 App 后，账户信息保持显示，并可完成账户快照同步。
