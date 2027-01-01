# Changelog

## 1.6.0 — unreleased

### Changed
- **In-call buttons: iOS 27.** The former *iOS 26* look is renamed **iOS 27** and redrawn as clear liquid glass on a two-row grid like the reference call screen: the call backdrop refracts through an AGSL lens (Android 13+) under a thin warm veil, with a hairline light rim, a faint top gloss and a soft dark bottom instead of a milky fill; icons are the thin outlined set at 40% of the disc. **End** is a flat matte-red disc (#CB1D20) of the same diameter, in the middle of the second row inside the grid. The grid shows up to five controls in two rows of three; with more, the rest open from a **More** disc in a glass sheet. A stored `IOS26` setting still resolves to iOS 27.
- **New default call background — iOS 27.** The blurred backdrop behind the iOS 27 buttons is now a built-in wallpaper (*Settings › Calls › Call background › Wallpapers*) and the default call background: warm golden brown at the top, cooling through mauve into slate-violet at the foot, warmer on the left and lighter on the right (drawn straight from the reference colours, with no darkening scrim). Existing installs keep their chosen background.

فارسی: ظاهر دکمه‌های صفحهٔ تماس «iOS 26» به **iOS 27** تغییر نام داد و از نو به‌شکل شیشهٔ مایع شفاف در یک شبکهٔ دو‌ردیفی مثل صفحهٔ تماس مرجع بازطراحی شد: پس‌زمینهٔ تماس از پشت یک عدسی AGSL (اندروید ۱۳+) و زیر یک لایهٔ نازک گرم رد می‌شود، دور دکمه یک لبهٔ مویی روشن، براقیت ملایم بالا و سایهٔ نازک پایین دارد (بدون پرکردن شیری)؛ آیکون‌ها همان مجموعهٔ خطی نازک در ۴۰٪ دایره‌اند. دکمهٔ **End** دایرهٔ تخت و مات قرمز (#CB1D20) با همان قطر است و وسط ردیف دوم، داخل شبکه، می‌نشیند. شبکه تا پنج دکمه را در دو ردیف سه‌تایی نشان می‌دهد و بقیه از دکمهٔ **بیشتر** در یک برگهٔ شیشه‌ای باز می‌شوند. مقدار ذخیره‌شدهٔ قبلی (IOS26) هنوز روی iOS 27 می‌افتد.
فارسی: **پس‌زمینهٔ پیش‌فرض جدید صفحهٔ تماس — iOS 27**: پس‌زمینهٔ محوِ پشت دکمه‌های iOS 27 حالا یک والپیپر داخلی در «تنظیمات › تماس › پس‌زمینهٔ تماس › والپیپرها» و پیش‌فرض تماس است: قهوه‌ای طلایی گرم در بالا که از میانهٔ مایل به ارغوانی به بنفشِ تیرهٔ مایل به خاکستری در پایین می‌رسد؛ سمت چپ گرم‌تر و سمت راست روشن‌تر است (با رنگ‌های نمونه‌گرفته از مرجع و بدون هیچ پردهٔ تیره‌کننده). نصب‌های قبلی همان پس‌زمینهٔ انتخاب‌شدهٔ خود را نگه می‌دارند.

## 1.4.0 — 2026-12-22

### Added
- **Delete one call entry.** The call-details sheet (the arrow on a Recents row) has a *Delete this entry* row now, and every call in *View full history* has its own delete button: only that one entry goes. The row that clears the number's whole history stays, with its own icon (*Delete forever*) so it can't be mixed up with the single-entry row.
- **Delete one recording.** The inline player of a recording has a delete button: it asks once, then deletes only that file (the call's other recordings stay) and removes its mark from the call log.
- **A–Z bubble in Contacts.** While you tap or drag on the A–Z line, a floating glass bubble shows the letter you are on; it fades out a moment after you let go and sits on the inner side of the line, so it also mirrors in RTL.
- **Contacts and Recents now share one floating top row:** the round search button at the start, a liquid-glass pill with *New contact* / *Clear call log* and *Settings* at the end, and the list scrolls under it.

### Changed
- *Settings › Display › Show search bar* is off by default and now applies to **both** Recents and Contacts: both tabs open with the round search button, and turning it on keeps the search field open under the row.

No new permissions; still no Internet permission.

فارسی: حذف یک ورودی تماس اضافه شد: در برگهٔ جزئیات تماس (فلش روی ردیف‌های «اخیر») ردیف «حذف همین مورد» آمد و هر تماس در «مشاهدهٔ کل تاریخچه» دکمهٔ حذف خودش را دارد؛ فقط همان یک مورد پاک می‌شود. ردیف «حذف کل تاریخچهٔ شماره» با آیکون جدا (Delete forever) سر جایش می‌ماند تا با آن اشتباه نشود.
فارسی: حذف یک ضبط به پخش‌کنندهٔ همان‌جا اضافه شد: یک بار تأیید می‌گیرد و فقط همان فایل را پاک می‌کند (بقیهٔ ضبط‌های آن تماس می‌مانند) و نشانه‌اش از تاریخچه حذف می‌شود.
فارسی: در تب مخاطبین، هنگام لمس یا کشیدن روی خط A-Z یک حباب شیشه‌ای شناور حرف جاری را نشان می‌دهد و کمی بعد از رها کردن محو می‌شود (در حالت راست‌به‌چپ هم سمت درست می‌ایستد).
فارسی: نوار بالای «مخاطبین» و «اخیر» یکی شد: دکمهٔ دایره‌ای سرچ در ابتدا، یک قرص شیشه‌ای با «مخاطب جدید» یا «حذف تاریخچه» و «تنظیمات» در انتها، و لیست از زیر آن رد می‌شود.
فارسی: تنظیمات › نمایش › «نمایش نوار جستجو» به‌طور پیش‌فرض خاموش است و حالا روی هر دو تب اعمال می‌شود: هر دو تب با دکمهٔ دایره‌ای سرچ باز می‌شوند و با روشن‌کردن آن، نوار جستجو زیر همان ردیف باز می‌ماند.

versionCode 18 — installs over 1.3.5 (code 17) and earlier (same signing key).

## 1.3.5 — 2026-12-18

### Added
- **Call recordings in the call history.** A recorded call now shows a small recording mark on its Recents row and in *View full history*. Tap it to open a player right there: play / pause, a seek bar and the elapsed / total time. Recordings are linked to their call by the number and the time of the call (new recordings keep this in a small private index; recordings made with 1.3.4 are found by their file name). A recording that was deleted or moved shows a short message instead of playing, and its mark disappears.
- **Video call from a contact.** The contact profile — from Contacts and from a Recents row (the number is matched to its contact) — has a **Video call** button. It always opens a glass sheet listing every way to video-call this contact on your phone (WhatsApp, WhatsApp Business, Telegram, Signal, Google Meet and other apps that add a video-call action to the contact), plus the carrier video call when your SIM supports it — also when there is only one choice. With none, the sheet says so.
- **WhatsApp** button in the profile: opens the person's WhatsApp chat directly (the contact's WhatsApp entry, like Google Contacts; otherwise a wa.me link opened in WhatsApp / WhatsApp Business, with the number in international form). Shown whenever WhatsApp or WhatsApp Business is installed and the number is valid — also for Recents numbers that are not in your contacts.
- **Settings › Display › Glass blur: Auto / Off.** *Off* draws the glass without the live blur (tint and rim only) everywhere: bars, sheets, cards and the tab-bar lens. It applies at once, no restart needed.

### Fixed
- **Video call / WhatsApp did not open anything** (test build 1): the app now starts the contact's entry the way the Contacts apps do and only shows a message if the app really cannot be opened (and asks for the phone permission when the other app requires it).
- **Smoother tab switching:** recordings are matched to calls once per load in the background (not again every time Recents is shown), the Recents list is not regrouped on every tab switch, and the profile's app entries are read in the background only when a profile opens.
- **Realme GT Neo 2 (RMX3370):** thin lines / flicker on the blurred glass bars. On this model the glass is drawn without the live blur (like vivo / iQOO). Other realme phones keep the blur.

No new permissions; still no Internet permission. Android 11+ only lists the messaging apps that can open a contact's call actions (package visibility).

فارسی: ضبط‌های تماس حالا در تاریخچهٔ تماس دیده می‌شوند: کنار هر تماس ضبط‌شده در «اخیر» و در «مشاهدهٔ کل تاریخچه» نشانهٔ ضبط نمایش داده می‌شود و با لمس آن، پخش‌کننده همان‌جا باز می‌شود (پخش/توقف، نوار جابه‌جایی و زمان سپری‌شده/کل). ضبط‌ها با شماره و زمان تماس به آن وصل می‌شوند؛ ضبط‌های نسخهٔ ۱.۳.۴ هم از روی نام فایل پیدا می‌شوند. اگر فایل حذف یا جابه‌جا شده باشد، به‌جای پخش پیام کوتاهی نشان داده می‌شود.
فارسی: در صفحهٔ مخاطب (از «مخاطبین» و از ردیف‌های «اخیر») دکمهٔ «تماس تصویری» اضافه شد که همیشه برگه‌ای شیشه‌ای با همهٔ راه‌های تماس تصویری با این مخاطب روی گوشی شما باز می‌کند (واتساپ، تلگرام، سیگنال، گوگل میت و…) و در صورت پشتیبانی سیم‌کارت، تماس تصویری اپراتور را؛ حتی اگر فقط یک گزینه باشد. دکمهٔ «واتساپ» گفتگوی واتساپ همان شخص را مستقیم باز می‌کند و هر وقت واتساپ نصب باشد و شماره معتبر باشد نمایش داده می‌شود، حتی برای شماره‌هایی که در مخاطبین نیستند. جابه‌جایی بین زبانه‌ها هم روان‌تر شد.
فارسی: تنظیمات › نمایش › «بلور شیشه‌ای: خودکار / خاموش» اضافه شد؛ با «خاموش» شیشه‌ها بدون بلور زنده (فقط رنگ و لبه) کشیده می‌شوند و بلافاصله اعمال می‌شود. در ریلمی GT Neo 2 (RMX3370) خطوط و لرزش روی نوارهای شیشه‌ای برطرف شد؛ بقیهٔ گوشی‌های ریلمی بدون تغییر.

versionCode 17 — installs over 1.3.4 (code 16) and earlier (same signing key).

## 1.3.4 — 2026-12-16

### Added
- **Call recording (off by default).** Settings › Calls › *Call recording*. Turning it on asks for the microphone and shows a one-time notice that recording may need the other person's consent where you live. The call screen then has a **Record** button in the chosen button look, with a red dot and the recording time; recording pauses while the call is on hold and stops by itself when the call ends. Optional *Auto-record all calls*.
- Recordings are AAC `.m4a` files named `NeonDialer_<name-or-number>_<yyyyMMdd_HHmmss>.m4a`, saved to **Recordings/Neon Dialer** (Android 12+), **Music/Neon Dialer** (Android 7–11), or any folder you pick under *Recording folder* (reset to default any time). If the picked folder is no longer accessible, recordings go to the default folder and you are told once.
- The recorder tries the call audio stream first and checks the first second for real sound; a silent source is dropped automatically and the next one is used (call stream → voice recognition → voice communication → microphone). The source that works is remembered for your phone.
- Optional **Neon Dialer recording helper** (Accessibility) — *Improve recording quality (both sides)* in the recording settings — helps on many Android 10+ phones. It reads nothing on screen and performs no actions.
- On most phones Android only allows the microphone to be recorded: use speaker for the best result.

فارسی: ضبط تماس اضافه شد (به‌طور پیش‌فرض خاموش). با روشن کردن آن از تنظیمات › تماس‌ها، اجازهٔ میکروفون خواسته می‌شود و یک بار یادآوری می‌شود که ضبط تماس ممکن است به رضایت طرف مقابل نیاز داشته باشد. دکمهٔ «ضبط» با نقطهٔ قرمز و زمان ضبط در صفحهٔ تماس نمایش داده می‌شود؛ هنگام انتظار مکث می‌کند و با پایان تماس خودکار متوقف و ذخیره می‌شود. فایل‌ها در پوشهٔ «Neon Dialer» (یا هر پوشه‌ای که انتخاب کنید) ذخیره می‌شوند. در بیشتر گوشی‌ها فقط صدای میکروفون ضبط می‌شود؛ برای بهترین نتیجه از بلندگو یا «دستیار ضبط» استفاده کنید.

versionCode 16 — installs over 1.3.3 (code 15) and earlier (same signing key).

## 1.3.3 — 2026-12-15 (test build)

### Fixed
- **vivo / iQOO:** the remaining thin lines through the glass top bar and tab bar with the Liquid Glass style. On these phones the pages are no longer recorded as blur backdrops and the tab-bar lens shader is off, so no offscreen glass layer is drawn; the bars keep their tint and rim. Other phones are unchanged.

فارسی: خطوط باریک باقی‌مانده روی نوار بالا و پایین در گوشی‌های vivo / iQOO با سبک گلس برطرف شد؛ روی این گوشی‌ها لایه‌های پس‌زمینهٔ بلور و شیدر لنز خاموش است و نوارها همان رنگ و لبهٔ گلس را دارند. گوشی‌های دیگر بدون تغییر.

## 1.3.2 — 2026-12-15

(1.3.1 was a test build only and is included here.)

### Fixed
- **Crash on start on Android 7–12 (e.g. Huawei Y9 Prime 2019, EMUI 10), most visible right after making Neon Dialer the default phone app.** The Liquid Glass tab-bar lens referenced an Android 13-only graphics class in code that runs on every phone; after optimisation older Android versions failed to load it and the app closed. The lens shader now lives in a separate Android 13+ only part of the app; older phones keep the scaled-lens fallback as before.
- **A crash can no longer lock you out.** After the app closes unexpectedly, the next launch shows a simple screen with *Copy last crash log* and *Open Neon Dialer* instead of crashing again (helps reports such as Huawei Y9 Prime / EMUI when Neon Dialer is the default phone app).
- Reading the call log, contacts or blocked numbers can no longer close the app; on an error the list stays empty and the app keeps working.
- **vivo / iQOO (Funtouch OS 14):** thin full-width lines through the top bar and the bottom tab bar. On these phones the glass bars keep their tint and rim but are drawn without the live blur. Other phones are unchanged.

فارسی: کرش هنگام باز شدن در اندروید ۷ تا ۱۲ (مثل هواوی Y9 Prime 2019 با EMUI 10)، به‌خصوص بلافاصله بعد از پیش‌فرض کردن نئون دایلر، برطرف شد. افکت لنز نوار پایین از کلاسی مخصوص اندروید ۱۳ استفاده می‌کرد که در گوشی‌های قدیمی‌تر بارگذاری نمی‌شد؛ حالا این بخش فقط در اندروید ۱۳ به بالا اجرا می‌شود و گوشی‌های قدیمی‌تر همان لنز ساده را دارند.
فارسی: اگر برنامه ناگهان بسته شود، دفعهٔ بعد به‌جای کرش دوباره، صفحه‌ای ساده با «کپی گزارش آخرین خطا» و «باز کردن نئون دایلر» نمایش داده می‌شود. خطا در خواندن تماس‌ها، مخاطبین یا شماره‌های مسدود دیگر برنامه را نمی‌بندد.
فارسی: در گوشی‌های ویوو و iQOO خطوط نازکی که از وسط نوار بالا و نوار پایین رد می‌شد برطرف شد؛ نوارها همان رنگ و لبهٔ شیشه‌ای را دارند ولی بدون افکت بلور زنده کشیده می‌شوند. گوشی‌های دیگر تغییری ندارند.

versionCode 14 — installs over 1.3.1 (code 13), 1.3.0 and earlier (same signing key).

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
