# Release & Signing Checklist (#38, #45, #53, #54)

## 1. Version Synchronization
Update all three places together before tagging a release:
- `README.md` current release row (e.g. `v2.0.0`)
- `androidApp/build.gradle.kts`: `versionCode` (increment) and `versionName` (`"2.0.0"`)
- `iosApp/SkillCircle.xcodeproj/project.pbxproj`: `CURRENT_PROJECT_VERSION` (increment) and `MARKETING_VERSION` (`2.0.0`) across both `SkillCircle` and `SkillCircleTests` Debug/Release configurations — `iosApp/iosApp/Info.plist` must keep `CFBundleShortVersionString = $(MARKETING_VERSION)` and `CFBundleVersion = $(CURRENT_PROJECT_VERSION)` (never literal values).
- `iosApp/SkillCircleTests/SkillCircleTests.swift`: update `testAppBundleVersionMatchesReleaseAndBuildSettings` to match the new `MARKETING_VERSION` and `CURRENT_PROJECT_VERSION`.

Tag format: `v<versionName>-<short-label>` (e.g. `v2.0.0-liquid-glass`).

## 2. Android Release Signing (Never Commit Secrets)

### Generate a release keystore (one-time, outside the repository)
Store the keystore outside git (e.g. `~/.android-keystores/skillcircle-release.jks`) and keep a secure offline backup of both the file and passwords:
```bash
mkdir -p ~/.android-keystores
keytool -genkeypair -v \
  -keystore ~/.android-keystores/skillcircle-release.jks \
  -alias skillcircle \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```
`.gitignore` ignores `*.jks`, `*.keystore`, `*.p12`, `*.pfx`, `*.pepk`, `local.properties`, and `keystore.properties` so secrets cannot be committed accidentally.

### Configure signing credentials
`androidApp/build.gradle.kts` reads signing credentials from **environment variables first** (CI secrets), then falls back to **`local.properties`** (local, gitignored). Blank values are ignored so an empty env var does not mask `local.properties`.

| Environment Variable (CI) | `local.properties` Key | Notes |
| --- | --- | --- |
| `SKILLCIRCLE_KEYSTORE_PATH` | `signing.storeFile` | Absolute path or path relative to repo root |
| `SKILLCIRCLE_KEYSTORE_PASSWORD` | `signing.storePassword` | Keystore password |
| `SKILLCIRCLE_KEY_ALIAS` | `signing.keyAlias` | Key alias inside keystore |
| `SKILLCIRCLE_KEY_PASSWORD` | `signing.keyPassword` | Key password |

Local `local.properties` example (do not commit):
```properties
signing.storeFile=/Users/you/.android-keystores/skillcircle-release.jks
signing.storePassword=REPLACE_WITH_STORE_PASSWORD
signing.keyAlias=skillcircle
signing.keyPassword=REPLACE_WITH_KEY_PASSWORD
```

In CI (e.g. GitHub Actions):
1. Store the base64-encoded keystore and passwords as encrypted repository secrets.
2. Decode the keystore to `$RUNNER_TEMP/skillcircle-release.jks` at runtime.
3. Export the four `SKILLCIRCLE_*` environment variables and pass `-PrequireReleaseSigning=true` (or `SKILLCIRCLE_REQUIRE_SIGNING=true`).
4. Remove the temporary keystore file after the job finishes (or rely on ephemeral runners).

Fail-fast guards in `androidApp/build.gradle.kts`:
- **Partial config rejected:** setting 1–3 of the 4 signing keys fails the Gradle build with the list of missing keys.
- **Missing keystore file rejected:** pointing `storeFile` at a nonexistent path fails immediately.
- **Strict release mode:** `-PrequireReleaseSigning=true` (or `SKILLCIRCLE_REQUIRE_SIGNING=true`) fails if signing credentials are missing, preventing an accidentally unsigned release APK.

