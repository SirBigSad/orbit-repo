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
- **Stops repeating a bad correction.** Backspace right after a correction brings your word back. Do that
  twice for the same word and it is never corrected again. Clear the list under Settings › Keyboard & Typing.
- **Private mode.** A toolbar button (the eye with a line through it). While it is on, nothing you type is
  learned and nothing you copy is saved to clipboard history. A "Private" chip stays in the suggestion bar.
- **Fan-out hold menu.** Holding a key fans its choices out in an arc of pills, like holding an app in the launcher.
- **Orbit toolbar.** The orbit mark opens the tools, round buttons have a thin ring, and the word that is about
  to replace yours sits in an accent pill.
- **Thumb arc.** A toolbar button (the orbit mark, "Thumb arc"). The letters move onto rings around a round
  Enter key by the bottom-right corner, for typing with the right thumb, and stay out of the left quarter of the
  screen. Backspace is at the top end of the outer ring, shift sits beside "z", and the space bar is a long
  curved pill on the inner ring.
  The number row is hidden in this mode (digits are on the ?123 page). Swipe typing works: each point of the
  swipe is mapped back to the straight keyboard before the engine reads it.
- **Banners.** The suggestion bar says "Slide to move the cursor", "Let go to delete the marked words" or
  "Slide to one, then let go" during those gestures, and "Autocorrect and learning are off here" in password boxes.
- **Swipe lights.** Keys light up in the accent color as a swipe passes over them, and when tapped.
- **Small touches.** The keyboard dims behind the hold menu, Enter has a glow ring, and suggestions from your
  contacts or shortcuts carry a small icon.
- **Either thumb.** In thumb arc mode, two small buttons in the far corner switch the rings to the other thumb
  and go back to the full keyboard.
- **Orbit styling elsewhere.** Tools sit in ringed circles, clipboard cards are rounder with an accent outline
  when pinned, the hold menu's choices are joined by a dotted arc, and the voice screen has a round accent mic
  with a sound wave.
- **Defaults.** Number row on, symbol hints on keys, swiping from backspace deletes whole words,
  clipboard history on, and clipboard and editing tools first in the toolbar.
- Its own name, icon and app id. FUTO's update checker is off, since FUTO's builds can't install over this one.

Everything FUTO Keyboard's payment and license screens do is unchanged.

## Already in the engine

Swipe typing, on-device autocorrect with a strength slider, undoing a correction with backspace, learning your
words, sliding the space bar to move the cursor, text shortcuts (personal dictionary), copied codes offered in
the suggestion bar, emoji suggestions, offline voice typing, resizing, one-handed, split and floating modes,
clipboard pins, edit tools, sound and vibration strength, and exporting settings to a backup file.

## Not built

- **Flick down for a symbol.** Sliding off a key is how a swipe-typed word starts, so the two can't be told apart.
  Hold the key instead.
- **Following the launcher's pinned month.** The keyboard follows the calendar month. Matching a month or
  holiday look chosen in the launcher needs the launcher to share that choice.

## Building

Every push builds the APK on GitHub (`.github/workflows/build.yml`) and posts it under Releases.
`tools/orbit/gen_themes.py` regenerates the monthly themes from the launcher's `src/core.js`.

## License

[FUTO Source First License 1.1](LICENSE.md), the same as FUTO Keyboard. In short: free to use, and you may
change and share it only for non-commercial purposes. The original Android keyboard code is Apache-2.0
(see [NOTICE](NOTICE)).
