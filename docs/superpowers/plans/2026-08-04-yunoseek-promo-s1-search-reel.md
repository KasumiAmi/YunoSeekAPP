# YunoSeek Promo S1 / S4 Reel Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the character-choice scene legible and animated with six profile/cutout states, enlarge all real app captures, and add a three-image search screenshot configuration point.

**Architecture:** Keep the single HyperFrames composition and current scene timings. Add layered, absolutely positioned profile/cutout elements to S1 and a three-layer capture reel to S4; drive both with the existing paused GSAP timeline. Store all user-editable search paths in one `SEARCH_SCREENSHOTS` array.

**Tech Stack:** HyperFrames HTML, CSS, local PNG/WEBP assets, GSAP timeline, PowerShell/Node verification, Android ADB screenshots.

## Global Constraints

- Preserve the 1080×1920 portrait composition and 45-second timeline.
- Preserve existing scene start times, durations, track indexes, and unrelated `data-*` attributes.
- Use only local assets; no CDN or runtime network fetches.
- Keep `#s1-ghost` as the Yuno ghost element and point it to `assets/characters/ganso_yuno.webp`.
- Use official slug mapping: `yuno`, `miyako`, `arale`, `ritsu`, `nonoka`; Viola remains screenshot-only.
- The search reel must expose exactly three easy-to-replace paths in `SEARCH_SCREENSHOTS`.

### Task 1: Add failing structure tests

**Files:**
- Create: `video/tests/s1-search-reel.test.mjs`

- [ ] **Step 1: Write the failing test**

```js
import assert from "node:assert/strict";
import fs from "node:fs";
import test from "node:test";

const html = fs.readFileSync(new URL("../index.html", import.meta.url), "utf8");

test("S1 exposes six profile layers and the supplied Yuno ghost asset", () => {
  assert.match(html, /id="s1-ghost"[^>]*data-character="yuno"/);
  assert.match(html, /assets\/characters\/ganso_yuno\.webp/);
  assert.equal((html.match(/class="profile-reel-card/g) ?? []).length, 6);
  assert.equal((html.match(/class="ghost-reel-layer/g) ?? []).length, 5);
});

test("S4 exposes one three-path screenshot configuration", () => {
  assert.match(html, /const SEARCH_SCREENSHOTS = \[/);
  const config = html.match(/const SEARCH_SCREENSHOTS = \[(.*?)\];/s)?.[1] ?? "";
  assert.equal((config.match(/assets\//g) ?? []).length, 3);
  assert.equal((html.match(/class="search-reel-card/g) ?? []).length, 3);
});
```

- [ ] **Step 2: Run test to verify it fails**

Run: `node --test tests/s1-search-reel.test.mjs`

Expected: FAIL because the current composition has one profile capture, no `data-character` attribute, no six-layer reel, and no `SEARCH_SCREENSHOTS` array.

### Task 2: Capture six profile states from the active x86_64 emulator

**Files:**
- Create: `video/assets/emulator/profile-yuno-5556.png`
- Create: `video/assets/emulator/profile-miyako-5556.png`
- Create: `video/assets/emulator/profile-arale-5556.png`
- Create: `video/assets/emulator/profile-ritsu-5556.png`
- Create: `video/assets/emulator/profile-nonoka-5556.png`
- Create: `video/assets/emulator/profile-viola-5556.png`

- [ ] **Step 1: Confirm the active device**

Run: `C:\Users\Toyama Kasumi\Downloads\platform-tools\adb.exe devices`

Expected: `emulator-5556` is `device` and reports the x86_64 emulator.

- [ ] **Step 2: Capture each profile state**

Use the visible app character selector/profile surface, save each screenshot with the exact filename above, and capture a matching UI dump beside each image for identity verification.

- [ ] **Step 3: Verify identity from screenshots**

Use visual inspection and the UI dump text to confirm each profile name before wiring it into S1. If Viola cannot be opened as a profile, use the available real screenshot and keep the screenshot-only fallback.

### Task 3: Implement S1 profile and ghost reels

**Files:**
- Modify: `video/index.html` CSS profile/ghost rules and S1 markup/timeline

- [ ] **Step 1: Implement the six profile cards**

Add six `profile-reel-card` layers inside `#s1-stage`, each with `data-character`, the matching local screenshot, and an accessible alt label. Keep Yuno as the initial visible card and retain `#s1-profile` as the selected main Yuno card for Studio compatibility.

- [ ] **Step 2: Implement supplied ghost layers**

Keep `#s1-ghost` as the Yuno layer and add four sibling ghost layers with matching character identifiers. Use the supplied four `ganso_*` assets; keep Viola screenshot-only rather than inventing an asset.

- [ ] **Step 3: Add GSAP transitions**

Use deterministic offsets inside S1's existing 3.62–10.22s interval. Crossfade cards with `opacity`, `x`, and `scale`, and crossfade matching ghost layers. Do not extend the scene duration or alter other scenes' timing.

- [ ] **Step 4: Run the structure test**

Run: `node --test tests/s1-search-reel.test.mjs`

Expected: PASS.

### Task 4: Enlarge evidence captures and add S4's configurable three-card reel

**Files:**
- Modify: `video/index.html` CSS capture sizing, S2/S3/S4/S5 markup, and timeline

- [ ] **Step 1: Increase capture dimensions**

Set profile and phone capture widths to the larger safe values from the design, keeping `object-fit: cover`, top alignment, and canvas-safe offsets.

- [ ] **Step 2: Add the `SEARCH_SCREENSHOTS` configuration**

Place exactly three local defaults in the array:

```js
const SEARCH_SCREENSHOTS = [
  "assets/emulator/search-complete-5556.png",
  "assets/emulator/search-loading-5556.png",
  "assets/emulator/search-home-5556.png",
];
```

Keep the three `<img>` layers visible in the DOM so the user can replace only these paths.

- [ ] **Step 3: Animate the three search cards**

Use a staggered crossfade with slight rotation and vertical movement across S4's existing 24.18–33.74s interval. Keep the gold search pill and copy unchanged.

- [ ] **Step 4: Run the structure test**

Run: `node --test tests/s1-search-reel.test.mjs`

Expected: PASS with exactly six profile cards and three search cards.

### Task 5: Verify, render, and review

**Files:**
- Modify: `video/index.html` only if verification identifies a real issue
- Create: `video/snapshots-s1-search-reel/`
- Update: `video/renders/yunoseek-promo-draft.mp4`

- [ ] **Step 1: Run HyperFrames checks**

Run: `npm run check`

Expected: 0 errors, 0 warnings, and no runtime/layout/motion issues.

- [ ] **Step 2: Capture S1 and S4 snapshots**

Run: `npx hyperframes snapshot --at 4,5,6,7,8,9,25,27,29,31 --output snapshots-s1-search-reel`

Expected: enlarged right rail, readable phone captures, and visible transitions without overflow.

- [ ] **Step 3: Render the MP4**

Run: `npm run render`

Expected: 45-second H.264 MP4 at 1080×1920 and 30fps.

- [ ] **Step 4: Reopen the Studio preview**

Use `http://localhost:3017/#project/video` in the in-app browser, inspect S1 and S4 visually, and leave the Studio tab ready for further editing.