### Build and verify the release APK
```bash
# Strict signed release build (fails if signing secrets are missing)
./gradlew :androidApp:assembleRelease -PrequireReleaseSigning=true

# Unsigned compile check (no secrets needed)
./gradlew :androidApp:assembleRelease

# Verify APK signature (using Android SDK build-tools apksigner)
apksigner verify --print-certs androidApp/build/outputs/apk/release/androidApp-release.apk
```
Check that the APK is signed (not `androidApp-release-unsigned.apk`), `isDebuggable` is `false`, and the signing certificate matches the expected SHA-256 fingerprint before uploading or distributing.

## 3. Code Shrinking & Resource Shrinking Policy (#45)

**Current default:** `isMinifyEnabled = false` and `isShrinkResources = false`.

**Reason:** Shrinking is intentionally kept **off by default** until a signed, shrunk release APK passes the full device smoke test matrix below against live Supabase (`Auth`, `Postgrest`, `Realtime`, `Storage`), `Ktor`, `kotlinx.serialization`, `Compose`, and `Haze` blur rendering. Flipping R8 on without a live release-APK smoke test risks runtime crashes from stripped serializers, reflection metadata, or dynamically referenced resources.

**Opt-in shrinking test build:**
```bash
./gradlew :androidApp:assembleRelease -PenableReleaseShrinking=true
# Combined strict signing + shrinking verification:
./gradlew :androidApp:assembleRelease -PrequireReleaseSigning=true -PenableReleaseShrinking=true
```
(Environment variable equivalent: `SKILLCIRCLE_ENABLE_SHRINKING=true`.)

Files supporting R8 shrinking:
- `androidApp/proguard-rules.pro` — keeps `kotlinx.serialization` serializers/companions, `com.skillcircle.backend.**`, `com.skillcircle.model.**`, `io.github.jan.supabase.**`, stack-trace mapping attributes (`SourceFile, LineNumberTable`), and suppresses optional Ktor/OkHttp platform warnings.
- `androidApp/src/main/res/raw/keep.xml` — preserves `@drawable/ic_stat_skillcircle`, which is resolved dynamically via `Resources.getIdentifier(...)` in `Platform.android.kt`.

When testing a shrunk build:
1. Archive `androidApp/build/outputs/mapping/release/mapping.txt` with the release so crash stack traces can be deobfuscated.
2. Verify there are no unexpected R8 missing-class warnings in the build output.
3. Run the entire **Release APK Smoke Test Matrix** below on a real device/emulator.
4. Only after a shrunk build passes every check should the default in `androidApp/build.gradle.kts` be switched to `true`.

