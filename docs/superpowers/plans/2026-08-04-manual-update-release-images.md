# 手动检查更新与 Release 图片详情 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 Android 端增加“设置 → 关于 → 检查更新”入口，并以可滚动 Material 3 弹窗展示 GitHub Release 正文和按原比例约束的图片。

**Architecture:** `MainActivity` 继续作为更新状态和下载流程的唯一所有者，`AppNavHost`/`AboutScreen` 只传递手动检查回调与忙碌状态。服务端已有的 `changelog` 作为 Release body 输入，纯 Kotlin 解析器抽取 HTTPS 图片并清理正文，再由 Coil 图片组件和现有 `MarkdownRenderer` 在自定义滚动弹窗中展示。

**Tech Stack:** Kotlin、Jetpack Compose Material 3、Coil Compose、Retrofit/kotlinx.serialization、JUnit 5、AssertJ。

## Global Constraints

- 不修改 Expo 配置；当前项目是原生 Jetpack Compose Android 项目。
- 不修改 web 项目第一阶段的 `/api/apk/version` 协议；只消费其已经返回的 `changelog` 和 `githubReleaseUrl`。
- 不改变自动更新的“5 秒后检查、Release 生效、已跳过版本抑制、下载后打开安装器”行为。
- 所有外部 Release 图片只允许 HTTPS，加载失败不能阻塞更新正文或 APK 下载。
- 不把现有 `.backups/`、`artifacts/`、`docs/*.png` 等未跟踪产物加入提交。

---

