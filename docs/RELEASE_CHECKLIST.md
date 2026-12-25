# Release & Signing Checklist (#38, #45, #53, #54)

## 1. Version Synchronization
Update all three places together before tagging a release:
- `README.md` current release row (e.g. `v2.0.0`)
- `androidApp/build.gradle.kts`: `versionCode` (increment) and `versionName` (`"2.0.0"`)
- `iosApp/SkillCircle.xcodeproj/project.pbxproj`: `CURRENT_PROJECT_VERSION` (increment) and `MARKETING_VERSION` (`2.0.0`) — `iosApp/iosApp/Info.plist` reads both via build variables.

## 2. Android Release Signing (Never Commit Secrets)
Set via environment variables (CI) or `local.properties` (local, gitignored):
- `SKILLCIRCLE_KEYSTORE_PATH` / `signing.storeFile`
- `SKILLCIRCLE_KEYSTORE_PASSWORD` / `signing.storePassword`
- `SKILLCIRCLE_KEY_ALIAS` / `signing.keyAlias`
- `SKILLCIRCLE_KEY_PASSWORD` / `signing.keyPassword`

Build release APK:
```bash
./gradlew :androidApp:assembleRelease
```
Note: `isMinifyEnabled` is kept `false` until a signed release APK passes the full smoke test below with `androidApp/proguard-rules.pro`.

## 3. iOS Signing & Archive
1. Copy `iosApp/Config.xcconfig.template` to `iosApp/Config.xcconfig` (gitignored) and fill in your `DEVELOPMENT_TEAM`.
2. Open `iosApp/SkillCircle.xcodeproj`, verify Push Notifications capability matches `iosApp/iosApp/SkillCircle.entitlements`.
3. Verify `PrivacyInfo.xcprivacy` is included in **Copy Bundle Resources**.
4. Note: Simulator builds target **Apple Silicon (`arm64`)** only (`iosX64` is excluded).

## 4. Pre-Release Smoke Test
- [ ] Login / Logout / Account switch
- [ ] Onboarding with teach skill, learn skill, and availability
- [ ] Explore search & reciprocal matching
- [ ] Send, accept, decline, counter-propose swap
- [ ] Realtime chat send/receive & schedule invite
- [ ] Timetable reschedule/cancel/complete & wallet balance
- [ ] Account settings: change email/password, contact visibility, privacy/terms links, delete account
- [ ] Push notification & deep link return
