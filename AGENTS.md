# YunoSeek APP

Native Android client (Kotlin + Jetpack Compose + Material 3 + Hilt + Room) for `https://yunoseek.ownbangdream.asia` (`deepseek-chat-local` backend).

## Build & Test Commands
- Unit tests: `.\gradlew.bat :app:testDebugUnitTest --console=plain`
- Debug APK: `.\gradlew.bat :app:assembleDebug --console=plain`
- Release APK: `.\gradlew.bat :app:assembleRelease --console=plain`

## Conventions
- `ServiceEndpoint.BASE_URL` must remain `https://yunoseek.ownbangdream.asia` (standard HTTPS 443).
- Keep `yunoseek://auth/callback` OAuth deep link unchanged.
- Never use `.fallbackToDestructiveMigration()` on `YunoSeekDatabase`; always provide explicit Room migrations.
- All user-facing UI strings must provide 4 locales (`zh-CN`, `zh-HK`, `zh-TW`, `ja-JP`) in `i18n/Translations.kt`.
