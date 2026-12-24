# Shiftaty 4.4.2

Built and signed 2026-12-09. versionCode 56, versionName 4.4.2, package com.marwan.shifts.v31,
minSdk 21, compileSdk/targetSdk 36. Signed with the existing keystore
(SHA-256 bba0246a8b8bce06599a0aa7270f7cb004b375d0f9608c64bdf61cba87a49061, alias shiftati).

## Not pushed yet

This tree has not been committed or pushed, and no GitHub release exists for 4.4.2. main is still
4.4.1 (71fe95e, d657696). The release still to publish carries two assets: shiftati-v4.4.2.apk and
Shiftaty.apk.

## What changed

1. No combined totals anywhere; every figure belongs to one hospital.
   - Settings > cycle: global target field, its 12/18/24 pills and the hours echo removed. Cycle start
     day and the weekly hour limit stay. A hint points at the Stats card for the target.
   - Today: one block per hospital (ring, name, "2 من 15", what is left, its own forecast). The old
     combined ring, the "شغلت X من Y" numbers and the three chips are gone. Tapping a block opens that
     hospital's target.
   - Stats: the three headline numbers and the combined bar removed; per-hospital cards stay.
   - Roster PDF/PNG: the "الإجمالي" footer card removed, one card per hospital.
   - Shared text: one line per hospital instead of a total line.
   - Report PDF: the combined worked / planned / target rows removed. The per-hospital table keeps its
     total row because it carries total pay when rates are set.
   - Calculator: one answer per hospital.
2. Bug fixed: the screens read the one global `target` pref, which the per-hospital dialog never
   wrote, so changing 17 changed nothing. Every number now reads `hTarget(h)`. `DataLayer.target()` is
   deleted; a hospital that never had a target of its own is seeded once from the old global value, so
   nothing is lost.
3. C and إجازة removed as shift types. C is the night shift; leave is the attendance status that
   already existed. Schema migration 3 maps a stored C to Night, a stored leave day to Off + the leave
   mark (it still counts 12h and still prints as إجازة), moves notes across, and folds a day that would
   name the same shift twice into one row. Old backups and saved patterns go through the same mapping
   in ShiftStore.parse / PatternStore.decode, so a restore cannot resurrect either type.
4. Tests: 75 unit tests green (new RetiredKindsTest, new retired-type migration test), 12 render tests
   green (two new: per-hospital Today/Stats, and the roster sheet).

## Toolchain used

JDK 17 (Temurin), Gradle 8.13, AGP 8.13.2, Android SDK platform 36 + build-tools 36.0.0.
Build: `gradle :app:assembleRelease :app:bundleRelease` with keystore.properties at the tree root.
