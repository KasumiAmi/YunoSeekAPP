# Compose 身份、用量与公告体验实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task with verification checkpoints.

**Goal:** 在 Compose 应用中补齐自动/手动引继码、按用户本地 Token 统计、IP 归属展示、知识库入口移除、公告玻璃胶囊和设置页全站 Token 信息卡。

**Architecture:** 保留服务端现有引继码、公告和 /api/model-health 协议；新增独立的本地 Token DataStore 分桶和 IP 归属缓存。聊天流解析 provider usage，成功结束时只向当前引继码桶累加一次；设置页单独持有服务端全站用量状态。侧栏底部角色行打开引继码摘要，完整管理页负责恢复和同步。

**Tech Stack:** Kotlin、Jetpack Compose Material 3、Hilt、DataStore Preferences、Retrofit/kotlinx.serialization、OkHttp SSE、JUnit 5/AssertJ/Mockito、Robolectric。

## Global Constraints

- 不修改 deepseek-chat-local 的引继码协议或数据结构；IP 查询使用原网页已有的 https://api.ip.sb/geoip。
- 只移除知识库入口和知识库页面；会话列表归档动作、Routes.ARCHIVE 和已归档会话页必须保留。
- 引继码用量是当前设备本地统计；全站 Token 是服务端 chatQuota.totalTokens，两者不得混用。
- 首次自动创建引继码失败不能阻塞聊天；IP 查询失败不能隐藏引继码或本地用量。
- 所有新生产逻辑先有一个会失败的测试，再写最小实现；每个红/绿循环都运行对应 Gradle 测试。
- Material 3 大数字使用 displaySmall/必要时 headlineLarge，元数据显示用 titleSmall/labelMedium，不自定义夸张字号。
- 保护当前工作区已有未提交改动；提交时只暂存本计划明确产生的文件。

---

### Task 1: 建立 usage、IP 映射和 SSE usage 的可测试数据层

**Files:**
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/usage/TokenUsage.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/usage/TokenUsageCodec.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/usage/TokenUsageRepository.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/ip/IpInfo.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/ip/IpInfoMapper.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/IpInfoDto.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseEvent.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseParser.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/NetworkClient.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/di/NetworkModule.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/usage/TokenUsageCodecTest.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/ip/IpInfoMapperTest.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/sse/SseParserTest.kt

**Interfaces:**
- data class TokenUsageSnapshot(val totalTokens: Long = 0, val updatedAt: Long? = null).
- object TokenUsageCodec with encode(Map<String, TokenUsageSnapshot>) and decode(String?) functions; malformed/null JSON returns emptyMap().
- class TokenUsageRepository(context: Context) exposes observe(token: String?): Flow<TokenUsageSnapshot> and suspend add(token: String, delta: Long); non-positive delta and blank token are no-ops.
- data class IpAttribution(val ip: String, val location: String, val country: String?, val organization: String?, val isMainlandChina: Boolean).
- object IpInfoMapper with map(IpInfoDto): IpAttribution; this contains the exact mainland province/city, Hong Kong/Macau/Taiwan, and ISP keyword tables ported from the backup web implementation.
- data class SseEvent.Usage(val totalTokens: Long) is emitted even when the SSE JSON has no choices.

- [ ] Step 1: Add red tests for usage codec and IP mapping.

    @Test
    fun usage_buckets_round_trip_without_mixing_tokens() {
        val raw = TokenUsageCodec.encode(
            mapOf("a" to TokenUsageSnapshot(12, 100), "b" to TokenUsageSnapshot(8, 200))
        )
        assertThat(TokenUsageCodec.decode(raw)["a"]?.totalTokens).isEqualTo(12)
        assertThat(TokenUsageCodec.decode(raw)["b"]?.totalTokens).isEqualTo(8)
    }

    @Test
    fun mainland_location_uses_mapped_province_city_and_localized_isp() {
        val result = IpInfoMapper.map(
            IpInfoDto(
                ip = "1.2.3.4",
                country = "China",
                region = "Guangdong",
                city = "Shenzhen",
                organization = "China Mobile"
            )
        )
        assertThat(result.location).isEqualTo("广东 深圳 · 中国移动")
        assertThat(result.isMainlandChina).isTrue()
    }

    @Test
    fun special_regions_use_three_explicit_chinese_labels() {
        assertThat(IpInfoMapper.map(IpInfoDto(country = "Hong Kong")).location).isEqualTo("中国香港")
        assertThat(IpInfoMapper.map(IpInfoDto(country = "Macau")).location).isEqualTo("中国澳门")
        assertThat(IpInfoMapper.map(IpInfoDto(country = "Taiwan")).location).isEqualTo("中国台湾")
    }

