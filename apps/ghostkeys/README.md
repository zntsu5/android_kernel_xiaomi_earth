# GhostKeys

An input method with the things the stock keyboards would not do together:
swipe on the spacebar for the language, no language switch key, and a
clipboard history that never expires.

## Typing
- QWERTY and a full Arabic layout on a fixed column grid, so keys of the
  same size really are the same size in every row
- numbers row on top, two symbol pages of punctuation, maths, arrows
  and currency, Arabic harakat page
- long press a key for its neighbour: hamza forms under alef, hamza on ya
  and alef maqsura under ya, hamza on waw under waw, ta marbuta under ha,
  lam alef under lam, shifted symbols under the digits
- a small hint in the corner of every key that hides something
- the pressed key is magnified in a bubble above the finger
- double space types a full stop
- glide typing: slide over the letters of a word and lift, the trail is
  drawn under the finger and the best match from the dictionary is written

## Words
- suggestions from a built in dictionary plus the words you type
- quick phrases: type a short word, press space, the long text appears

## Clipboard
- every clip is stored, five hundred of them, never expires
- tap to paste, long press to delete, clear all from the header

## Panels
- emoji, about 260 of them, with a recent row
- edit panel: copy, cut, paste, select all, undo, cursor left and right
- calculator: four functions, brackets, decimals, insert the result into the
  field you were typing in
- email: tapping at sign offers gmail.com, yahoo.com, outlook.com and friends

## Look and feel
- the app speaks Arabic and English, follows the system by default and can
  be pinned to either
- dark, light or follow system, five accent colours
- keyboard height, corner roundness, gap between keys, letter size, outlines
- vibration with a length you choose, click sound, key magnification
- suggestions, auto capital, glide typing, spacebar swipe and the number row
  can each be switched off
- long press delay
- no dependencies, about 45 KB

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

Everything else lives behind the gear in the strip above the keys.
