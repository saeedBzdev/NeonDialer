<div align="center">

<img src="docs/logo.png" alt="Neon Dialer logo" width="128" height="128">

# NeonDialer — Phone & Dialer App for Android · نئون تماس

**NeonDialer — Phone & Dialer App for Android**<br>
**نئون تماس (NeonDialer) — برنامهٔ تلفن و شماره‌گیر اندروید**<br>
🌐 [saeedbzdev.cv/neon-dialer](https://saeedbzdev.cv/neon-dialer/) · [saeedbzdev.github.io](https://saeedbzdev.github.io/)

[![Version](https://img.shields.io/badge/version-1.4.0-00e5ff?style=flat-square)](https://github.com/saeedBzdev/NeonDialer/releases/latest)
[![Platform](https://img.shields.io/badge/platform-Android%207.0%2B%20%28API%2024%29-3ddc84?style=flat-square&logo=android&logoColor=white)](https://github.com/saeedBzdev/NeonDialer/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin%20%2B%20Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://developer.android.com/compose)
[![License: MIT](https://img.shields.io/badge/license-MIT-ff4081?style=flat-square)](LICENSE)
[![Telegram](https://img.shields.io/badge/Telegram-@saeedbzdev-26A5E4?style=flat-square&logo=telegram&logoColor=white)](https://t.me/saeedbzdev)

[**⬇️ Download latest APK / دانلود آخرین نسخه**](https://github.com/saeedBzdev/NeonDialer/releases/latest)

[English](#english) · [فارسی](#فارسی)

</div>

---

## English

**NeonDialer — Phone & Dialer App for Android:** a full phone app for Android that replaces your default dialer: incoming and outgoing calls, the in-call screen, recents, contacts and favorites, all in an iOS 26-style "liquid glass" design. It is fully native (Kotlin + Jetpack Compose), English by default (Persian, with RTL & Jalali dates, available) and available in 11 languages. No internet permission, no tracking.

### ✨ Features

- 📞 **Default phone app replacement** (Default Phone app role) with its own in-call screen
- 🔀 **Incoming & outgoing calls, hold, merge and conference calls**, call waiting and swapping between calls
- 📶 **Dual-SIM picker**
- 🔢 **T9 search** on the keypad (Persian and Latin letters)
- 🕘 **Recents grouped by day**, with a floating **All / Missed** filter using the sliding glass lens
- 👥 **Contacts** with a Persian alphabet index; long-press to **edit, share, delete or block**
- ⭐ **Favorites**
- 🚫 **Number blocking** (system blocked-numbers list)
- 🎨 **Themes** – Liquid Glass, Neon and Material You Expressive; light / dark / system, accent colours, font size and custom font
- 💧 **iOS 26 liquid-glass sliding-lens dock**, customisable, with a selectable default tab
- ⌨️ **Keypad skins** – iOS, Pixel, Huawei, Nothing and Neon, plus **keypad size** and **digit fonts** (Vazirmatn, Rounded, Thin, Monospace, Dot matrix, …)
- 🔘 **6 in-call button styles** – iOS 27 (liquid glass, default), Classic glass panel, HarmonyOS, Nothing, Premium Glass and ColorOS 17
- 👆 **Answer-slide styles** – iOS, Pixel, Huawei, ASUS, Honor and Nothing
- 📲 **Full-screen or banner** incoming calls
- 🖼️ **In-call backgrounds** – matte, your own (blurred) photo or built-in wallpapers (default: the **iOS 27** golden-brown to slate-violet backdrop)
- 🌈 **Recents / Contacts background colours** – matte, light grey, warm beige, mint, sky blue, lavender, pink, graphite, AMOLED and liquid glass
- 🌍 **11 languages** – English (default), فارسی (RTL, Persian digits and **Jalali dates**), Deutsch, العربية, हिन्दी, 简体中文, 한국어, Français, 日本語, اردو, پښتو
- 👋 **Gestures** – swipe list rows left/right to call, message, delete or block
- 🔦 **Flash alert** while ringing
- 🎙️ **Call recording** (off by default) — recordings show in **Recents and the full call history** with an inline player (play / pause, seek bar, elapsed / total time)
- 🎥 **Video call from a contact** (Contacts and Recents profiles) — a sheet with every app that can video-call that contact (WhatsApp, Telegram, Signal, Google Meet, …) plus the carrier video call; plus a **WhatsApp** button that opens the person's chat
- 🧊 **Glass blur: Auto / Off** — turn the live blur off if your phone shows lines or flicker on the glass bars
- 🖌️ **7 app icons** to choose from (default: glass white)
- 🔒 **No INTERNET permission, no analytics** – nothing leaves your phone

### 📸 Screenshots

| | | |
|:---:|:---:|:---:|
| <img src="docs/screenshots/keypad.jpg" width="240" alt="Keypad"> | <img src="docs/screenshots/in_call.jpg" width="240" alt="In-call screen"> | <img src="docs/screenshots/recents.jpg" width="240" alt="Recents"> |
| Keypad · Liquid Glass | In-call screen | Recents · call recording player |
| <img src="docs/screenshots/settings_calls.jpg" width="240" alt="Call settings"> | <img src="docs/screenshots/settings_display.jpg" width="240" alt="Display settings"> | <img src="docs/screenshots/video_call_sheet.jpg" width="240" alt="Video call apps"> |
| Call settings · answer styles | Display settings · themes & glass blur | Video call · apps for this contact |
| <img src="docs/screenshots/contact_profile.jpg" width="240" alt="Contact profile"> | <img src="docs/screenshots/recents_profile.jpg" width="240" alt="Recents profile"> | |
| Contact · Video call & WhatsApp | Recents · Video call & WhatsApp | |

### ⬇️ Download

Get the latest APK from [**Releases**](https://github.com/saeedBzdev/NeonDialer/releases/latest) (`NeonDialer-v1.4.0.apk`).

**Requirements:** Android 7.0 (API 24) or newer. The APK is **universal** (all CPU architectures). Works without Google Play services (e.g. Huawei phones with HMS only). On Huawei (EMUI), Realme / OPPO (ColorOS / Realme UI) and similar phones, if the "set as default" request does not appear, set Neon Dialer in Settings › Default apps › Phone app, and allow it to ignore battery optimization / auto-launch so calls always show.

On first launch, set Neon Dialer as your **default phone app**.

> **HyperOS / MIUI (Xiaomi) tip:** in App info › Other permissions, enable **"Display pop-up windows while running in the background"** and **"Show on lock screen"**, and set Neon Dialer as the default phone app — otherwise the incoming-call screen may not open by itself.

### 🛠️ Build from source

Full guide: [docs/BUILDING.md](docs/BUILDING.md). Quick start (needs **JDK 17** and the Android SDK):

```bash
git clone https://github.com/saeedBzdev/NeonDialer.git
cd NeonDialer
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

> Release signing needs **your own key**: create `key.properties` and a keystore (they are not in this repo). Without them the release build falls back to the debug key.

### 📂 Project layout

| Path | What |
|---|---|
| `app/src/main/java/.../logic/` | Pure logic: phone formatting & Persian sort, T9, call grouping, Jalali calendar, gestures (unit-tested) |
| `app/src/main/java/.../data/` | Settings (DataStore), contacts / call-log / blocked-numbers repositories, wallpaper store |
| `app/src/main/java/.../telecom/` | `InCallService`, call manager, call notifications, flash alert |
| `app/src/main/java/.../ui/main/` | Keypad & skins, recents, contacts, favorites, liquid-glass dock, iOS-style navigation, settings |
| `app/src/main/java/.../ui/incall/` | In-call screen, button styles, answer styles |
| `app/src/main/java/.../ui/theme/` | Themes, glass effects, wallpapers |
| `app/src/main/java/.../i18n/` | 11 languages (generated `Strings.kt`) |
| `app/src/test/` | Unit, Robolectric and preview-screenshot tests |
| `tools/i18n/` | Translation sources + generator (`gen.py`) |
| `tools/icons/`, `icon-options/` | Launcher-icon generator and the 7 source icons |
| `fontsrc/` | Font sources (Vazirmatn, Nunito, Inter – SIL OFL) |

### 👤 Developer

Designed & developed by **Saeed Bz** ([@saeedBzdev](https://github.com/saeedBzdev)) · Telegram: [@saeedbzdev](https://t.me/saeedbzdev)

Bugs & ideas: [open an issue](https://github.com/saeedBzdev/NeonDialer/issues/new/choose).

### 📄 License

[MIT](LICENSE) © 2026 Saeed Bz. Bundled fonts keep their own license: Vazirmatn, Nunito and Inter (SIL Open Font License 1.1).

---

<div dir="rtl">

## فارسی

**نئون تماس (NeonDialer) — برنامهٔ تلفن و شماره‌گیر اندروید:** یک برنامهٔ تلفن کامل برای اندروید است که جایگزین شماره‌گیر پیش‌فرض گوشی می‌شود: تماس‌های ورودی و خروجی، صفحهٔ تماس، تاریخچه، مخاطبین و علاقه‌مندی‌ها را با طراحی «شیشهٔ مایع» به سبک iOS 26 ارائه می‌دهد. کاملاً بومی و با Kotlin و Jetpack Compose ساخته شده، زبان پیش‌فرض آن انگلیسی است (فارسی، با راست‌به‌چپ و تاریخ شمسی، در دسترس است) و در مجموع به ۱۱ زبان در دسترس است. بدون دسترسی اینترنت و بدون هیچ‌گونه ردیابی.

### ✨ امکانات

- 📞 **جایگزین برنامهٔ تلفن پیش‌فرض** (نقش Default Phone app) با صفحهٔ تماس اختصاصی
- 🔀 **تماس ورودی و خروجی، انتظار (Hold)، ادغام و تماس کنفرانسی**، تماس دوم و جابه‌جایی بین تماس‌ها
- 📶 **انتخاب سیم‌کارت** در گوشی‌های دو سیم‌کارته
- 🔢 **جستجوی T9** در صفحه‌کلید (حروف فارسی و لاتین)
- 🕘 **تاریخچهٔ تماس گروه‌بندی‌شده** بر اساس روز، با فیلتر شناور «همه / بی‌پاسخ» با لنز شیشه‌ای لغزان
- 👥 **مخاطبین** با فهرست حروف الفبای فارسی؛ نگه‌داشتن طولانی برای **ویرایش، اشتراک‌گذاری، حذف و مسدود کردن**
- ⭐ **علاقه‌مندی‌ها**
- 🚫 **مسدود کردن شماره‌ها** (فهرست مسدودی سیستم)
- 🎨 **تم‌ها**: Liquid Glass، نئون و Material You Expressive — روشن / تیره / مطابق سیستم، رنگ اصلی، اندازه و فونت دلخواه
- 💧 **نوار پایین شیشه‌ای با لنز لغزان به سبک iOS 26**، قابل شخصی‌سازی و انتخاب تب پیش‌فرض
- ⌨️ **پوسته‌های صفحه‌کلید**: iOS، Pixel، Huawei، Nothing و نئون — با **اندازهٔ صفحه‌کلید** و **فونت ارقام** (وزیرمتن، گرد، نازک، تک‌فاصله، ماتریس نقطه‌ای و…)
- 🔘 **۶ سبک دکمه‌های صفحهٔ تماس**: iOS 27 (شیشهٔ مایع، پیش‌فرض)، پنل شیشه‌ای کلاسیک، HarmonyOS، Nothing، Premium Glass و ColorOS 17
- 👆 **سبک‌های کشیدن برای پاسخ**: iOS، Pixel، Huawei، ASUS، Honor و Nothing
- 📲 **تماس ورودی تمام‌صفحه یا بنری**
- 🖼️ **پس‌زمینهٔ صفحهٔ تماس**: مات، عکس شخصی (مات‌شده) یا والپیپرهای داخلی (پیش‌فرض: پس‌زمینهٔ **iOS 27** از قهوه‌ای طلایی تا بنفشِ خاکستری)
- 🌈 **رنگ پس‌زمینهٔ اخیر و مخاطبین**: مات، خاکستری، کرم، نعنایی، آبی آسمانی، اسطوخودوسی، صورتی، گرافیت، AMOLED و شیشهٔ مایع
- 🌍 **۱۱ زبان**: English (پیش‌فرض)، فارسی (راست‌به‌چپ، اعداد فارسی و **تاریخ شمسی**)، Deutsch، العربية، हिन्दी، 简体中文، 한국어، Français، 日本語، اردو، پښتو
- 👋 **ژست‌ها**: کشیدن ردیف‌ها به چپ/راست برای تماس، پیامک، حذف یا مسدود کردن
- 🔦 **هشدار چشمک فلاش** هنگام زنگ خوردن
- 🎙️ **ضبط تماس** (به‌طور پیش‌فرض خاموش) — ضبط‌ها در **اخیر و تاریخچهٔ کامل تماس** با پخش‌کنندهٔ درون‌خطی (پخش/توقف، نوار جابه‌جایی، زمان سپری‌شده و کل) نمایش داده می‌شوند
- 🎥 **تماس تصویری از صفحهٔ مخاطب** — فقط برنامه‌هایی که می‌توانند با آن مخاطب تماس تصویری بگیرند (واتساپ، تلگرام، سیگنال، گوگل میت و…) به‌همراه تماس تصویری اپراتور؛ و دکمهٔ **تماس واتساپ** در صورت وجود
- 🧊 **بلور شیشه‌ای: خودکار / خاموش** — اگر روی نوارهای شیشه‌ای خط یا لرزش دیدید، بلور زنده را خاموش کنید
- 🖌️ **۷ آیکون برنامه** قابل انتخاب (پیش‌فرض: شیشهٔ سفید)
- 🔒 **بدون دسترسی اینترنت و بدون آنالیتیکس** — هیچ داده‌ای از گوشی خارج نمی‌شود

### 📸 تصاویر

تصاویر در [جدول بخش انگلیسی](#-screenshots) آمده‌اند: صفحه‌کلید، صفحهٔ تماس، تماس‌های اخیر با پخش‌کنندهٔ ضبط تماس، تنظیمات تماس، تنظیمات نمایش، انتخاب برنامهٔ تماس تصویری و صفحهٔ مخاطب با دکمه‌های تماس تصویری و تماس واتساپ.

### ⬇️ دانلود

آخرین نسخه را از بخش [**Releases**](https://github.com/saeedBzdev/NeonDialer/releases/latest) دانلود کنید (`NeonDialer-v1.4.0.apk`) و نصب کنید.

**پیش‌نیاز:** اندروید ۷٫۰ (API 24) یا بالاتر؛ بدون سرویس‌های گوگل هم کار می‌کند (مثلاً گوشی‌های هواوی). فایل APK **یونیورسال** است و روی همهٔ پردازنده‌ها نصب می‌شود.

پس از نصب، در اولین اجرا نئون تماس را به‌عنوان **برنامهٔ تلفن پیش‌فرض** انتخاب کنید.

> **نکته برای HyperOS / MIUI (شیائومی):** در تنظیمات برنامه › مجوزهای دیگر، گزینه‌های **«نمایش پنجره‌های بازشو هنگام اجرا در پس‌زمینه»** و **«نمایش در صفحهٔ قفل»** را فعال کنید و نئون تماس را برنامهٔ تلفن پیش‌فرض قرار دهید؛ در غیر این صورت صفحهٔ تماس ورودی ممکن است خودکار باز نشود.

### 🛠️ ساخت از سورس

راهنمای کامل در [docs/BUILDING.md](docs/BUILDING.md). خلاصه (نیاز به JDK 17 و Android SDK):

</div>

```bash
git clone https://github.com/saeedBzdev/NeonDialer.git
cd NeonDialer
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

<div dir="rtl">

> امضای نسخه Release به کلید خودتان نیاز دارد: فایل `key.properties` و keystore خودتان را بسازید (در مخزن نیستند). بدون آن، بیلد با کلید debug امضا می‌شود.

### 👤 سازنده

طراحی و توسعه: **Saeed Bz** ([@saeedBzdev](https://github.com/saeedBzdev)) · تلگرام: [@saeedbzdev](https://t.me/saeedbzdev)

گزارش مشکل یا پیشنهاد: [Issues](https://github.com/saeedBzdev/NeonDialer/issues)

</div>