- [ ] Step 2: Run the focused tests and verify the expected missing-symbol failures.

Run: .\gradlew.bat :app:testDebugUnitTest --tests "*TokenUsageCodecTest" --tests "*IpInfoMapperTest"

Expected: FAIL because the new data classes and mapper do not exist yet; fix test-only typos before implementing.

- [ ] Step 3: Add the smallest codec/repository and IP DTO/mapper implementation.

Use Json { ignoreUnknownKeys = true; encodeDefaults = true } for the codec. Use a dedicated DataStore name (token_usage) for the repository, update one JSON map inside store.edit, clamp additions with coerceAtLeast(0), and expose the selected token bucket with map. Copy the backup’s tables exactly, deduplicate blank/repeated region/city labels, and fall back to the original API organization when no ISP keyword matches.

- [ ] Step 4: Add red SSE usage tests, then extend the parser.

Add tests for a usage-only frame, camelCase total, snake_case input/output fields, and a frame containing both usage and delta. For example:

    @Test
    fun usage_frame_is_parsed_without_choices() {
        val events = parser.parse("data: {\"usage\":{\"total_tokens\":37}}\n\n")
        assertThat(events).containsExactly(SseEvent.Usage(37))
    }

Run: .\gradlew.bat :app:testDebugUnitTest --tests "*SseParserTest"

Expected: the new test fails before SseEvent.Usage/usage extraction exists. Then parse usage and usageMetadata before the choices early return, accepting total_tokens, totalTokens, totalTokenCount, prompt_tokens + completion_tokens, input_tokens + output_tokens, and provider camelCase equivalents. Preserve existing delta, reasoning, search, [DONE], and partial-tag behavior.

- [ ] Step 5: Add the external IP API service and Hilt binding.

Create IpInfoApi with @GET("geoip") suspend fun getIpInfo(): IpInfoDto. Add a generic JSON Retrofit service factory beside the existing YunoSeek factory in NetworkClient, then bind IpInfoApi at https://api.ip.sb/ with the short-timeout client. Do not change the existing YunoSeekApi factory signature or its base URL.

- [ ] Step 6: Run the focused green tests and commit only this task’s files.

Run: .\gradlew.bat :app:testDebugUnitTest --tests "*TokenUsageCodecTest" --tests "*IpInfoMapperTest" --tests "*SseParserTest"

Expected: all focused tests pass. Inspect git diff --name-only and stage only Task 1 files before a commit named feat: add token usage and ip attribution data layer.

### Task 2: Integrate local per-handoff usage and move global quota state out of ChatViewModel

**Files:**
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ModelUsageRepository.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/di/RepositoryModule.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModel.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/TokenUsageEstimator.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/TokenUsageEstimatorTest.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ModelUsageRepositoryTest.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatViewModelTokenUsageTest.kt

**Interfaces:**
- data class ModelUsageState(val totalTokens: Long? = null, val updatedAt: Long? = null, val loading: Boolean = false, val error: Boolean = false).
- class ModelUsageRepository(private val chatRepository: ChatRepository) exposes state: StateFlow<ModelUsageState> and refresh(); a second active refresh is ignored, a failure keeps the last value and sets error = true.
- object TokenUsageEstimator with estimate(ChatRequestDto, assistant: String, reasoning: String): Long returns at least 1 for a non-empty completed response and uses the existing length/2 fallback rule.

- [ ] Step 1: Write failing estimator and model-usage repository tests.

Assert that a non-empty response produces a positive estimate, an empty response does not invent usage, a successful model health refresh exposes 1_234L, a failed second refresh keeps 1_234L and sets error, and concurrent refresh calls invoke getModelHealth() once. Run the two focused test classes and verify they fail because the new types are absent.

- [ ] Step 2: Implement ModelUsageRepository and TokenUsageEstimator.

Use a MutableStateFlow, an active Job guard or mutex, and viewModelScope-independent refresh() launched on an injected scope or repository-owned scope. Register it as a singleton through RepositoryModule. Keep the server quota nullable; never convert an unavailable quota to zero.

- [ ] Step 3: Add local usage to the chat stream.

