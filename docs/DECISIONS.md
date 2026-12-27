# Product & Architecture Decisions

## Courses and Articles (#67)
**Decision:** Keep courses and articles backed by Supabase tables (`public.courses`, `public.articles`, and `public.course_progress`) so content can be updated without an app release and learners can enroll and track completed lessons per account. Offline reads fall back to clearly labeled read-only cached/sample content.

- **Content management (no app release required):** Admins can create, edit, publish/unpublish (`is_published`), and delete courses and articles directly from **Admin → Skills tab (Skills | Courses | Articles)** or via Supabase Dashboard. Write policies on `public.courses` and `public.articles` require `public.is_current_user_admin()`; non-admins and anonymous visitors only see published items.
- **Real enrollment & lesson progress:** `public.course_progress` stores `enrolled`, `enrolled_at`, and normalized `completed_lessons int[]` per `(user_id, course_id)` protected by strict owner-only RLS. Aggregate enrollment counts are exposed via `public.get_course_enrollment_counts()` (no user IDs) and shown in Explore as `"N enrolled"` (or `"Self-paced"` when zero) instead of static marketing counts.
- **Offline fallback:** Live courses and published articles are cached in `CachedPublicCatalog`. When offline with no cache, `SeedData.courses` and `SeedData.articles` are displayed strictly as read-only fallback content with an offline banner, and enrollment/lesson writes are disabled until reconnected.

## Premium Flag & Billing (#68)
**Decision:** Remove the unused premium flag (`profiles.is_premium`), plan ID (`profiles.selected_plan_id`), client state (`SkillCircleStore.isPremium` / `selectedPlanId` / `DEFAULT_SELECTED_PLAN_ID`), and unused premium imagery (`membership_texture.png`, `premium_macbook.png`). SkillCircle uses its peer time-credit model rather than paid subscriptions; no Play Billing / StoreKit integration or server-side receipt verification is configured. If paid subscriptions are introduced later, add a dedicated server-verified `entitlements` table with platform-compliant in-app purchase verification before showing any upgrade UI.

## Supabase Auth Redirect URLs (#44)
Configure these redirect URLs in **Supabase Dashboard -> Authentication -> URL Configuration -> Redirect URLs** (keep Site URL set to your web app URL if deployed, or `skillcircle://auth/callback` for mobile-only testing):

### Android
- Redirect URL allowlist entry: `skillcircle://auth/callback`
- Configured in `androidApp/src/main/AndroidManifest.xml` on `MainActivity` (`launchMode="singleTop"`, `ACTION_VIEW` + `CATEGORY_DEFAULT` + `CATEGORY_BROWSABLE`, exact `path="/callback"` and `pathPrefix="/callback/"`).
- Handled in `MainActivity` (`onCreate` for cold start and `onNewIntent` for warm start) via `AndroidAuthLinkBridge`, clearing `intent.data` after consumption so rotation/recreation does not replay the link.
- Manual simulator/device test command:
  ```bash
  adb shell am start -W -a android.intent.action.VIEW -d "skillcircle://auth/callback?error=access_denied&error_code=otp_expired" com.skillcircle.app
  ```
- Automated test: `androidApp/src/androidTest/kotlin/com/skillcircle/app/AuthDeepLinkAndroidTest.kt`.

### iOS
- Redirect URL allowlist entry: `skillcircle://auth/callback`
- Configured in `iosApp/iosApp/Info.plist` under `CFBundleURLTypes` (`CFBundleTypeRole = Editor`, `CFBundleURLName = com.supreeththakur.skillcircle.auth`, `CFBundleURLSchemes = ["skillcircle"]`).
- Handled in `iosApp/iosApp/SkillCircleApp.swift` via `.onOpenURL`, gated by `SkillCircleAuthLinks.isAuthCallback(_:)`, and forwarded to `AppleAuthLinkBridge`.
- Manual simulator test command:
  ```bash
  xcrun simctl openurl booted "skillcircle://auth/callback?error=access_denied&error_code=otp_expired"
  ```
- Automated test: `iosApp/SkillCircleTests/SkillCircleTests.swift`.

### Web fallback (if deployed)
- Redirect URL allowlist entry: `https://skillcircle.app/auth/callback`

