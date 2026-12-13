# Changelog

## 1.3.0 — 2026-12-13

Android 7.0+ support and Huawei / Realme compatibility. The look is unchanged on modern phones.

### New
- **Runs on Android 7.0 and newer** (minSdk 24, was Android 10). On Android 7.x, 8.x and 9 the app uses the matching older system APIs instead of crashing: default-phone-app request through Telecom on 7–9 (RoleManager on 10+), notification channels only on 8.0+, contact photos and wallpapers decoded without ImageDecoder on 7–8.1, keypad vibration without predefined effects, custom fonts checked with the old Typeface API, call direction / Bluetooth device name / Bluetooth routing fall back gracefully, java.time via core library desugaring.
- **Lock-screen incoming call on older Android**: the call screen shows over the lock screen and turns the screen on with window flags on 7.0–8.0 (activity APIs on 8.1+). The keyguard is never dismissed.
- **Classic launcher icons** for Android 7.x (adaptive icons on 8.0+ are unchanged).
- **Default phone app on Huawei (EMUI) and Realme / OPPO (ColorOS)**: if the system request does not appear, Neon Dialer explains how to set it by hand and opens Settings › Default apps.
- **Background & auto-launch tip** (shown once, optional; also in Settings on these phones only): opens "ignore battery optimization" and Huawei *App launch* / Realme *Auto-launch* when the phone has them, otherwise App info.
- Works without Google Play services (no GMS dependency).

