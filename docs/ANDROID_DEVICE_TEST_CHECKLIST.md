# Android Device Test Checklist (#43)

Repeatable manual checklist covering real Android device and emulator verification for SkillCircle. Run before each release, major merge, or submission on **at least one physical phone size and one emulator**.

Source: Android testing report, 25 December 2026 (sections 1, 9, and 11; untracked cases `TC06`, `TC23`, `TC41`, `TC52`, `TC58`, `TC60`, `TC61`). Visual/UI polish issues are intentionally excluded from this checklist.

## 1. Automated Commands

```bash
# Shared unit tests (Android host)
./gradlew :composeApp:testAndroidHostTest

# Compile Android UI instrumentation tests without a device
./gradlew :androidApp:assembleDebugAndroidTest

# Run automated UI tests on a connected Android phone or emulator
./gradlew :androidApp:connectedDebugAndroidTest

# Build fresh debug APK for manual install checks
./gradlew :androidApp:assembleDebug
```

Optional `adb` helpers for repeatable manual checks:

```bash
# Fresh install debug APK
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk

# Verify rotation / orientation changes
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1   # landscape
adb shell settings put system user_rotation 0   # portrait

# Simulate process death while app is in background
adb shell input keyevent KEYCODE_HOME
adb shell am kill com.skillcircle.app
# Reopen from Recents or launcher and verify state/auth recovery

# Simulate offline mode
adb shell cmd connectivity airplane-mode enable
# ...verify offline reopen banner...
adb shell cmd connectivity airplane-mode disable
```

## 2. Test Run Metadata

Record each run separately (minimum: 1 physical phone + 1 emulator).

| Run | Device / Emulator Model | Screen Size / Density | Android Version / API | App Version (`versionName` / `versionCode`) | Date (`YYYY-MM-DD`) | Tester | Result |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Run 1 (Phone) | `<e.g. Pixel 7 / Redmi Note 12>` | `<e.g. 1080x2400 / 420dpi>` | `<e.g. Android 15 / API 35>` | `2.0.0 (2)` | `<YYYY-MM-DD>` | `<name>` | `<Pass / Fail / Blocked>` |
| Run 2 (Emulator) | `<e.g. Pixel 8 API 35 AVD>` | `<e.g. 1080x2400 / 420dpi>` | `<e.g. Android 15 / API 35>` | `2.0.0 (2)` | `<YYYY-MM-DD>` | `<name>` | `<Pass / Fail / Blocked>` |

## 3. Manual Test Checklist

Mark each item `[x]` only when verified on **both** a physical phone and an emulator, or note `P` / `E` / `Blocked` in the Notes column.

### Install & First Launch (Report §1, `TC06`)
- [ ] **Fresh APK install:** Uninstall any prior build, install debug/release APK cleanly via `adb install` or package installer, no install/signature errors.
- [ ] **First launch:** Splash displays logo/wordmark, completes fresh session check, and routes to **Onboarding** (never flashes Home without a valid session).
- [ ] **Cold start timing:** App launches cleanly without ANR or crash on first open and subsequent opens.

