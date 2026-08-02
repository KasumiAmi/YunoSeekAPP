# QQ、GitHub、Microsoft 账户与引继码迁移设计

## 范围确认

- 当前工作分支：`feature/compose-rewrite`。
- 当前 Android 客户端是原生 Jetpack Compose，不是原版 main 的 Expo 项目；本设计不引入 Expo、React Native 或 Expo Router。
- Web 服务端位于 `C:\Users\Toyama Kasumi\Desktop\deepseek-chat-local`，继续使用现有 Node.js `server.js`。
- 第一批只接入 QQ、GitHub、Microsoft；其余平台不进入本轮实现。
- 登录是可选的。没有完成第三方登录的用户仍可以使用现有访客模式和引继码。

## 目标

1. 为 Web 和原生 Android 提供统一的 YunoSeek 账户身份。
2. 支持 GitHub、Microsoft、QQ 的 OAuth/OIDC 登录，并把第三方身份映射到内部账户。
3. 把现有引继码从“长期同步凭证”逐步降级为访客恢复码和一次性账户认领入口。
4. 登录后可以在 Web 与 Android 间同步聊天快照，不要求用户重复输入引继码。
5. 在没有第三方平台凭据时，所有新增登录入口保持关闭，不影响现有功能。

## 非目标

- 不强制所有用户登录。
- 不把 OAuth Access Token 暴露给浏览器 JavaScript 或 APK。
- 不使用邮箱作为跨平台账户的唯一主键，也不因为邮箱相同而自动合并两个第三方账户。
- 不在本轮接入百度、微博、支付宝。
- 不把模型 API、管理员接口和公开公告接口全部改造成强制登录接口；账户层先服务于同步、恢复和账户设置。

## 方案选择

### 方案 A：Node 服务内置 OAuth 适配器（采用）

在现有 `server.js` 同进程中增加小型账户模块，使用 Node 18 自带的 `fetch`、`crypto` 和文件 API，不新增认证 SaaS 或运行时数据库依赖。每个平台只负责授权码交换和用户资料读取，内部统一产出 `{ provider, subject, profile }`。

优点是与现有引继码文件存储、Web 部署和 Android API 直接兼容，QQ 也可以用同一套服务端回调。缺点是需要自行维护回调安全、会话和三家平台的响应差异，因此所有 OAuth 逻辑必须有单元测试并默认关闭。

### 方案 B：托管认证服务

实现速度较快，但 QQ 支持情况、国内网络可用性、数据驻留和长期服务费用不确定，不适合作为这三个平台的共同基础。

### 方案 C：独立 Keycloak/身份网关

长期能力更强，但会增加部署、升级和运维组件；当前项目已有 Node 服务和文件型持久化，投入明显超过本阶段需要。

## 总体架构

```text
Web / Compose Android
        │
        │ 访问 /auth/{provider}/start
        ▼
YunoSeek Node 服务
        │  state + 回调校验 + code 换 token
        ▼
QQ / GitHub / Microsoft
        │  provider subject + profile
        ▼
AccountStore ── OAuthIdentityStore ── SessionStore
        │
        ├── Web：HttpOnly session cookie
        ├── Android：短期一次性 app ticket → app session token
        └── AccountSnapshot：复用现有 handoff 快照合并规则
```

### 内部账户标识

第三方身份使用二元键：

```text
provider = github | microsoft | qq
subject  = provider 返回的稳定用户 ID
```

`OAuthIdentity(provider, subject)` 必须唯一；昵称、头像和邮箱只是可更新资料。Microsoft 需要同时保留 issuer/tenant 信息以避免不同发行方的 subject 碰撞，GitHub 使用用户数字 ID，QQ 使用 QQ OAuth 返回的稳定 OpenID/UnionID（以实际接口返回值为准）。

### 文件持久化

继续沿用当前单 Node 进程的文件存储，但把账户数据放入独立目录：