Inject TokenUsageRepository into ChatViewModel. Remove tokenUsage, tokenUsageError, _tokenUsage, TokenUsageState, and refreshTokenUsage() from ChatUiState/ChatViewModel. In streamAssistantResponse, hold the latest SseEvent.Usage, set an error flag on SseEvent.Error, append content/reasoning as before, and after a successful collection call:

    val token = settingsRepository.settingsFlow.first().handoffToken
    val used = providerUsage ?: TokenUsageEstimator.estimate(
        request,
        assistantContent.toString(),
        reasoningContent.toString()
    )
    if (!streamHadError && !token.isNullOrBlank() && used > 0) {
        tokenUsageRepository.add(token, used)
    }

The increment is after the stream, so several usage events cannot double-count. Do not increment cancelled/error streams.

- [ ] Step 4: Update existing quota tests for the new ownership and run them.

Move the behavior assertions from ChatViewModelTokenUsageTest to ModelUsageRepositoryTest, remove sidebar-state assertions from ChatViewModel tests, and add a stream test that emits one provider usage event and checks one local increment. Run:

.\gradlew.bat :app:testDebugUnitTest --tests "*ModelUsageRepositoryTest" --tests "*TokenUsageEstimatorTest" --tests "*ChatViewModel*"

Expected: all related tests pass without the old global quota fields.

### Task 3: Add IP caching, automatic bootstrap, and complete handoff management UI

**Files:**
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/ip/IpInfoRepository.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/di/RepositoryModule.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffBootstrap.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffViewModel.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffScreen.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffViewModelTest.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/data/handoff/HandoffBootstrapTest.kt

**Interfaces:**
- data class IpInfoState(val attribution: IpAttribution? = null, val loading: Boolean = false, val error: Boolean = false).
- class IpInfoRepository(context: Context, api: IpInfoApi) exposes state: StateFlow<IpInfoState> and refresh(); it loads the last successful JSON cache, updates it after a successful request, and leaves cached data intact on failure.
- class HandoffBootstrap(settings: SettingsRepository, chatRepository: ChatRepository) exposes suspend fun ensureToken(); existing tokens are no-op, absent tokens call create and persist, and all failures are swallowed after leaving the app usable.
- HandoffUiState gains localTokenUsage: TokenUsageSnapshot, ipInfo: IpInfoState, restoreInput: String, and existing push/pull results. HandoffViewModel.restoreFromToken(input: String) pulls the entered token and persists it only after pull succeeds.

- [ ] Step 1: Add red bootstrap and handoff restore tests.

Test that bootstrap does not call create when Settings(handoffToken = "existing"), calls create and persists "new-token" when absent, and swallows create failure. Add a ViewModel test that restoreFromToken("other-token") calls pullHandoff("other-token") and then writes that token to both repositories; a failed pull must not replace the current token. Run the focused tests and verify the new behavior fails.

- [ ] Step 2: Implement cached IP repository and bootstrap.

Use a dedicated DataStore name (ip_info) to store the serialized IpInfoDto and fetch timestamp. On refresh() set loading, call IpInfoApi, map the result, persist JSON, then emit success; on non-cancellation failure emit error = true while retaining the prior attribution. HandoffBootstrap.ensureToken() must not delay the NavHost start destination.

- [ ] Step 3: Wire bootstrap into MainActivity without the Migration gate.

Inject HandoffBootstrap, keep Routes.MIGRATION and its manual migration implementation available for compatibility, but make the normal start destination Routes.CHAT. In a one-shot LaunchedEffect(settings.firstLaunch), mark first launch complete and call ensureToken() in the background. The chat screen must render whether the network call succeeds or fails.

- [ ] Step 4: Extend HandoffViewModel and screen.

Combine Settings token, TokenUsageRepository.observe(token), and IpInfoRepository.state. Refresh IP when the screen is first resumed/opened. Add an OutlinedTextField for handoffPlaceholder, an enabled restore button for non-blank input, and localized success/error text. Keep existing QR, push, pull, and create actions; show local Token count and mapped IP location below the code. Mask no data in the app UI, but make the token selectable/copyable where the existing UI supports it.

- [ ] Step 5: Run handoff tests and commit this task.

Run: .\gradlew.bat :app:testDebugUnitTest --tests "*HandoffViewModelTest" --tests "*HandoffBootstrapTest"

Expected: all handoff tests pass. Stage only Task 3 files and commit feat: add automatic handoff restore and attribution.

