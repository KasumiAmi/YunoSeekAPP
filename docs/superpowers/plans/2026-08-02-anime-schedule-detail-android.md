# Android Anime Schedule Detail Implementation Plan
> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Extend the Android broadcast schedule with backward-compatible episode synopsis and official image details in a mobile-friendly expandable list.

**Architecture:** Keep the existing `AnimeScheduleDto`/`Episode` network contract and `ScheduleScreen` entry point. Add small pure presentation helpers for locale fallback and safe image URLs, then render the details inline in the existing episode row with Coil and a horizontal image strip.

**Tech Stack:** Kotlin, kotlinx.serialization, Jetpack Compose Material 3, Coil Compose, JUnit 5, AssertJ, Gradle.

## Global Constraints

- Only touch schedule DTO, schedule screen, schedule presentation helpers, and their tests; preserve all unrelated dirty changes from other agents.
- Preserve legacy JSON behavior when `synopsisZh`, `synopsisJa`, or `imageUrls` is absent.
- Accept only HTTPS image URLs in the Android presentation layer and display at most three distinct URLs.
- Do not bundle official images into the APK or scrape the official page at runtime.

---

### Task 1: Establish a safe Android baseline

**Files:**
- Create: `.backups/2026-08-02-anime-schedule-detail-android/` copies of the existing schedule source/test files.
- Read: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt`
- Read: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt`

- [ ] **Step 1: Back up every existing file that will be edited**

Create the backup directory and copy the current `ScheduleScreen.kt`, `ServerConfigDto.kt`, `DtoSerializationTest.kt`, and add the new helper test only after it is created. Never overwrite the backup during later edits.

- [ ] **Step 2: Run the pre-change schedule test**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.remote.dto.DtoSerializationTest" --tests "asia.ownbangdream.yunoseek.ui.screens.schedule.ScheduleViewModelTest"
```

Expected: the existing tests pass; any failure is reported before implementation changes.

### Task 2: Extend and test the Android schedule data contract

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/ServerConfigDto.kt:136-157`
- Modify: `app/src/test/kotlin/asia/ownbangdream/yunoseek/data/remote/dto/DtoSerializationTest.kt:215-270`

**Interfaces:**
- Produces `Episode.synopsisZh: String?`, `Episode.synopsisJa: String?`, and `Episode.imageUrls: List<String>` with an empty-list default.

- [ ] **Step 1: Write the failing serialization assertions**

Add a JSON fixture with both synopsis fields and three image URLs, then assert the values after `json.decodeFromString<AnimeScheduleDto>(source)`. Extend the missing-fields test with `assertThat(dto.episodes[0].imageUrls).isEmpty()`.

- [ ] **Step 2: Run the focused test and verify it fails for missing fields**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.data.remote.dto.DtoSerializationTest"
```

Expected: failure because `Episode` does not yet expose the new properties.

- [ ] **Step 3: Add the serializable fields with backward-compatible defaults**

```kotlin
@SerialName("synopsisZh") val synopsisZh: String? = null,
@SerialName("synopsisJa") val synopsisJa: String? = null,
@SerialName("imageUrls") val imageUrls: List<String> = emptyList(),
```

- [ ] **Step 4: Re-run the focused DTO tests**

Expected: all `DtoSerializationTest` tests pass, including the old payload compatibility case.

### Task 3: Add tested presentation normalization

**Files:**
- Create: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleEpisodePresentation.kt`
- Create: `app/src/test/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleEpisodePresentationTest.kt`

**Interfaces:**
- `internal fun Episode.localizedSynopsis(isJa: Boolean): String?`
- `internal fun Episode.safeImageUrls(): List<String>`

- [ ] **Step 1: Write failing helper tests**

```kotlin
@Test
fun `localized synopsis prefers requested locale and falls back`() {
    val episode = Episode(number = 1, synopsisZh = "中文", synopsisJa = "日本語")
    assertThat(episode.localizedSynopsis(isJa = false)).isEqualTo("中文")
    assertThat(episode.localizedSynopsis(isJa = true)).isEqualTo("日本語")
    assertThat(Episode(number = 2, synopsisZh = "中文").localizedSynopsis(true)).isEqualTo("中文")
}

@Test
fun `safe image urls keeps distinct HTTPS values and caps at three`() {
    val episode = Episode(number = 1, imageUrls = listOf(
        "http://insecure.example/a.jpg",
        "https://example.com/a.jpg",
        "https://example.com/a.jpg",
        "https://example.com/b.jpg",
        "https://example.com/c.jpg",
        "https://example.com/d.jpg"
    ))
    assertThat(episode.safeImageUrls()).containsExactly(
        "https://example.com/a.jpg",
        "https://example.com/b.jpg",
        "https://example.com/c.jpg"
    )
}
```

- [ ] **Step 2: Run the helper test and verify the expected missing-symbol failure**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.schedule.ScheduleEpisodePresentationTest"
```

Expected: failure because the helper file/functions do not exist.

- [ ] **Step 3: Implement the minimal normalization helpers**

Trim blank synopsis values, choose the requested language before the fallback, and filter image URLs with `startsWith("https://")`, `distinct()`, and `take(3)`.

- [ ] **Step 4: Re-run the helper tests**

Expected: both helper tests pass.

### Task 4: Render expandable episode details in the mobile schedule

**Files:**
- Modify: `app/src/main/kotlin/asia/ownbangdream/yunoseek/ui/screens/schedule/ScheduleScreen.kt:1-230`

**Interfaces:**
- Consumes `Episode.localizedSynopsis(isJa)` and `Episode.safeImageUrls()` from Task 3.
- Keeps `ScheduleContent(data: AnimeScheduleDto)` and `EpisodeRow(episode: Episode, isJa: Boolean)` call sites unchanged.

- [ ] **Step 1: Add the failing compile checkpoint for the new DTO/helper calls**

Update the screen imports and reference the new fields/helpers in `EpisodeRow`; run the schedule compile test before adding the UI body so the missing UI implementation is caught by compilation.

- [ ] **Step 2: Implement the compact row and expandable details**

Keep the existing number/date/status rendering. For episodes with a synopsis or safe image list, make the row a button-like clickable surface, show the first image as a small thumbnail, and toggle an expanded section. The expanded section uses a horizontal `LazyRow` for up to three images, a localized synopsis with fallback, and the existing `formatStaff` output. Use `rememberSaveable` keyed by episode number and `t("expanded")`/`t("collapsed")` for accessibility state text.

- [ ] **Step 3: Run the schedule unit tests and compile**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "asia.ownbangdream.yunoseek.ui.screens.schedule.ScheduleViewModelTest" --tests "asia.ownbangdream.yunoseek.ui.screens.schedule.ScheduleEpisodePresentationTest"
```

Expected: schedule tests pass and the Compose screen compiles.

### Task 5: Full Android verification

**Files:**
- Read: all modified files and backup copies.

- [ ] **Step 1: Run the full unit-test suite**

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

- [ ] **Step 2: Build the debug APK**

```powershell
.\gradlew.bat :app:assembleDebug
```

- [ ] **Step 3: Review scope and backups**

Confirm only the intended schedule files plus the new design/plan/helper files changed, and confirm every pre-existing edited source file has a readable backup under `.backups/2026-08-02-anime-schedule-detail-android/`.