```text
data/auth/accounts/<accountId>.json
data/auth/identities/<sha256(provider:subject)>.json
data/auth/sessions/<sha256(sessionToken)>.json
data/auth/oauth-transactions/<sha256(state)>.json
data/auth/mobile-tickets/<sha256(ticket)>.json
```

所有写入使用“随机临时文件 + rename”的原子写法。文件中不保存 provider Access Token；若未来需要调用第三方 API，必须另行设计加密存储和轮换。

## OAuth 流程

### Web

1. 前端从 `/api/auth/config` 获取当前已配置且启用的提供商列表。
2. 用户点击提供商按钮，跳转 `/auth/{provider}/start?client=web`。
3. 服务端生成随机 `state`，保存提供商、回调目标、创建时间和可选 PKCE verifier，并设置短期 HttpOnly 事务 Cookie。
4. 服务端跳转到第三方授权页。
5. `/auth/{provider}/callback` 同时校验 `state`、事务 Cookie、有效期和一次性消费状态。
6. 服务端用授权码换取 token，再向 provider 用户资料接口读取稳定 subject。
7. 查找或创建内部账户，创建 30 天 HttpOnly、Secure、SameSite=Lax 会话 Cookie。
8. 首次登录时返回账户状态页；已有访客快照时提供“绑定并合并当前数据”操作，而不是静默覆盖。

### Android

当前分支不使用 Expo Linking 或 WebView OAuth。Compose 客户端通过系统浏览器打开：

```text
/auth/{provider}/start?client=android&returnTo=yunoseek://auth/callback
```

第三方回调完成后，服务端创建短期一次性 mobile ticket，并跳转回 App 自定义 scheme。App 将 ticket 发送到 `/api/auth/mobile/exchange`，服务端只允许消费一次并返回 App 专用会话 token。Token 存入现有 Android 安全存储层，API 请求通过 `Authorization: Bearer` 发送。

服务端绝不把 provider Client Secret、Access Token 或长期账户数据放入 Intent URI。生产环境应把自定义 scheme 逐步替换为 HTTPS App Link；自定义 scheme 仅作为当前 APK 的兼容回调。

## 三个平台适配

### GitHub

- 使用 GitHub OAuth App 的 authorization code 流程。
- 配置 Homepage URL 和 Authorization callback URL。
- 基础登录调用用户资料接口；只有在确实需要邮箱时才请求 `user:email`。
- 内部身份使用 GitHub 数字用户 ID，不使用邮箱作为主键。
- provider 返回错误、用户拒绝或资料接口失败时，不创建半成品账户。

### Microsoft

- 使用 Microsoft identity platform v2 authorization code + OIDC。
- 配置支持的账户类型、Web redirect URI、Client ID 和服务端 Client Secret。
- 请求 `openid profile email`；用户资料优先使用 OIDC/Graph 返回的稳定 ID。
- 校验 `state` 和 OIDC `nonce`；若 provider 配置支持，则同时使用 PKCE。
- issuer/tenant 信息写入 OAuthIdentity，避免多租户 subject 冲突。

### QQ

- 使用 QQ互联/腾讯开放平台网站应用的 OAuth2 授权码流程。
- 配置 AppID、AppKey/Secret（以当前控制台字段为准）、网站域名和精确回调地址。
- 服务端处理 QQ 的文本/JSONP 风格响应差异，并将 OpenID/UnionID 规范化为 subject。
- 不把 QQ SDK 嵌入当前 APK；Android 和 Web 统一走服务端浏览器流程，减少 native SDK 与当前 Compose 工程的耦合。
- QQ 控制台、测试账号和应用审核属于上线前配置项；未配置时前端不显示 QQ 按钮。

## 会话和安全边界

- Web 会话 Cookie：`HttpOnly; Secure; SameSite=Lax; Path=/`，服务端只保存 token 的 SHA-256。
- OAuth transaction 有效期 10 分钟，state 只能消费一次；回调失败后立即删除事务记录。
- 登录、绑定、移动端 ticket 交换和引继码认领均限制频率，并记录失败原因的脱敏日志。
- 所有 redirect target 必须使用允许列表，只允许站内 HTTPS 地址和固定 App callback scheme，禁止开放重定向。
- 账户绑定必须在已有登录会话内完成；不同 provider 即使返回相同邮箱，也要求用户明确确认后才可绑定。
- 引继码继续使用现有哈希文件名，但账户认领成功后立即轮换旧 token；旧 token 不再拥有账户快照的长期读写权。