### Task 4: Make the sidebar role row the handoff entry and remove only the knowledge-base entry

**Files:**
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/handoff/HandoffSummaryDialog.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ConversationSidebar.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/archive/ArchiveScreen.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt
- Modify only if the renamed copy is asserted: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/archive/ArchiveViewModelTest.kt

**Interfaces:**
- ConversationSidebar removes onOpenArchive, tokenUsage, and tokenUsageError; FunctionBar contains only Web version. It adds onHandoff: () -> Unit to BottomNav and makes the avatar/name row clickable while the Settings IconButton remains independent.
- HandoffSummaryDialog(state: HandoffUiState, onRefreshIp: () -> Unit, onManage: () -> Unit, onDismiss: () -> Unit) renders code, local usage, IP attribution, and management action.

- [ ] Step 1: Add a static UI contract test or source-level assertion for the removed function-bar entries.

Assert through the existing Compose semantics/source tests that the sidebar no longer exposes archiveShort as a function-bar action and no longer exposes the global chatTokenCount pill. Keep the per-conversation archive menu test unchanged so it proves archive behavior remains.

- [ ] Step 2: Remove the knowledge-base wiring and correct archived-session wording.

Delete only the FunctionBar archive row and its ChatScreen callback. Keep Routes.ARCHIVE, ArchiveViewModel, observeArchivedConversations, and each conversation’s onArchive. Add/use archivedConversations and archivedConversationsDesc translations; set ArchiveScreen title to the new archived-session label. Remove the Translations.kt “知识库” group/key only when it has no remaining Compose consumer; do not remove archiveShort if the conversation menu still uses it, but translate it as the action “归档”.

- [ ] Step 3: Wire the role row and summary dialog.

In ChatScreen, obtain the HandoffViewModel, hold showHandoffSummary, pass onHandoff = { showHandoffSummary = true }, and render HandoffSummaryDialog. The “管理引继码” action closes the dialog and navigates to Routes.HANDOFF; the Settings icon still navigates to Routes.SETTINGS. Call vm.refreshIp() when the dialog opens, but render code and usage immediately.

- [ ] Step 4: Run UI/archive tests and inspect exact diff.

Run: .\gradlew.bat :app:testDebugUnitTest --tests "*Archive*" --tests "*ConversationSidebar*" --tests "*ChatViewModel*"

Then run rg -n "知识库|archiveDesc|onOpenArchive|chatTokenCount" app/src/main/kotlin and confirm no knowledge-base entry remains, while Routes.ARCHIVE and onArchive still exist. Commit as refactor: route sidebar identity and preserve archived conversations.

### Task 5: Move server-wide Token usage into a Material 3 Settings card

**Files:**
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModel.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsScreen.kt
- Create: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/TokenUsageCard.kt
- Create: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/TokenUsageFormatterTest.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/settings/SettingsViewModelTest.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt

**Interfaces:**
- fun formatLargeTokenCount(value: Long?): String uses locale-independent grouping (12,345,678) and returns — for null.
- SettingsViewModel exposes modelUsage: StateFlow<ModelUsageState> and fun refreshModelUsage(); it delegates to the singleton ModelUsageRepository.
- TokenUsageCard(state: ModelUsageState, onRefresh: () -> Unit) uses displaySmall for the main value, titleSmall for the heading and labelMedium for update/error metadata.

- [ ] Step 1: Add failing formatter and SettingsViewModel delegation tests.

Cover null (—), zero, thousands separators, and a seven-digit value. Verify refreshModelUsage() delegates once and retains the previous value after an error. Run the focused tests and verify they fail before the new API exists.

- [ ] Step 2: Implement the repository-backed Settings state and card.

Inject ModelUsageRepository into SettingsViewModel, keep existing theme/locale methods unchanged, and add the card near the top of the Settings LazyColumn under a usage group. Use LaunchedEffect(Unit) to refresh immediately and a repeatOnLifecycle(RESUMED) loop at a longer interval (five minutes) while the settings screen is visible. Provide an IconButton for manual refresh and show — for unavailable data.

- [ ] Step 3: Remove global quota polling from ChatScreen and update translations.

Remove viewModel.refreshTokenUsage() from the chat foreground loop and all former global-quota UI arguments. Add strings for the card title, update time, unavailable/error state, local handoff usage, IP location, manage/restore actions in all existing locales with Chinese fallback. Keep chatTokenCount only if another screen still uses it; otherwise remove it after rg confirms no references.