## 4. iOS Signing & Archive
1. Copy `iosApp/Config.xcconfig.template` to `iosApp/Config.xcconfig` (gitignored; included automatically by `iosApp/Base.xcconfig`) and fill in your `DEVELOPMENT_TEAM` (and optionally override `PRODUCT_BUNDLE_IDENTIFIER`; `SkillCircleTests` derives `$(inherited)Tests`).
2. Open `iosApp/SkillCircle.xcodeproj`, verify Push Notifications capability matches `iosApp/iosApp/SkillCircle.entitlements` (or archive via CLI with `xcodebuild -project iosApp/SkillCircle.xcodeproj -scheme SkillCircle -configuration Release -archivePath build/SkillCircle.xcarchive archive`). Note that free Personal Teams do not support APNs (`aps-environment`).
3. Verify `iosApp/iosApp/PrivacyInfo.xcprivacy` is included in **Copy Bundle Resources** and passes Xcode Archive validation with zero privacy manifest warnings (check especially for any required reason API warnings surfaced from compiled Kotlin/Native, Skiko, Compose Multiplatform, or Ktor frameworks).
4. **Deployment target & architectures (#51):** `IPHONEOS_DEPLOYMENT_TARGET` is pinned to `15.0` across the project, `SkillCircle`, and `SkillCircleTests` configurations (never `RECOMMENDED_IPHONEOS_DEPLOYMENT_TARGET`). Simulator builds target **Apple Silicon (`arm64`)** only (`EXCLUDED_ARCHS[sdk=iphonesimulator*] = x86_64`, no `iosX64` target) because Compose Multiplatform 1.11.1+ dropped `iosX64`.
5. **Minimum iOS 15.0 smoke test (#51):** Before releasing, smoke-test on an iOS 15.0 device/simulator (where available) including the non-glass `.ultraThinMaterial` tab bar and toast fallback behind `if #available(iOS 26.0, *)` in `iosApp/iosApp/ContentView.swift` and the pre-iOS 16 badge path (`applicationIconBadgeNumber`) in `iosApp/iosApp/SkillCircleApp.swift`.
6. **Version & build increments (#53):** Keep `CFBundleShortVersionString` as `$(MARKETING_VERSION)` and `CFBundleVersion` as `$(CURRENT_PROJECT_VERSION)` in `iosApp/iosApp/Info.plist`. For **every** TestFlight or App Store upload (even when `MARKETING_VERSION` is unchanged), increment `CURRENT_PROJECT_VERSION` across both targets (via Xcode **General → Identity → Build**, `CURRENT_PROJECT_VERSION=<N>` on `xcodebuild`, or Xcode Organizer's **Manage Version and Build Number** on upload). After archiving, confirm both **Xcode Organizer** and the iOS **Settings** app display the expected version and build (currently `2.0.0 (2)`).

### App Store Connect Privacy Nutrition Labels (`PrivacyInfo.xcprivacy`, #48)
Keep the App Store Connect **App Privacy** answers synchronized with `iosApp/iosApp/PrivacyInfo.xcprivacy` (`NSPrivacyTracking = false`, `NSPrivacyTrackingDomains = []`):

| App Store Connect Category | Data Type (`NSPrivacyCollectedDataType`) | SkillCircle / Supabase Source | Linked to User | Tracking | Purpose |
| --- | --- | --- | --- | --- | --- |
| Contact Info | `EmailAddress` | `auth.users.email`, `profiles.email` | Yes | No | App Functionality |
| Contact Info | `Name` | `profiles.first_name`, `profiles.last_name` | Yes | No | App Functionality |
| Contact Info | `PhoneNumber` | `profiles.phone` (optional) | Yes | No | App Functionality |
| Identifiers | `UserID` | `auth.users.id`, `profiles.id`, `@username` | Yes | No | App Functionality |
| Identifiers | `DeviceID` | `device_tokens.token` (APNs push token) | Yes | No | App Functionality |
| Location | `CoarseLocation` | User-entered city/neighborhood (`profiles.location`, `workshops.location`) | Yes | No | App Functionality |
| User Content | `PhotosorVideos` | Profile photos in `avatars` storage bucket (`avatar_url`, `secondary_avatar_url`) | Yes | No | App Functionality |
| User Content | `EmailsOrTextMessages` | Direct chat messages (`chat_messages.body`, `chat_threads.subtitle_preview`) | Yes | No | App Functionality |
| User Content | `CustomerSupport` | Moderation/safety reports (`reports.reason`, `reports.details`) | Yes | No | App Functionality |
| User Content | `OtherUserContent` | Bio, skills, achievements, work links, swap proposals, scheduled classes, reviews, community posts | Yes | No | App Functionality |
| Other Data | `OtherDataTypes` | Date of birth (`dob_*`), occupation, experience years, language, availability/swap mode, course progress | Yes | No | App Functionality |

Required Reason APIs declared in `NSPrivacyAccessedAPITypes`:
- `NSPrivacyAccessedAPICategoryUserDefaults` — `CA92.1` (app-only preferences in `Platform.ios.kt` and one-time legacy session migration in `SkillCircleApp.swift`).

### Privacy Policy, Terms & In-App Account Deletion (#55)
1. **App Store Connect legal URLs:** Ensure the exact URLs declared in `AppLinks` (`composeApp/src/commonMain/kotlin/com/skillcircle/model/SkillCircleFeatures.kt`) are live over HTTPS and entered verbatim in App Store Connect:
   - Privacy Policy URL: `https://skillcircle.app/privacy`
   - Terms of Service URL: `https://skillcircle.app/terms`
   In-app links are exposed on **Create Account** (sign-up screen), **Account** ("Privacy and safety"), and **Account settings** ("Privacy policy" and "Terms of service").
2. **Deploy the account-deletion Edge Function:**
   ```bash
   supabase functions deploy delete-account
   ```
   Confirm `supabase/schema.sql` has been applied (includes the `"Users can delete own avatars"` DELETE policy on `storage.objects`, the `enforce_history_log_invariants` DELETE fix, and the expanded `public.delete_my_account_data()` RPC).
   `supabase/functions/delete-account/index.ts` deletes uploaded avatar objects under `avatars/<uid>/`, calls `public.delete_my_account_data()`, and deletes the `auth.users` row via `auth.admin.deleteUser(uid)`.
   The client fails closed if the Edge Function is unreachable or returns a non-2xx status — it never claims deletion succeeded while `auth.users` still exists.
3. **End-to-end throwaway account verification (before submission):**
   - [ ] Sign up with a throwaway email on iOS, complete onboarding, upload a profile avatar, and create a swap request, chat message, and scheduled class.
   - [ ] Verify Privacy Policy and Terms of Service links open in Safari from both **Create Account** and **Account settings**.
   - [ ] Tap **Account settings → Delete account**, confirm the dialog, and wait for `"Account permanently deleted."` and navigation back to Onboarding.
   - [ ] In Supabase Dashboard, confirm the user is gone from **Authentication → Users**, `public.profiles`, `public.swap_requests`, `public.chat_threads`, `public.chat_messages`, `public.scheduled_classes`, `public.history_logs`, and **Storage → avatars** (`<uid>/`).
   - [ ] Confirm attempting to sign back in with the deleted credentials fails.

## 5. Release APK Smoke Test Matrix

Install the signed release APK cleanly (uninstall any debug build first, since signatures differ):
```bash
adb uninstall com.skillcircle.app || true
adb install androidApp/build/outputs/apk/release/androidApp-release.apk
```

Also run automated checks before distributing:
```bash
./gradlew :composeApp:testAndroidHostTest
./gradlew :androidApp:lintDebug
# Device/emulator UI tests (debug instrumentation):
./gradlew :androidApp:connectedDebugAndroidTest
```

Mark each release APK flow `[x]` on a physical device or emulator before publishing (record device model, Android API, versionName/versionCode, and whether shrinking was enabled):

| Flow | Required Checks | Status |
| --- | --- | --- |
| **Login** | Empty/invalid validation errors, real email sign-in, session persists after force-stop & reopen, `skillcircle://auth/callback` deep link (confirmation/reset), logout clears user state, User A → User B account switch leaks no data | [ ] |
| **Profile** | Onboarding (teach skill, learn skill, availability, DOB), edit profile & photo picker/avatar upload, contact visibility, privacy/terms links, change email/password, delete account confirmation dialog | [ ] |
| **Explore** | Live catalog loads (no serialization error), search matches `@username`/name/skills, literal `%`/`_`/`\` do not act as wildcards, category/sort filters, reciprocal match %, unknown mentor ID shows Not Found | [ ] |
| **Swap** | Request swap with future date/time slot & credit cost check, `0` credits disables send, receive/accept/decline/counter-propose on second account, duplicate/self-swap blocked | [ ] |
| **Chat** | Realtime send & receive across two accounts, in-thread schedule invite acceptance (recipient only), keyboard (`adjustResize`) keeps composer visible, notification small icon (`ic_stat_skillcircle`) renders & tap opens thread, unknown thread ID shows Not Found | [ ] |
| **Wallet** | Trusted credit ledger loads balance/earned/spent totals without serialization loss, All/Earned/Spent filters work, workshop join blocks full workshops & zero-balance users | [ ] |
| **Schedule & Timetable** | Day filter, schedule future class, reschedule, cancel, and both-side completion update state cleanly and survive restart | [ ] |
| **Offline & Shrinking Checks** | Airplane mode cold start shows read-only offline banner & Retry recovers; if built with `-PenableReleaseShrinking=true`, confirm zero `NoClassDefFoundError` / `SerializationException` / missing drawable crashes in `adb logcat` and verify Haze blur renders cleanly | [ ] |
