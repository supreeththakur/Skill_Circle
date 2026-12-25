# Android Device Test Checklist (#43)

Record test runs before each release or college submission.

**Test Metadata**
- Device model: `<fill in>`
- Android version / API: `<fill in>`
- App version (`versionName` / `versionCode`): `2.0.0 (2)`
- Date: `<YYYY-MM-DD>`
- Tester: `<name>`

## Core Flows
- [ ] Fresh APK install & first launch (Splash -> Onboarding)
- [ ] Register account with validation checks (weak password, invalid email, reserved username)
- [ ] Profile setup requires teach skill, learn skill, and availability
- [ ] Explore search with `%` / `_` literals, filters, and sorting
- [ ] Invalid mentor/thread deep route shows Not Found (never wrong person)
- [ ] Send swap request with future date/time slot (no hardcoded past slots)
- [ ] Receive & accept/decline/counter-propose swap on second account
- [ ] Chat send/receive & schedule invite acceptance by recipient only
- [ ] Timetable day filtering, reschedule, cancel, and both-side completion
- [ ] Wallet credits reflect trusted ledger only; workshop join blocks full/zero-balance
- [ ] Offline reopen shows cached/sample read-only banner without crash
- [ ] Screen rotation & system back navigation dismisses modals -> dialogs -> route
- [ ] Logout & login with second account shows zero leaked previous-user state
- [ ] Deep link return for email confirmation / password reset (`skillcircle://auth/callback`)
- [ ] Account settings: contact visibility, privacy/terms external links, delete account confirmation
