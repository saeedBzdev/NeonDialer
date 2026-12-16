# Feature Specification: Huawei crash after becoming the default phone app

**Feature Branch**: `001-huawei-default-crash`
**Created**: 2026-12-14
**Status**: Draft (waiting on the device crash log)
**Input**: Screen recording from a Huawei Y9 Prime 2019 user, Neon Dialer 1.3.0.

## Observed behaviour

1. Fresh install of 1.3.0, first launch: onboarding "Make Neon Dialer your phone app" opens normally.
2. User taps *Set as default*; Huawei's own sheet "Set Neon Dialer as your default phone app?" appears; user picks Neon Dialer and confirms.
3. Onboarding is visible for about half a second, then the screen goes black and the app closes (no "keeps stopping" dialog on EMUI).
4. Every later launch from the home-screen icon: black screen for about one second, back to the launcher.
5. No runtime-permission dialog is ever shown.

## Analysis so far

- Robolectric (`HuaweiDefaultLaunchTest`, SDK 28 and 29, manufacturer HUAWEI, dialer role held, onboarded, no runtime permissions): launches cleanly, 4/4 pass. Not reproduced.
- Android 9 grants the Phone, Contacts and Call log permission groups automatically to the default dialer (DefaultPermissionGrantPolicy). This matches step 5 and means the real launch path, unlike the test, reads the actual call log, contacts and SIM accounts.
- Hypothesis: the crash is on a path that only runs with permissions granted and real data present (call log / contacts load, grouping, SIM labels, contact photos, Recents rendering), or in the one-time background tip shown only on Huawei when the app is default.

## User Scenarios & Testing

### User Story 1 - App opens as default dialer on Huawei (Priority: P1)
A Huawei EMUI user sets Neon Dialer as the default phone app and can open it every time.

**Acceptance Scenarios**:
1. **Given** a Huawei phone on Android 9 or 10, **When** the user sets Neon Dialer as default from onboarding, **Then** the app stays open and shows Recents.
2. **Given** Neon Dialer is default, **When** the user opens it from the launcher, **Then** it opens without closing.

### User Story 2 - A crash never locks the user out (Priority: P2)
If the app crashes at launch, the user can still reach the crash log and report it without changing the default phone app.

**Acceptance Scenarios**:
1. **Given** the previous launch crashed, **When** the app is opened again, **Then** it shows a safe screen with the error summary and "Copy crash log", instead of crashing again in a loop.

## Requirements

- **FR-001**: Launch as default dialer with all permissions granted must not crash on Android 7 to 15.
- **FR-002**: Every data load started from HomeActivity (IO coroutines included) must catch failures and fall back to empty data.
- **FR-003**: A launch that follows a crash within the last minute opens a safe mode with the crash summary and a copy button.
- **FR-004**: Robolectric test with permissions granted and fake call log / contacts data on SDK 28 and 29.

## Needed from the user
- The text from Settings › About › Copy last crash log on the Huawei phone (after switching the default phone app back to Contacts), and the Android / EMUI version.

## Success Criteria
- **SC-001**: The reporting user's Huawei Y9 Prime opens Neon Dialer as default phone app 10 times in a row without closing.
