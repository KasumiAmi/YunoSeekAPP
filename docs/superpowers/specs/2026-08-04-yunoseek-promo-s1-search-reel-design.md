# YunoSeek Promo S1 / S4 Reel Design

## Goal

Improve the portrait promo's character-choice scene so the six character profiles and mascot cutouts read clearly at video size, rotate with intentional transitions, and make the smart-search scene easy to reconfigure with three user-supplied screenshots.

## Design

S1 keeps the left-side headline and turns the right side into a vertical profile rail. Six real profile screenshots are displayed as overlapping layers, with the active card enlarged to approximately 500×880 CSS pixels. Each card enters from the right with a short opacity/scale transition while the previous card exits left. The sequence order is Yuno, Miyako, Arale, Ritsu, Nonoka, and Viola, matching the official character slugs and the app's character naming.

The existing `#s1-ghost` remains the Yuno cutout and uses `assets/characters/ganso_yuno.webp`. Additional cutout layers use the supplied `ganso_miyako.webp`, `ganso_arale.webp`, `ganso_ritsu.webp`, and `ganso_nonoka.webp`. Viola has no supplied cutout, so the profile screenshot remains the evidence layer without an invented replacement illustration.

S4 uses three stacked phone captures controlled by a single `SEARCH_SCREENSHOTS` array near the top of the timeline script. The array contains three working local defaults and is intentionally easy to copy/paste over. The three images crossfade and make a small poker-card-like vertical/scale move within the existing scene duration.

All other scene timings, composition dimensions, copy, and existing element IDs stay unchanged. The larger evidence frames use `object-fit: cover` and preserve the top of the Android screen so the app identity and controls remain legible.

## Acceptance criteria

- S1 shows six profile layers, in the order Yuno → Miyako → Arale → Ritsu → Nonoka → Viola.
- `#s1-ghost` references `assets/characters/ganso_yuno.webp`; the four supplied ganso assets appear in matching character layers.
- S1 has visible crossfade/slide/scale transitions between profile layers and ghost layers.
- S4 has exactly three configurable screenshot paths in `SEARCH_SCREENSHOTS` and three visible image layers.
- S2, S3, S4, and S5 evidence frames are larger without overflowing the 1080×1920 canvas.
- HyperFrames check reports zero errors and zero warnings; the rendered MP4 remains portrait, 30fps, and 45 seconds.
