# Building Neon Dialer

Native Android app: **Kotlin + Jetpack Compose**, single module `:app`, no NDK / no Flutter.

| | |
|---|---|
| Package | `com.neondialer.app` |
| minSdk / targetSdk / compileSdk | 24 / 37 / 37.2 |
| Gradle | 9.5.0 (wrapper included) |
| Android Gradle Plugin | 9.3.1 (built-in Kotlin) |
| Kotlin Compose compiler plugin | 2.4.20 |
| Compose BOM | 2026.12.00 |
| JDK | **17** |

## Requirements
- JDK 17 (`JAVA_HOME` pointing at it)
- Android SDK with **platform `android-37.2`** and build-tools 36.0.0
  (`sdkmanager "platforms;android-37.2" "build-tools;36.0.0"`)
- `local.properties` with `sdk.dir=/path/to/Android/Sdk` (Android Studio creates it), or `ANDROID_HOME` set

## Build
```bash
./gradlew testDebugUnitTest     # unit + Robolectric tests (also renders preview PNGs into previews-v*/)
./gradlew lintDebug             # lint
./gradlew assembleDebug         # debug APK  -> app/build/outputs/apk/debug/
./gradlew assembleRelease       # release APK (R8-minified) -> app/build/outputs/apk/release/
```

## Release signing (your own key)
The keystore and its passwords are **not** in this repository. To sign releases with your own key:

```bash
keytool -genkeypair -v -keystore app/my-release.jks -alias mykey -keyalg RSA -keysize 4096 -validity 10000
```

Create `key.properties` in the project root (it is git-ignored):
```properties
storeFile=my-release.jks
storePassword=...
keyAlias=mykey
keyPassword=...
```
`storeFile` is resolved relative to `app/`. Without `key.properties` the release build is signed with the
**debug key**, so it builds out of the box (but cannot update an APK signed with a different key).

## Translations
Strings are generated — do not edit `res/values*/strings.xml` or `i18n/Strings.kt` by hand.
Edit `tools/i18n/v1_tr.txt` / `tools/i18n/v2.txt` (one row per key, 11 languages), then:
```bash
python3 tools/i18n/gen.py
```

## Launcher icons
```bash
pip install pillow numpy
python3 tools/icons/make_icons.py   # icon-options/*.png -> mipmap-*/ + mipmap-anydpi/ic_launcher_N.xml
```

## Notes
- Building on a **linux-arm64** host: Google's aapt2 is x86-64 only. Point Gradle at an aarch64 build with
  `android.aapt2FromMavenOverride=/path/to/aarch64/aapt2` in `gradle.properties` (not needed on x86-64 / macOS / Windows).
  Alternatively run Google's x86-64 aapt2 through qemu-user: a wrapper script **named `aapt2`** containing
  `exec qemu-x86_64 -L /usr/x86_64-linux-gnu /path/to/build-tools/36.0.0/aapt2 "$@"` (Debian: `qemu-user libc6-amd64-cross
  libstdc++6-amd64-cross`), set in `~/.gradle/gradle.properties` so it stays out of the repository.
- Lint check `BidiSpoofing` is disabled (it can hang on Kotlin files with many Persian string literals).
- The Roborazzi *Gradle plugin* is not used (it breaks AGP 9 built-in Kotlin); only its libraries are, with
  `roborazzi.test.record=true` passed as a test system property.