- [ ] Step 4: Run settings and complete unit tests.

Run: .\gradlew.bat :app:testDebugUnitTest --tests "*Settings*" --tests "*TokenUsageFormatterTest"

Expected: all settings tests pass and no ChatScreen test expects the removed global quota state.

### Task 6: Share the top-bar glass treatment with the announcement capsule and harden foreground refresh

**Files:**
- Create or modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/glass/GlassCapsule.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/ChatScreen.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBanner.kt
- Modify: app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModel.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/chat/AnnouncementViewModelTest.kt
- Modify: app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/components/AnnouncementBannerTest.kt

**Interfaces:**
- @Composable fun Modifier.glassCapsule(backdrop: Backdrop, agslEnabled: Boolean, backdropEnabled: Boolean, shape: CornerBasedShape = RoundedCornerShape(23.dp)): Modifier centralizes the current top-bar parameters and fallback branch.
- AnnouncementBanner accepts backdrop, agslEnabled, and backdropEnabled, then applies glassCapsule to the same capsule surface.

- [ ] Step 1: Add a failing announcement refresh regression test.

Test that an initial refresh followed by a second refresh replaces the latest announcement, resets dismissal when identity changes, and does not start a duplicate request while one is in flight. Keep the existing history/unread tests. Run the focused announcement tests before changing implementation; the new lifecycle/helper contract should fail only for the missing behavior.

- [ ] Step 2: Extract the existing top-bar modifier without changing its values.

Move the RoundedCornerShape(23.dp), dark/light border, LiquidGlassConfig(refractionHeight = 15.dp, refractionAmount = 12.dp, blurRadius = 4.dp, depthEffect = false, chromaticAberration = 0f), surface alpha, liquidGlass, blurGlass, and pure-color fallback into GlassCapsule.kt. Replace the private ChatTopBar branch with the helper, preserving the theme-switch/drawer backdropEnabled guard.

- [ ] Step 3: Apply the helper to AnnouncementBanner.

Pass the same backdrop and flags from ChatScreen, remove the banner’s opaque surfaceContainerLow/tonal-elevation-only treatment, and keep its padding, click target, close button, unread dot, history dialog and HTML body rendering. The banner remains a capsule below the top bar, not a full-width opaque strip.

- [ ] Step 4: Make foreground refresh explicit and verify.

Keep one repeatOnLifecycle(Lifecycle.State.RESUMED) loop: call announcementViewModel.refresh() immediately, then delay 30 seconds; cancel automatically when leaving RESUMED. Keep the mutex in the ViewModel and cancellation handling. Run:

.\gradlew.bat :app:testDebugUnitTest --tests "*Announcement*"

Expected: announcement state/history tests pass. Commit as feat: refresh announcements with shared glass capsule.

### Task 7: Full verification and handoff review

**Files:**
- Modify only if needed: files listed in the preceding tasks.
- Review: docs/superpowers/specs/2026-08-02-compose-identity-usage-announcement-design.md
- Review: docs/superpowers/plans/2026-08-02-compose-identity-usage-announcement.md

- [ ] Step 1: Run the complete unit-test suite.

Run: .\gradlew.bat :app:testDebugUnitTest

Read the complete output and record the exact test count/failures. If a test fails, add a regression test before changing production code and rerun the affected red/green cycle.

- [ ] Step 2: Assemble the debug APK.

Run: .\gradlew.bat :app:assembleDebug

Confirm exit code 0 and the generated APK path. Do not claim build success from unit tests alone.

- [ ] Step 3: Verify requirements against the actual diff.

Run:

    git diff --check
    rg -n "onOpenArchive|tokenUsageError|refreshTokenUsage|知识库|查看归档知识库" app/src/main/kotlin
    rg -n "Routes\.ARCHIVE|observeArchivedConversations|archiveConversation|SseEvent\.Usage|api\.ip\.sb|displaySmall|glassCapsule" app/src/main/kotlin

The first search must have no obsolete knowledge-base/global-sidebar references; the second must show preserved archive behavior and all new paths. Review git status --short to ensure unrelated pre-existing changes remain present and untouched.

- [ ] Step 4: Run finishing review before claiming completion.

Read the final diff, verify every requirement in the design’s acceptance list, and use the finishing-development-branch workflow to present integration options. Only after fresh test/build evidence may the final response claim completion.
