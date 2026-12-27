# SkillCircle

Swap skills, not money. A Kotlin Multiplatform + Compose Multiplatform app for Android, iOS, and Web powered by Supabase.

## Features

- **Peer skill swaps:** Structured skill taxonomy (`teach`/`want`), reciprocal match scoring, Explore search with mode/level/language/availability filters and sorting, structured swap proposals with expiry and counter-proposals, realtime chat, session scheduling/rescheduling, both-side completion, and real reviews/ratings.
- **Communities & workshops:** Member-created community posts/comments/member lists and workshops backed by Supabase with real seat capacity, FIFO waitlist notifications, and credit enforcement.
- **Safety & moderation:** In-app user blocking, reporting queue for admins, and permanent account deletion.
- **Courses & articles (backend-managed):** Courses (`public.courses`) and reading guides (`public.articles`) are loaded from Supabase and editable/publishable by admins inside the Admin dashboard without an app release. Signed-in learners can enroll and track per-lesson progress (`public.course_progress`) with real aggregate enrollment counts; offline reads fall back to clearly labeled read-only cached/sample content. See [docs/DECISIONS.md](docs/DECISIONS.md#courses-and-articles-67).

## Android APK Downloads

Tap any version below to download the Android APK directly:

| Release | Description | Download |
| --- | --- | --- |
| **v2.0.0 (Current)** | Liquid Glass redesign, Haze blur, time credits, updated adaptive icons, full-bleed carousels | [Download SkillCircle-v2.0.0-liquid-glass.apk](https://github.com/supreeththakur/Skill_Circle/releases/download/v2.0.0-liquid-glass/SkillCircle-v2.0.0-liquid-glass.apk) |
| **v1.0.0 (Previous)** | Classic UI connected strictly to live Supabase auth, realtime chat, and RLS | [Download SkillCircle-v1.0.0-classic-supabase.apk](https://github.com/supreeththakur/Skill_Circle/releases/download/v1.0.0-classic-supabase/SkillCircle-v1.0.0-classic-supabase.apk) |
| **v0.9.0 (Initial)** | Initial Compose Multiplatform release | [Download SkillCircle-v0.9.0-initial.apk](https://github.com/supreeththakur/Skill_Circle/releases/download/v0.9.0-initial/SkillCircle-v0.9.0-initial.apk) |

Browse all releases anytime on the [Releases page](https://github.com/supreeththakur/Skill_Circle/releases).

## Development & Release Docs

- **Version sync:** Android (`versionName = "2.0.0"`, `versionCode = 2`), iOS (`MARKETING_VERSION = 2.0.0`, `CURRENT_PROJECT_VERSION = 2`), and this README stay in sync.
- **iOS setup:** See [iOS Setup & Signing](#ios-setup--signing) below. Minimum supported version is **iOS 15.0** (`IPHONEOS_DEPLOYMENT_TARGET = 15.0` across project and targets). iOS simulator builds target **Apple Silicon (`arm64`)** only (`iosX64` is not enabled because Compose Multiplatform 1.11.1+ dropped Intel simulator support).
- **Android signing & release:** See [docs/RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md).
- **Android device checklist:** See [docs/ANDROID_DEVICE_TEST_CHECKLIST.md](docs/ANDROID_DEVICE_TEST_CHECKLIST.md).
- **RLS & two-user tests:** Run `supabase/tests/rls_and_two_user_tests.sql` against a local/staging Postgres database (never production data):
  ```bash
  # Local Docker Postgres (matches CI job `supabase-rls`)
  docker run --rm -d --name skillcircle-pg -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=skillcircle_test -p 5432:5432 postgres:16
  psql "postgresql://postgres:postgres@localhost:5432/skillcircle_test" -v ON_ERROR_STOP=1 -f supabase/tests/ci_bootstrap.sql
  psql "postgresql://postgres:postgres@localhost:5432/skillcircle_test" -v ON_ERROR_STOP=1 -f supabase/schema.sql
  psql "postgresql://postgres:postgres@localhost:5432/skillcircle_test" -v ON_ERROR_STOP=1 -f supabase/tests/rls_and_two_user_tests.sql
  docker stop skillcircle-pg

  # Or against local Supabase CLI (`supabase start`) / staging Postgres:
  psql "$LOCAL_DATABASE_URL" -v ON_ERROR_STOP=1 -f supabase/tests/rls_and_two_user_tests.sql
  ```
- **Shared unit tests (Android host):** Run `./gradlew :composeApp:testAndroidHostTest`.
- **Android UI tests (device/emulator):** Run `./gradlew :androidApp:connectedDebugAndroidTest` (compile-only check: `./gradlew :androidApp:assembleDebugAndroidTest`). See [docs/ANDROID_DEVICE_TEST_CHECKLIST.md](docs/ANDROID_DEVICE_TEST_CHECKLIST.md) for the repeatable phone & emulator checklist.
- **Product decisions & auth/push setup:** See [docs/DECISIONS.md](docs/DECISIONS.md).

## iOS Setup & Signing

No personal Apple Developer Team ID is committed to the Xcode project (`iosApp/SkillCircle.xcodeproj/project.pbxproj`). Signing settings flow from `iosApp/Base.xcconfig`, which optionally includes the gitignored `iosApp/Config.xcconfig` (`#include? "Config.xcconfig"`).

1. **Prerequisites:** macOS with Xcode and JDK 21 (the Gradle build phase checks `/usr/libexec/java_home -v 21`, then `17`, then the default `java_home`, and falls back to `/opt/homebrew/opt/openjdk@21`).
2. **Configure your team (one place):**
   ```bash
   cp iosApp/Config.xcconfig.template iosApp/Config.xcconfig
   ```
   Open `iosApp/Config.xcconfig` (gitignored) and set `DEVELOPMENT_TEAM` to your Apple Developer Team ID. Optionally override `PRODUCT_BUNDLE_IDENTIFIER` if registering a separate App ID (`SkillCircleTests` automatically derives `$(inherited)Tests`).
3. **Capabilities & entitlements:** App capabilities live in the checked-in `iosApp/iosApp/SkillCircle.entitlements` (wired via `CODE_SIGN_ENTITLEMENTS` for Debug and Release). Push Notifications (`aps-environment`) is configured; Xcode automatically switches it to `production` for distribution archives. Note that free Personal Teams do not support APNs. Associated Domains and Sign in with Apple can be added to the same entitlements file when enabled.
4. **Build or archive:**
   - Open `iosApp/SkillCircle.xcodeproj`, select the `SkillCircle` scheme, and choose **Product → Archive** (or run on an Apple Silicon simulator/device).
   - Or archive from the CLI:
     ```bash
     xcodebuild \
       -project iosApp/SkillCircle.xcodeproj \
       -scheme SkillCircle \
       -configuration Release \
       -archivePath build/SkillCircle.xcarchive \
       archive
     ```
   - For unsigned simulator builds (fresh clone / CI, no `Config.xcconfig` required), pass `-sdk iphonesimulator CODE_SIGNING_ALLOWED=NO`.