## 引继码迁移

### 访客继续使用

没有账户会话时，现有 `/api/handoff/create|pull|push|rotate` 行为保持兼容。引继码仍可支持 Web 与 Android 的恢复，但界面文案明确为“访客同步/恢复码”。

### 登录后绑定

新增 `POST /api/auth/handoff/claim`：

1. 要求已有账户会话和有效引继码。
2. 读取引继码快照，与账户快照按现有 conversation ID、updatedAt、删除标记和 cardFavorites 规则合并。
3. 将合并结果写入账户快照。
4. 标记引继码已认领并旋转新码，返回新的账户同步状态。

### 登录后自动同步

新增账户快照接口，沿用 `sanitizeHandoffSnapshot` 和 `mergeHandoffConversations`，而不是复制一套合并规则：

```text
GET  /api/auth/me
GET  /api/auth/account/snapshot
POST /api/auth/account/snapshot
POST /api/auth/handoff/claim
```

Web 和 Android 登录成功后先提交本地快照，再接受服务端合并结果；冲突按现有 updatedAt 规则处理，不能用空快照覆盖已有账户数据。

## 配置和上线策略

新增配置只放在服务端环境变量或未提交的本地配置中。示例配置必须只包含空值：

```text
YUNOSEEK_AUTH_ENABLED=false
YUNOSEEK_AUTH_BASE_URL=https://yunoseek.ownbangdream.asia
YUNOSEEK_AUTH_SESSION_SECRET=<server-only-random-secret>
YUNOSEEK_GITHUB_CLIENT_ID=
YUNOSEEK_GITHUB_CLIENT_SECRET=
YUNOSEEK_MICROSOFT_CLIENT_ID=
YUNOSEEK_MICROSOFT_CLIENT_SECRET=
YUNOSEEK_QQ_APP_ID=
YUNOSEEK_QQ_APP_SECRET=
```

某个平台的字段不完整时，该平台单独 disabled，不影响其他平台和访客模式。开发、预发布、生产使用不同的 Client ID、Secret 和 callback URL。

## 测试策略

Node 端使用现有 `node --test`：

- state/nonce/PKCE 生成、过期、重复消费和错误 provider。
- Cookie 解析、会话哈希、过期和登出。
- GitHub、Microsoft、QQ 的授权 URL、token 响应和用户资料解析；使用固定 provider fixture，不请求真实平台。
- provider subject 映射唯一性；同邮箱不同 provider 不自动合并。
- 账户快照空数据、双端合并、updatedAt 冲突、删除标记和 payload 上限。
- 引继码认领成功后旋转旧码、重复认领失败、无会话认领失败。
- mobile ticket 一次性消费、过期和错误 app callback。
- 未配置凭据时 `/api/auth/config` 返回空 provider 列表，现有 handoff 测试继续通过。

Android 端补充纯 JVM 测试，覆盖：

- OAuth callback ticket 的 URL 解析和非法 scheme 拒绝。
- session token 持久化/清除。
- NetworkClient 在有 token 时添加 Bearer header、无 token 时保持匿名请求。
- 登录成功后触发账户快照同步，失败时不清空本地 Room 数据。

## 完成判据

1. 三个平台均有独立适配器、配置开关和失败路径；缺少凭据时不会显示按钮。
2. Web 能完成登录、刷新页面保持会话、登出和账户身份查询。
3. Android 能通过系统浏览器完成登录，并消费一次性 ticket 返回 App 会话。
4. 旧用户的引继码仍可恢复；绑定后数据合并且旧码旋转。
5. Web 与 Android 使用同一内部账户快照同步。
6. 现有 Node 测试、Android 单元测试和 Debug 构建全部通过；不改动原版 main。
