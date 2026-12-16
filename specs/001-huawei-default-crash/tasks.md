# Tasks: Huawei crash after becoming the default phone app

- [x] T001 Reproduction attempt: Robolectric HuaweiDefaultLaunchTest, SDK 28/29, no permissions (not reproduced)
- [x] T002 Spec, plan, constitution
- [x] T003 CrashLog: crash_pending marker + takePending()
- [x] T004 CrashReportActivity (plain views) + manifest entry + strings in 11 locales
- [x] T005 HomeActivity: open the safe screen once after a crash
- [x] T006 HomeActivity.reload(): catch each data load separately
- [x] T007 Tests: launch as default with permissions granted; safe-screen flow
- [x] T008 Lint + unit tests green
- [ ] T009 Get the crash log from the Huawei Y9 Prime user; fix the confirmed cause; add a regression test
- [ ] T010 1.3.1: versionCode 13, CHANGELOG (EN + FA), release-signed APK; local commit; ask before push / release / Telegram

## Also in 1.3.1 (separate report)
- [x] T011 vivo T1 4G (Funtouch OS 14 / Android 14): thin full-width lines through the blurred top row and tab bar. BlurPolicy turns off the live Haze/RenderEffect blur on vivo / iQOO; glass keeps tint and rim. BlurPolicyTest + VivoGlassPreview (dark Liquid Glass render) pass; lint clean.
- [ ] T012 Confirm on the reporter's vivo with the 1.3.1 test build.
