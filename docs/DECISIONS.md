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
