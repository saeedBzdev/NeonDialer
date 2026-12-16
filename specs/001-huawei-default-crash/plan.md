# Implementation Plan: Huawei crash after becoming the default phone app

**Branch**: `001-huawei-default-crash` | **Date**: 2026-12-14 | **Spec**: spec.md

## Summary
Root cause is not confirmed yet (no device stack trace). Ship 1.3.1 with (a) a safe crash screen so a launch crash can never lock the user out and always gives the exact log, and (b) defensive hardening of every data load started from HomeActivity. Fix the confirmed cause as soon as the log arrives.

## Technical context
Kotlin, Jetpack Compose, minSdk 24, targetSdk 36. Tests: Robolectric 4.18 (SDK 24/28/29). No new dependencies.

## Constitution check
- Signing: release key only, versionCode 13. PASS
- Approval: local commit only; push / release / post need approval. PASS
- Wide device support: CrashReportActivity uses plain platform views and android:Theme.Material (API 21+). PASS
- Privacy: crash log stays on the phone; copy to clipboard only. PASS

## Design
1. `CrashLog`: also writes a `crash_pending` timestamp; `takePending()` returns true once for a crash in the last 10 minutes.
2. `HomeActivity.onCreate`: if `takePending()`, start `CrashReportActivity` and finish before any Compose / data work.
3. `CrashReportActivity`: title, short text, *Copy last crash log*, *Open Neon Dialer*, the log itself (selectable). Strings in all 11 locales.
4. `HomeActivity.reload()`: each repository call wrapped separately, failure logged and replaced with an empty list.
5. Tests: Huawei SDK 28/29 launch with permissions granted (Android 9 auto-grant), safe-screen flow.