### Auth Flow & Link Safety Behaviour
- `signUpWith(Email)`, `resetPasswordForEmail`, and `updateUser` (email change) all pass `redirectUrl = AppLinks.AUTH_REDIRECT_URL` (`skillcircle://auth/callback`).
- Both implicit (`#access_token=...&refresh_token=...&type=...`) and PKCE (`?code=...&type=...`) callbacks are handled.
- Tokens/codes are verified with Supabase Auth **before** calling `importSession` (`retrieveUser` / `exchangeCodeForSession(saveSession = false)`), so invalid, expired, reused, or wrong-account links never overwrite an active session or log in the wrong user.
- Duplicate/reused links within the same session are tracked and rejected with a clear error message.
- If a user is already signed in and opens a link belonging to a different `userId`, or when signed out opens a link for a different email than the one requested on this device (`pending_auth_email`), the app shows a clear error and refuses to switch/sign in.

## Push Notifications Setup (#47, #71)
- **Android (FCM):** `firebase-messaging` and `SkillCircleMessagingService` are integrated with conditional `com.google.gms.google-services` plugin activation when `androidApp/google-services.json` is present (gitignored). Tokens sync per user via `AndroidPushTokenBridge` → `public.device_tokens` with rotation/logout deletion and stale token cleanup (`public.cleanup_stale_device_tokens`). `POST_NOTIFICATIONS` permission is requested in context with graceful denial handling and a Settings link. Tapping chat, swap, or class reminder notifications routes directly to the matching screen. Local class reminders are automatically scheduled 1 hour before active classes via `AlarmManager` + `ClassReminderReceiver` and cancelled on cancel/complete/logout.
- **iOS (APNs):** Enable Push Notifications in Xcode with your Apple Developer team (`iosApp/iosApp/SkillCircle.entitlements`). `SkillCircleAppDelegate` handles permission, registration, token delivery to `AppleNotificationBridge`, and local class reminders.
- **Server delivery:** Trigger FCM / APNs sends from a Supabase Edge Function reading `public.device_tokens` on `public.notifications` inserts.
- **Account deletion:** Deploy `supabase/functions/delete-account/index.ts` (`supabase functions deploy delete-account`). The Edge Function validates the caller's JWT, removes all avatar objects under `avatars/<uid>/`, calls `public.delete_my_account_data()` to delete all `public.*` data, and deletes the `auth.users` record via `auth.admin.deleteUser(uid)`.

## Data Sources & College Demo Notes (#36)
When presenting SkillCircle, describe each displayed value according to its actual source:
- **Live Supabase data:** User profiles, directory search, swap requests, chat threads/messages, scheduled classes, credit ledger balances, persisted notifications, moderation reports, and `profiles.rating` / `public.reviews` rows.
- **Derived client calculations:** Reciprocal match percentages (`computeReciprocalMatch`) are computed strictly from declared teach skills, want skills, language, preferred mode, and available days — never from list index. Profile ratings (`resolveDisplayedRating` / `computeAverageRating`) come strictly from loaded `reviews` (showing `0f` / `—` when empty) or the backend-controlled `profiles.rating` value.
- **Not computed / removed placeholders:** There is no GPS/distance calculation, so the UI does not show index-based `km` distances or `"near you"` claims. Profile stats show `Experience` years instead of calculating synthetic `"hours taught"`. Timetable rows show the real scheduled partner and timing instead of index-based session modes/locations. Fallback swap-partner entries default to `0` rating / `0` reviews / `0` experience years rather than hardcoded values.
- **Clearly labeled sample/demo data:** When offline without a cached catalog, Home/Explore/Community show a read-only `Offline · Sample catalog` banner backed by `SeedData`. In the Admin overview, the monthly trend chart uses `SeedData.adminMonthlyClasses` and is explicitly labeled `Classes per month (sample data)`.
- **Empty states:** Unrated accounts and profiles display `—` (or `No reviews yet`), profiles with no `reviews` rows show the empty review state (`No reviews yet`), and profiles without declared learning interests show `"Not specified yet"`. Rating a completed peer class via `confirm_class_completion` persists the review row (stars, tags, and up to 600-character review text) directly into `public.reviews`, updates `profiles.rating`, and exposes real `rating` and `reviews_count` aggregates in `search_members`.
