# Shiftaty 4.4.3

Built and signed 2026-12-09. versionCode 57, versionName 4.4.3, package com.marwan.shifts.v31,
minSdk 21, compileSdk/targetSdk 36. Signed with the existing keystore
(SHA-256 bba0246a8b8bce06599a0aa7270f7cb004b375d0f9608c64bdf61cba87a49061, alias shiftati).

## What changed

1. الإعدادات is a board, not a list of rows (اتجاه «لوحة»).
   - Full screen of cards: hospitals, roster and target, reminders, look, backup. Each card states its own
     current value; only the hospitals card edits in place.
   - Four pages of their own behind the cards that have detail: roster and target, reminders, look, backup.
   - Everything saves the moment it changes, and runs the side effects the old Save button used to run
     (shift times, reminders, the period, the theme, the language).
   - One palette under the selected hospital instead of one per hospital: the duplicate colour strip is gone.
   - Tablet and narrow rules from the spec sheet: one column at 360dp and below, two columns above it, the
     content capped at 840dp on a tablet.
2. The header he picked (اتجاه أ) on اليوم: greeting, the Gregorian date, the Hijri date from the Umm al-Qura
   calendar, the theme toggle and the settings button, then the basmala band in Scheherazade New with its
   full tashkeel between two hairlines.
3. IBM Plex Sans Arabic is the app's face everywhere: Regular for text, Medium for emphasis, SemiBold for
   titles and the big numbers.
4. One language across the whole app, and it changes in place.
   - Root cause of the mixed screens: the background workers (reminders, widget) re-attached the locale table
     to the bare application context, whose resources follow the phone. A phone in English with العربية
     selected in the app therefore painted the tab bar in Arabic and every screen rendered after that in
     English. The table now always reads a language-wrapped context.
   - Switching language no longer restarts the app: resources, theme, tab bar labels and the column are
     rebuilt in place.
5. «شارك التطبيق» on the tools tab: the permanent download link as a QR code drawn from a stored matrix (no
   library, no internet), plus copy and send.
6. The last row on أدوات no longer ends flush under the floating tab bar.
7. Tests: 85 unit tests green (new: Hijri date, QR matrix, settings-board rendering at 360/411/800dp).

## Toolchain used

JDK 17 (Temurin 17.0.21.1), Android SDK platform 36 and build-tools 36.0.0, Gradle 8.14.3, AGP 8.13.2.
