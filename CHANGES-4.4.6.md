# Shiftaty 4.4.6

versionCode 61, versionName 4.4.6, package com.marwan.shifts.v31, minSdk 21, compileSdk/targetSdk 36.
Signed with the existing keystore (SHA-256 bba0246a8b8bce06599a0aa7270f7cb004b375d0f9608c64bdf61cba87a49061,
alias shiftati). Only the source is in this repository: the APK goes to him directly.

## What changed

1. The header no longer shows a Hijri date, and the calendar code behind that slot is gone (`Hijri.java`).
   4.4.3's notes still describe it; this file is the correction.
2. The exported roster says what a shift was. Every exported shift label carries (إجازة) / (غياب),
   (Leave) / (Absence) in the shared text, the PNG and the PDF, and the week story does the same.
   A night he worked and a night he took as leave no longer print identically.
3. The story total says which roster it counts: «إجمالي الأسبوع: 48 ساعة · الفعلي» in the record,
   «· المخطط» in wishes. The arithmetic is untouched.
4. An English export runs left to right. The roster and the story were drawn in absolute right-to-left
   coordinates, so on an English phone day 1 sat at the right edge with the hospital names beyond it.
5. The alarms: SCHEDULE_EXACT_ALARM is declared, checked, requested
   (ACTION_REQUEST_SCHEDULE_EXACT_ALARM for our own package, from Settings and once on first run), and
   everything is booked again when the phone's answer changes. `setAlarmClock` stays refused: it is the only
   call Doze never throttles, but it puts a permanent alarm icon in the status bar, and the thing it would
   buy is a nine-minute slip between two alarms thirty minutes apart, only when the app is already in Doze.
   Considered, not missed.
6. The battery exemption asks for itself (ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) from the Alerts card
   and once on first run, and the second step is offered by capability, not by brand: the maker's own screen
   where one resolves, the system battery list otherwise, and no row at all when neither opens.
   The wording no longer promises that a prayer alert cannot be late: it says a prayer alert can still be a
   few minutes late when the phone has not granted the exact-alarm permission.
7. Prayer alerts are booked in Cairo time whatever zone the phone is in.
8. The week counts hours worked, the swap field no longer asks for a number it never used, and a target of 0
   is a target of nothing rather than being clamped up.
9. The prayer cache keeps the month before and the month after, and a month counts only when it is whole.
10. The backup round-trips: a day carrying two shifts and a nap («10n1,00») is no longer dropped on restore.
11. The month screen survives a week pattern led by a half shift (A, B, AC, BC): `patternKind` answered from a
    five-entry table and threw ArrayIndexOutOfBounds.
12. A share tap on a phone with nothing that can take the file says so instead of crashing (three sites).
13. The day sheet comes back after a rotation, on the same day and the same shift.
14. The theme can go back to following the phone, and the chosen side is remembered per direction.
15. Dialogs read Arabic-Indic digits, the target dialog opens in them, and the stats cache key includes the
    day so a screen opened after midnight does not serve yesterday's numbers.
16. Dead weight removed: 129 string resources nothing read, the Hijri header slot, and the transliteration
    bug that turned a field of digits into gibberish while keeping «مستشفى 6 أكتوبر» intact.

## Tests

Run with `./gradlew testDebugUnitTest`. ShotTest's fifty renders are run in chunks: together they are killed
by the kernel for memory on a small machine, not by a failing assertion.