### Fixed
- Dual-SIM: no crash when the SIM / calling-account list is empty or restricted; the SIM picker on the call screen uses the accounts attached to the call when the list cannot be read.
- Placing a call or opening a system screen never crashes on a SecurityException or a missing screen; a short message is shown instead.
- **Incoming calls: "Full screen" works again and the notification always has Answer / Decline.** The ringing notification shown while the call screen opens now uses a silent normal-priority channel instead of a low-priority one, which Realme / OPPO (ColorOS), Huawei and Xiaomi collapsed into "silent" notifications without buttons. If the phone blocks the call screen, the banner with Answer / Decline appears instead (never both at once); the incoming style is read from the saved settings even right after the phone wakes the app. Settings › Calls shows a short hint with a button when "Full screen" needs the full-screen-notification permission (Android 14+) or "display over other apps / pop-up windows" (ColorOS, MIUI, EMUI).
- **Recents: a number's whole history.** Long-press › *View full history* opens a glass sheet with every call of that number (newest first: type, date and time, duration, SIM on dual-SIM phones), a call button and *Delete this number's history*. Deleting from the long-press menu now removes every call of the number, not just the one entry (the same number written as +98… or 0… matches; for a private number only that entry's calls).

فارسی: نسخهٔ ۱.۳.۰ حالا روی اندروید ۷ به بالا اجرا می‌شود و با گوشی‌های هواوی و ریلمی (پیش‌فرض‌کردن برنامه، باتری و اجرای خودکار) سازگارتر است.
فارسی: تماس ورودی «تمام‌صفحه» دوباره کار می‌کند و اعلان تماس همیشه دکمه‌های پاسخ و رد دارد (در ریلمی/اوپو، هواوی و شیائومی اعلان کم‌اهمیت بدون دکمه جمع می‌شد). اگر گوشی جلوی صفحهٔ تماس را بگیرد، بنر با دکمه‌های پاسخ/رد نمایش داده می‌شود (هرگز هر دو با هم). در تنظیمات › تماس‌ها، اگر «تمام‌صفحه» به مجوز اعلان تمام‌صفحه یا «نمایش روی برنامه‌های دیگر» نیاز داشته باشد، راهنمای کوتاهی با دکمه نشان داده می‌شود.
فارسی: در تماس‌های اخیر، با نگه‌داشتن روی یک شماره، «مشاهدهٔ کل تاریخچه» همهٔ تماس‌های آن شماره را (با نوع، تاریخ و ساعت، مدت و سیم‌کارت در گوشی‌های دوسیم) نشان می‌دهد، و حذف تاریخچه حالا همهٔ تماس‌های آن شماره را پاک می‌کند، نه فقط یک مورد را.

versionCode 12 — installs over 1.2.2 (code 11) and earlier (same signing key).

## 1.2.2 — 2026-12-11

Built on 1.1.0: the look, the bottom dock, settings and every screen are as in 1.1.0, except the Recents top.

### Changed
- **Recents top**: no title bar. One floating row over the list (which scrolls under it): a round liquid-glass **search** button (opens the search field), the **All / Missed** liquid-glass segmented pill in the middle, and one liquid-glass pill with **clear call log** and **Settings**. Mirrors in RTL.

### Fixed
- **Flicker between settings pages**: pages keep their state (and scroll position) while they slide, the page under the top one is not drawn while hidden, the slide position is applied in the same frame as the new page, each page blurs only itself (not the page next to it), and the Premium Glass background is drawn from a cached image instead of a live full-screen blur.
- Opening a settings page that is already open lower in the stack goes back to it (no duplicate page).

### Smoother
- Typing on the keypad no longer redraws all twelve keys; the animated background no longer recomposes every frame; stable Recents list keys; glass that only sits on the page background (cards, keys, rows) draws its tint without a live blur — the floating controls, dock, search field, sheets and toast keep the real blur.
- Recents day sections are built in one pass (big call logs).

versionCode 11 — installs over 1.2.1 (code 10), 1.2.0 and 1.1.0 (same signing key).

## 1.1.0 — 2026-12-07

### New
- **Premium Glass** background / theme (Settings › Display › background): colourful soft blobs under a frosted veil. With it, Recents, Contacts, Favorites, Keypad and Settings sit under a **frosted-glass top bar** (30 dp backdrop blur) and the floating glass dock, and lists scroll underneath both. Other backgrounds keep the plain title bar.
- **Premium Glass button style** for the in-call buttons (Settings › In-call button style) and as a keypad skin: translucent blurred glass with a bright rim.
- **Search in Recents**: filter the call log by contact name or number (Persian and English digits both work). Tap the search icon, or turn on "Show search bar" to keep it visible — the same as Contacts.

### Fixed
- Incoming call while the phone is unlocked: with **Incoming call › Full screen**, only the full-screen call screen opens (no heads-up banner on top of it); with **Banner**, only the banner shows. On the lock screen / with the screen off the call screen still opens. If the phone blocks the full-screen screen, the banner comes back so the call can still be answered.

### Smoother
- Fewer recompositions in Recents (contact lookup cached per row, missed-call badge only recomposes when the count changes); the glass top-bar blur only runs on Premium Glass.

versionCode 8 — installs over 1.0.1 (same signing key).

## 1.0.1 — 2026-12-06

- **English is now the default language.** On a fresh install (or if you never picked a language) the app opens in English: left-to-right, Western digits, Gregorian dates.
- Persian (فارسی) is still available in Settings › Language (or Android's per-app language settings), with its right-to-left layout, Persian digits and Jalali (Solar Hijri) dates.
- If you already chose a language yourself, it is kept. If you never touched the calendar setting, dates follow the language (Jalali for Persian, Gregorian otherwise); a calendar you chose yourself is kept.
- versionCode 7 — installs over 1.0.0 (same signing key).

## 1.0.0 — 2026-12-05 · first public release

First public release of **Neon Dialer (نئون تماس)** — a native Kotlin + Jetpack Compose phone app for Android 10+.
(versionCode 6: installs over the earlier private test builds.)

### Calls
- Default phone app replacement (Default Phone app role) with its own in-call screen
- Incoming / outgoing calls, hold, merge, conference calls, call waiting and swap
- Dual-SIM picker
- Full-screen or banner incoming calls; flash alert while ringing
- 4 in-call button styles: iOS 26, Classic glass panel, HarmonyOS, Nothing
- Answer-slide styles: iOS, Pixel, Huawei, ASUS, Honor, Nothing
- In-call backgrounds: matte, your own blurred photo, built-in wallpapers

### Dialer, recents & contacts
- T9 search (Persian and Latin)
- Recents grouped by day with a floating All / Missed liquid-glass lens filter
- Contacts with a Persian alphabet index; long-press to edit, share, delete or block
- Favorites; number blocking
- Swipe gestures on list rows (call, message, delete, block)

### Look & feel
- Themes: Liquid Glass, Neon, Material You Expressive; light / dark / system; accent colours; font size & custom font
- iOS 26 liquid-glass sliding-lens dock (customisable, default tab)
- Keypad skins: iOS, Pixel, Huawei, Nothing, Neon; keypad size and digit fonts
- Recents / Contacts background colours (incl. graphite, AMOLED and liquid glass)
- 7 selectable app icons

### Languages & privacy
- 11 languages; Persian is the default (RTL, Persian digits, Jalali dates)
- No INTERNET permission, no analytics
