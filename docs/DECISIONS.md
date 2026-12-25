# Product & Architecture Decisions

## Courses and Articles (#67)
**Decision:** Keep courses and articles backed by Supabase tables (`public.courses`, `public.articles`, and `public.course_progress`) so content can be updated without an app release and learners can track completed lessons per account. Offline reads fall back to clearly labeled read-only cached/sample content.

## Premium Flag & Billing (#68)
**Decision:** Keep `profiles.is_premium` and `profiles.selected_plan_id` strictly server-controlled (read-only on clients, enforced via column privileges and triggers). Do not show un-purchasable checkout buttons in production UI until Play Billing / StoreKit server-side receipt verification is wired. One-line benefit definition: *"Priority match placement, unlimited workshops, and verified host tools (server-verified entitlement)."*

## Supabase Auth Redirect URLs (#44)
Configure these redirect URLs in **Supabase Dashboard -> Authentication -> URL Configuration**:
- Android & iOS custom scheme: `skillcircle://auth/callback`
- Web fallback (if deployed): `https://skillcircle.app/auth/callback`

## Push Notifications Setup (#47, #71)
- **Android (FCM):** Add your project's `google-services.json` under `androidApp/`, apply the `com.google.gms.google-services` plugin, and forward tokens from `FirebaseMessagingService.onNewToken` to `AndroidPushTokenBridge.handleNewToken(token)`. Local class reminders use `AlarmManager` + `ClassReminderReceiver` out of the box.
- **iOS (APNs):** Enable Push Notifications in Xcode with your Apple Developer team (`iosApp/iosApp/SkillCircle.entitlements`). `SkillCircleAppDelegate` handles permission, registration, token delivery to `AppleNotificationBridge`, and local class reminders.
- **Server delivery:** Trigger FCM / APNs sends from a Supabase Edge Function reading `public.device_tokens` on `public.notifications` inserts.
- **Account deletion:** Call `delete_my_account_data()` RPC to remove all `public.*` data; deploy a service-role Edge Function to also delete the `auth.users` record and avatar storage objects.

## Data Sources & College Demo Notes (#36)
When presenting SkillCircle, describe each displayed value according to its actual source:
- **Live Supabase data:** User profiles, directory search, swap requests, chat threads/messages, scheduled classes, credit ledger balances, persisted notifications, moderation reports, and `profiles.rating` / `public.reviews` rows.
- **Derived client calculations:** Reciprocal match percentages (`computeReciprocalMatch`) are computed strictly from declared teach skills, want skills, language, preferred mode, and available days — never from list index. Profile ratings (`resolveDisplayedRating` / `computeAverageRating`) come strictly from loaded `reviews` (showing `0f` / `—` when empty) or the backend-controlled `profiles.rating` value.
- **Not computed / removed placeholders:** There is no GPS/distance calculation, so the UI does not show index-based `km` distances or `"near you"` claims. Profile stats show `Experience` years instead of calculating synthetic `"hours taught"`. Timetable rows show the real scheduled partner and timing instead of index-based session modes/locations. Fallback swap-partner entries default to `0` rating / `0` reviews / `0` experience years rather than hardcoded values.
- **Clearly labeled sample/demo data:** When offline without a cached catalog, Home/Explore/Community show a read-only `Offline · Sample catalog` banner backed by `SeedData`. In the Admin overview, the monthly trend chart uses `SeedData.adminMonthlyClasses` and is explicitly labeled `Classes per month (sample data)`.
- **Empty states:** Unrated accounts and profiles display `—` (or `New`), profiles with no `reviews` rows show the empty review state (`0 reviews` / `"No reviews yet..."`), and profiles without declared learning interests show `"Not specified yet"`. Note that `SupabaseBackend.submitReview` exists for direct `public.reviews` rows, while the class-completion sheet currently submits ratings via `confirm_class_completion` into `public.class_completions` (which updates `profiles.rating`).
