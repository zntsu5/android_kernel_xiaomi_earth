# GhostKeys

Minimal IME built for one purpose: swipe on the spacebar to change language,
no language switch key, and a clipboard history that never expires.

- QWERTY and Arabic layouts, symbols on two pages
- horizontal spacebar swipe switches language (Arabic <-> English)
- clipboard history kept in SharedPreferences, 500 entries, tap to paste,
  long-press to delete
- follows the system dark/light theme
- no dependencies, ~21 KB

## Build

Needs JDK 17 and Android build-tools 34 (`aapt2`, `d8`, `zipalign`,
`apksigner`). `build.sh` expects the SDK at `/workspace/toolchain/sdk`; edit
the paths at the top if yours lives elsewhere.

    ./build.sh

The signed APK lands in `build/GhostKeys.apk`.

## Install

    adb install -r GhostKeys.apk

then Settings -> System -> Languages & input -> On-screen keyboard -> manage
keyboards -> enable GhostKeys, and pick it as the current keyboard.

## Notes

No autocorrect, no suggestions, no emoji panel. It is a first cut.
