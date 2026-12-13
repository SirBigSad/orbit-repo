# Orbit Keyboard

A phone keyboard that matches the Orbit (Ticker) launcher: the same month-by-month colors, a number row,
and small symbols on every key. It works fully offline.

**This is a modified version of [FUTO Keyboard](https://github.com/futo-org/android-keyboard).**
Swipe typing, autocorrect, voice typing and nearly everything else come from FUTO's work. Orbit Keyboard is a
personal, non-commercial project. It is not made or endorsed by FUTO, and "FUTO" is their trademark.
FUTO's original README is in [README-FUTO.md](README-FUTO.md).

## Install

1. Open **Releases**, tap `OrbitKeyboard.apk` in the newest build, and open it to install.
   Updates install over the old version.
2. Open **Orbit Keyboard** and follow the two setup steps (turn it on, then switch to it).

It has its own app id (`com.sirbigsad.orbitkeyboard`), so it installs next to FUTO Keyboard or any other keyboard.
To go back, pick your old keyboard under Android Settings › General management › Keyboard list and default.

## What Orbit changes

- **Orbit colors.** Twelve themes, one per month, taken from the launcher's color table. The default theme
  follows the calendar month. Pick a fixed month under Settings › Theme.
- **Math in the suggestion bar.** Type `12*8` and a chip shows `= 96`; tap it to type the answer.
  Minus and divide need spaces (`10 - 4`) or an `=` at the end, so phone numbers and dates are left alone.
- **Defaults.** Number row on, symbol hints on keys, swiping from backspace deletes whole words,
  clipboard history on, and clipboard and editing tools first in the toolbar.
- Its own name, icon and app id. FUTO's update checker is off, since FUTO's builds can't install over this one.

Everything FUTO Keyboard's payment and license screens do is unchanged.

## Already in the engine

Swipe typing, on-device autocorrect with a strength slider, undoing a correction with backspace, learning your
words, sliding the space bar to move the cursor, text shortcuts (personal dictionary), copied codes offered in
the suggestion bar, emoji suggestions, offline voice typing, resizing, one-handed, split and floating modes,
clipboard pins, edit tools, sound and vibration strength, and exporting settings to a backup file.

## Not built yet

Thumb arc mode, the fan-out menu when holding a key, flicking down on a key for its symbol, a private-mode
switch, and stopping a correction for good after undoing it twice.

## Building

Every push builds the APK on GitHub (`.github/workflows/build.yml`) and posts it under Releases.
`tools/orbit/gen_themes.py` regenerates the monthly themes from the launcher's `src/core.js`.

## License

[FUTO Source First License 1.1](LICENSE.md), the same as FUTO Keyboard. In short: free to use, and you may
change and share it only for non-commercial purposes. The original Android keyboard code is Apache-2.0
(see [NOTICE](NOTICE)).
