# SkillCircle

Swap skills, not money. A Kotlin Multiplatform + Compose Multiplatform app for Android, iOS, and Web powered by Supabase.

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
- **iOS setup:** Copy `iosApp/Config.xcconfig.template` to `iosApp/Config.xcconfig` and set your own `DEVELOPMENT_TEAM`. iOS simulator builds currently target **Apple Silicon (`arm64`)** only.
- **Android signing & release:** See [docs/RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md).
- **Android device checklist:** See [docs/ANDROID_DEVICE_TEST_CHECKLIST.md](docs/ANDROID_DEVICE_TEST_CHECKLIST.md).
- **RLS & two-user tests:** Run `supabase/tests/rls_and_two_user_tests.sql` against a local/staging Postgres database.
- **Product decisions & auth/push setup:** See [docs/DECISIONS.md](docs/DECISIONS.md).