### Registration, Login & Profile Setup
- [ ] **Login validation:** Empty email/password and malformed email show clear error toast; valid credentials sign in and navigate to **Home**.
- [ ] **Register validation:** Create Account rejects weak password (<8 chars or missing letter/number), invalid email, invalid phone, and reserved usernames (`admin`, etc.) with inline errors.
- [ ] **Profile setup (Onboarding):** Step 2/3 enforces DOB age range (13–100), requires at least one teach skill, one learn skill, and availability days before continuing.
- [ ] **Email confirmation / password reset deep link (#44):** `skillcircle://auth/callback` returns to the app cleanly on cold and warm start, opens the password reset dialog for valid recovery links, and signs in after valid email confirmation.
- [ ] **Expired, reused & wrong-account deep links (#44):** Opening an `otp_expired` link, re-opening an already-used link, or opening a link for a different account shows a clear error toast and does **not** log in the wrong user or replace the active session.

### Explore Search
- [ ] **Search & literal wildcards:** Search matches `@username`, name, and skills; literal `%`, `_`, and `\` do not act as SQL wildcards.
- [ ] **Filters & sorting:** Category chips, experience/rating filters, and sort options update results; Reset filters restores list.
- [ ] **Invalid deep route safety:** Navigating to an unknown mentor ID or chat thread ID shows **Not Found** (never substitutes another user or thread).

### Swap Request & Two-Account Flow
- [ ] **Send swap request:** Future date/time picker blocks past slots; credit cost card reflects balance; `0` credits disables **Send request**.
- [ ] **Receive & act on swap:** On second account, incoming swap appears under **Received**; accept, decline, and counter-propose update state accurately.
- [ ] **Duplicate / self swap guard:** Self-swap and duplicate pending swap requests are blocked.

### Chat Send & Schedule Invites
- [ ] **Chat send/receive:** Sending text clears composer, shows outgoing bubble immediately, and delivers to recipient in realtime.
- [ ] **Schedule invite acceptance:** In-thread class invite can be accepted by the **recipient only** (sender sees pending state, cannot self-accept).
- [ ] **Keyboard behaviour in chat:** Opening keyboard (`adjustResize`) keeps composer visible above IME, hides floating bottom tab bar, and scrolls transcript to latest message.

### Schedule / Timetable
- [ ] **Schedule future class:** Quick add and full schedule builder reject past dates/times and double-booked slots.
- [ ] **Timetable filtering & lifecycle:** Day strip filters classes accurately; reschedule, cancel, and both-side completion update state and stay cleared after sync/restart.

### Wallet & Workshops
- [ ] **Trusted credit ledger:** Wallet displays balance, earned, and spent from trusted ledger entries; **All / Earned / Spent** chips filter rows cleanly.
- [ ] **Workshop join guards:** Full workshops and zero-balance users are blocked from joining paid workshops with an informative message.

### Offline Reopen (`TC23`)
- [ ] **Offline cold launch:** Enable Airplane Mode, force-stop app, reopen — app launches without crash and displays cached/sample **read-only offline banner** with **Retry**.
- [ ] **Offline mutation guard:** Sending a swap request while offline shows read-only notice and does not corrupt local state.
- [ ] **Reconnect recovery:** Disable Airplane Mode and tap **Retry** — live catalog/account sync resumes cleanly.

### Rotation, Process Death & Compose State (Report §9, `TC41`, `TC52`)
- [ ] **Screen rotation (portrait ↔ landscape):** Rotate on Login, Home, Explore, Request Swap, Chat, Schedule, Wallet, and Account. Verify no crash, no layout freeze, and key state remains intact (`configChanges` + Compose state).
- [ ] **Process death recovery:** Background app while on a non-Home tab/form, kill process (`adb shell am kill com.skillcircle.app` or enable Developer Option *Don't keep activities*), reopen app — session restores cleanly (or routes to Login if expired), zero crashes, no stale half-restored state.

### System Back Navigation (`TC58`)
- [ ] **Back dismissal order:** From nested state, verify system back dismisses in exact order: bottom sheet (`RateClassSheet`) → modal/dialog → drawer → sub-route → tab/root exit.
- [ ] **No trapped screens:** Back from **Wallet**, **Settings**, **MentorProfile**, **RequestSwap**, **ChatThread**, and **ScheduleClass** always returns to the prior screen.

### Keyboard Behaviour (`TC60`)
- [ ] **Form scrolling:** On **Login**, **Create Account**, **Request Swap**, and **Schedule Class**, focus bottom-most input with keyboard open — fields remain reachable by scrolling and IME does not cover submit buttons.
- [ ] **Floating tab bar hidden:** While keyboard is open on tabbed screens, floating bottom tab bar hides cleanly and reappears when keyboard closes.

### Logout & Account Switching (Report §11, `TC61`)
- [ ] **Logout clears state:** Tapping **Log out** on **Account** clears auth session, user-scoped storage, swaps, threads, scheduled classes, credit ledger, workshop/community joined flags, and routes to **Onboarding**.
- [ ] **Account switch (User A → User B):** Log in as User A, inspect swaps/chats/wallet/notifications, log out, log in as User B on the same device/emulator — confirm **zero leaked User A data**, preferences, username, or cached profile.
- [ ] **Remember me policy:** Verify remembered email is cleared on logout when **Remember me** is disabled.

### Account Settings & Permissions
- [ ] **Settings actions:** Contact visibility, Privacy Policy / Terms external links open browser cleanly, and Delete Account displays confirmation dialog before any destructive action.
- [ ] **Notification permission (API 33+):** Declining `POST_NOTIFICATIONS` does not crash; granting allows message/swap alerts and tap-to-open routing.

## 4. Untracked Report Cases & Automated Coverage Map

| Report Case ID | Scenario | Manual Checklist Section | Automated UI Test (`SkillCircleUiTest`) |
| --- | --- | --- | --- |
| `TC06` | Fresh APK install & first launch | Install & First Launch | — (device-only) |
| `TC23` | Offline reopen & read-only banner | Offline Reopen | `swapRequestFlow_blocksZeroCreditsAndShowsDetailsWithCredits` (read-only guard) |
| `TC41` | Screen rotation / orientation state | Rotation, Process Death & Compose State | — (manual verification required) |
| `TC52` | Process death / background kill recovery | Rotation, Process Death & Compose State | — (manual verification required) |
| `TC58` | System back navigation order | System Back Navigation | — (manual verification required) |
| `TC60` | Keyboard / IME resize & tab bar hiding | Keyboard Behaviour | — (manual verification required) |
| `TC61` | Logout & cross-account switching | Logout & Account Switching | `logoutFlow_clearsUserSessionStateAndReturnsToOnboarding` |
| Core Flows | Login, Registration, Search, Swap, Chat, Schedule, Wallet, Logout | All sections above | All 10 tests in `androidApp/src/androidTest/kotlin/com/skillcircle/app/SkillCircleUiTest.kt` |

## 5. Run Log / Defect Notes

Copy this block for each completed run:

```text
Run ID: <Run 1 / Run 2>
Device: <model>
Screen: <width x height / density>
Android: <version / API>
App version: <versionName (versionCode)>
Date: <YYYY-MM-DD>
Tester: <name>
Automated UI tests executed: <yes/no — passed X/Y>
Manual checklist passed: <X / total>
Failed / Blocked items & notes:
- <item>: <short repro & observed behaviour>
```
