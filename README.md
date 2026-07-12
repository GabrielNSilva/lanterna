# Lanterna 🔦

A simple, beautiful and extremely lightweight Android flashlight app. Zero
dependencies (no AndroidX, no libraries) — plain Java on top of the Android
framework. MIT licensed.

## Features

**LED (camera flash)**
- On/off toggle
- Brightness dimmer (devices on Android 13+ that support
  `turnOnTorchWithStrengthLevel`; the slider hides itself when unsupported)
- SOS (Morse code `··· ––– ···`)
- Strobe

**Screen as light**
- White screen at max brightness — swipe up/down to adjust brightness
- Screen SOS
- Screen strobe
- Police screen (alternating red/blue flashes)

**Localization** — follows the system language automatically, no settings
needed: English (default), Portuguese (Brazil), Spanish, Italian, French,
German.

## Build

Requirements: Android SDK (build-tools 33+, platform android-34) and JDK 8+.
No Gradle — the build runs directly on `aapt2`, `javac`, `d8` and `apksigner`:

```sh
./build.sh
```

Produces a signed `Lanterna.apk` (a local keystore is generated on the first
run) in the project root, ready to install:

```sh
adb install Lanterna.apk
```

## Layout

```
app/AndroidManifest.xml
app/src/app/lanterna/MainActivity.java    # main screen
app/src/app/lanterna/ScreenActivity.java  # screen modes (white/SOS/strobe/police)
app/src/app/lanterna/Torch.java           # LED control via Camera2
app/res/                                  # layout, styles, icon, translations
build.sh                                  # Gradle-free build
```

- **minSdk 26** (Android 8.0) · **targetSdk 34**
- No camera permission required (`setTorchMode` doesn't need one)

## License

[MIT](LICENSE)
