# GhostKeys

Small IME with the three things the stock keyboards would not do together:
swipe on the spacebar for the language, no language switch key, and a
clipboard history that never expires.

- QWERTY and a full 33 key Arabic layout, symbols on two pages
- horizontal spacebar swipe switches language
- clipboard history in SharedPreferences, 500 entries, tap to paste,
  long press to delete
- emoji panel, about 260 emoji
- word suggestions from a built in dictionary plus words the user types
- long press a letter for accents and hamza forms
- dark and light themes, accent colour, keyboard height, haptics
- no dependencies, about 33 KB

## Build

Needs JDK 17 and Android build-tools 34 (`aapt2`, `d8`, `zipalign`,
`apksigner`). `build.sh` expects the SDK at `/workspace/toolchain/sdk`; edit
the paths at the top if yours lives elsewhere.

    ./build.sh

The signed APK lands in `build/GhostKeys.apk`. `ghost.keystore` holds the
signing key, keep it so updates install over the previous version.

## Install

    adb install -r GhostKeys.apk

then Settings -> System -> Languages & input -> On-screen keyboard -> manage
keyboards -> enable GhostKeys, and pick it as the current keyboard.

Settings for height, theme, accent and haptics are behind the Settings link
in the clipboard or emoji panel.
