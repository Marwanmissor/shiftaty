# 4.4.1 (includes 4.3.1)

Fixes
- Attendance status was lost whenever the roster was read in bulk. getDay() wrote the status as two digits ("04"),
  but getDays() and exportAll() appended the raw number ("4"), and a single digit is read back as the old
  one-choice code: خصم (4) came back as إجازة (8), and 5-7 came back as nothing. Every read path now writes the
  canonical two-digit form through one shared helper, so a status survives the calendar, the stats, a backup
  and a restore. Test: every status 1..63 round-trips through getDay, getDays and exportAll.
- Shift minutes were thrown away. Only the hour of each start was kept, so a shift set to 07:30 was measured as
  08:00 by the rest-gap / fatigue check, and the pre-shift alarm inherited whatever minute it happened to be
  scheduled in. Rest gap, same-day gap, the alarm time, the clock time in the notification, the widget and the
  "on shift now" card now use the exact minute, including shifts that run past midnight (X, AC, BC).
- RosterDb.onUpgrade was empty. There is now a versioned migration path (schema version 2): each step runs in one
  transaction, may only add structure or fix a value in place, and never deletes a row. The 1 -> 2 step completes
  the meta table and the day index and clamps any status outside the six known bits. An older build opening a
  newer database no longer throws or wipes.
- A pre-shift alarm still fired for a shift marked إجازة or غياب after the alarm was set. The alarm now re-reads
  the day when it fires and stays silent when the shift is gone or no longer worked.
- PDF / PNG / shared text counted a shift marked إجازة with its shift-type hours (24 for X, 18 for AC / BC)
  instead of the 12 leave hours. Leave now always counts 12; غياب keeps its planned hours.

Planner
- "املأ الأيام الفاضية فقط" (fill empty days only) in the repeating-pattern dialog: it writes only the days that
  still hold nothing, skips pattern slots with no shift, skips locked dates, and keeps the same undo snapshot.
  The normal apply button is unchanged. A day counts as taken by what is stored, so a shift at a hospital that is
  switched off at the moment is not overwritten.

Data
- Nothing stored changes: the roster tables, the day encoding, the notes and the backup format are exactly as in
  4.3.1. The only database change is the version bump with an additive step, so a roster written by 4.3.1 opens
  untouched (covered by MigrationTest).

Taken from the 4.4.0 draft, after review
- Start / end times are derived from the real stretches of each shift (AC and BC as two stretches), so the minute
  tables follow whatever is set in Settings.
- Its two tests: edited minute times reaching the countdown / alarm tables, and the 10 h 59 min rest case.

Not taken from the 4.4.0 draft
- The widget and the notification were switched to a 24-hour "08:30" label. The app keeps its 12-hour Arabic
  wording ("8:30 مساء") and only adds the minute.
- A second rest-gap implementation reading ShiftTimes directly next to the minute tables. One path is kept so
  every screen, alarm and warning gives the same answer.
- Its rest-gap test edited the times without syncing the tables; the app always syncs (applyTimes), so the test
  was adapted to do the same instead of relying on the second path.

Tests: 68 unit tests (51 pure logic, 17 Robolectric) and 13 screenshot renders, all passing.