### Task 1: 增加 Release 元数据和图片解析器

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ReleaseNotesParser.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdateRepository.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ReleaseNotesParserTest.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdateRepositoryTest.kt`

**Interfaces:**
- Produce `data class ReleaseImage(val url: String, val alt: String)`.
- Produce `data class ReleaseNotesContent(val markdown: String, val images: List<ReleaseImage>)`.
- Produce `fun parseReleaseNotes(markdown: String): ReleaseNotesContent`.
- Extend `ApkUpdateDto` and `ApkUpdateInfo` with nullable `githubReleaseUrl` defaulting to `null`.

- [ ] **Step 1: Write the failing parser tests**

Pass this body to `parseReleaseNotes`:

```text
## Changes
![first](https://github.com/user-attachments/assets/one)
<img alt="second" src="https://github.com/user-attachments/assets/two">
![first again](https://github.com/user-attachments/assets/one)
http://example.invalid/not-allowed.png
```

Assert that `images.map { it.url }` is exactly the two HTTPS URLs in first-seen order, the duplicate and HTTP URL are omitted, and `content.markdown` contains `## Changes` but no Markdown image marker or HTML `<img` tag. Add a repository test asserting `githubReleaseUrl` from `ApkUpdateDto` is copied to `ApkUpdateInfo`.

- [ ] **Step 2: Run the focused tests and verify the expected RED failure**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*ReleaseNotesParserTest' --tests '*ApkUpdateRepositoryTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: parser symbols are missing and the new assertions fail before production implementation exists.

- [ ] **Step 3: Implement the minimal parser and metadata mapping**

Use HTTPS-only regular expressions for Markdown image syntax and `<img src="...">`, append each URL once, replace matched image markup with an empty string, and preserve all other Markdown. Add `githubReleaseUrl` serialization fields and map the DTO field in `ApkUpdateRepository.checkUpdate`.

- [ ] **Step 4: Run the focused tests and verify GREEN**

Run the same focused Gradle command. Expected: all selected tests pass with zero failures.

- [ ] **Step 5: Commit the data-layer change**

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ReleaseNotesParser.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdateRepository.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ReleaseNotesParserTest.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdateRepositoryTest.kt
git commit -m "feat(update): parse release images"
```

### Task 2: Add the About-page manual check entry and state flow

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/UpdateCheckStatusDialog.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/navigation/AppNavHost.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdatePolicy.kt`
- Test: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdatePolicyTest.kt`

**Interfaces:**
- Add `internal fun shouldShowManualApkUpdate(info: ApkUpdateInfo): Boolean` which only requires `hasUpdate` and a non-null version code.
- Add optional `isCheckingForUpdate: Boolean = false` and `onCheckForUpdate: () -> Unit = {}` parameters to `AboutScreen`.
- Thread the same callback/state through `AppNavHost`.
- `MainActivity` invokes the repository for both automatic and manual checks; manual checks show status for up-to-date/failure and bypass the skipped-version suppression.

- [ ] **Step 1: Write the failing manual-policy test**

Add a test with `ApkUpdateInfo(hasUpdate = true, latestVersionCode = 8, ...)` asserting `shouldShowManualApkUpdate(info)` is true even when the existing `shouldShowApkUpdate(info, 8)` is false; add a stale/no-version case asserting false.

- [ ] **Step 2: Run the policy test and verify RED**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*ApkUpdatePolicyTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: the new helper is missing.

- [ ] **Step 3: Implement the entry and root-owned manual check flow**

Add a `SystemUpdate` About row with a progress indicator while checking. Hoist `updateInfo`, dialog flags, and a small status enum into the Activity Compose root before `AppNavHost`; keep auto errors silent, but show a status dialog for manual errors and no-update results. Add the status dialog using existing `checkUpdate`, `upToDate`, `upToDateMessage`, `checkFailed`, `retry`, and `ok` translations.

- [ ] **Step 4: Run policy and compile-focused tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests '*ApkUpdatePolicyTest' --tests '*AboutLinksTest' --tests '*SettingsSectionsTest' --no-daemon --no-configuration-cache --console=plain
```

Expected: all selected tests pass.

- [ ] **Step 5: Commit the manual entry change**

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/UpdateCheckStatusDialog.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/navigation/AppNavHost.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/about/AboutScreen.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/MainActivity.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdatePolicy.kt app/src/test/kotlin/asia/ownbangdream/yunoseek/data/repository/ApkUpdatePolicyTest.kt
git commit -m "feat(update): add manual check entry"
```

### Task 3: Replace the update dialog with the scrollable Release detail surface

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/UpdateDialog.kt`
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt` only if a missing Release-link label is needed

**Interfaces:**
- Keep `UpdateDialog`'s existing download/later callbacks and force-update behavior.
- Add `releaseUrl: String?` to the dialog input.
- Render `parseReleaseNotes(changelog.orEmpty())` as cleaned Markdown plus image list.

- [ ] **Step 1: Add a small parser/UI contract test if a new pure sizing helper is introduced**

If image sizing is represented by a pure helper, test that a 1200×675 image fits the content width without changing its 16:9 ratio and that a portrait image is capped at 240dp. Do not add a screenshot test solely to exercise Compose layout.

- [ ] **Step 2: Implement the scrollable dialog**

Use a Material 3 `Dialog`/`Surface` with `DialogProperties(usePlatformDefaultWidth = false)`, a max width of 420dp, a content max height around 80% of the screen, a `LazyColumn` for notes/images, and a pinned action row. Use Coil `AsyncImage`, rounded clipping, `ContentScale.Fit`, content-width constraints, and a 240dp maximum image height. Add an optional clickable GitHub Release URL below the images.

- [ ] **Step 3: Compile the UI and run all relevant unit tests**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon --no-configuration-cache --console=plain
```

Expected: exit code 0.

- [ ] **Step 4: Commit the Release detail dialog**

```powershell
git add app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/components/UpdateDialog.kt app/src/main/kotlin/asia/ownbangdream/yunoseek/i18n/Translations.kt
git commit -m "feat(update): show release notes and images"
```

### Task 4: Full verification and emulator acceptance

**Files:**
- No additional source files; inspect the final diff and generated artifacts only.

- [ ] **Step 1: Run the full verification build**

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon --no-configuration-cache --console=plain
```

Expected: exit code 0 and no failed tests.

- [ ] **Step 2: Install the debug APK and verify the About flow with ADB**

```powershell
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop asia.ownbangdream.yunoseek
adb shell monkey -p asia.ownbangdream.yunoseek 1
```

Navigate to 设置 → 关于 and capture a screenshot showing the “检查更新” row. Tap it and capture the checking/up-to-date state. Use a local test body in unit coverage for images; if the live Release contains no images, record that the live endpoint currently has no image markup rather than claiming a runtime image display.

- [ ] **Step 3: Inspect final Git state**

```powershell
git status --short --untracked-files=no
git log --oneline --decorate -8
```

Expected: no tracked unstaged changes; only the intended feature commits are present. Leave existing untracked backups and ADB artifacts untouched.

