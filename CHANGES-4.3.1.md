# 4.3.1 (includes 4.3.0)

New in 4.3.1
- "Today": a live "On shift now" card (hospital, hours, progress bar, time left) that becomes "Next shift in ..." when
  nothing is running; last night's shift counts after midnight. The text updates itself every 30 s.
- "Today": attendance is one quiet line that unfolds on tap; hospital rows have progress bars.
- Hospital targets saved in shifts by old versions (16, 17) were shown as hours ("1.3 shifts"): converted once, also on restore.
- Tools: "Add to calendar" sends this and next period to Google / Samsung calendar (.ics, editable shift times respected,
  AC / BC as two stretches, leave as all-day).

# 4.3.0

Fixes
- Insights: the per-hospital progress bar used a target 12x too big (target is stored in hours).
- Roster export (PDF/PNG): per-hospital target was multiplied by 12 and shown wrong.
- Roster share text: leave days now count their 12 hours, same as the PDF and the stats.
- Shift times edited in Settings now reach everything: rest-gap / fatigue warnings, reminders (including the
  clock time written in the notification), the widget. AC and BC hours were never saved; now they are.
- Shifts marked leave or absent no longer trigger fatigue warnings, weekly-limit totals, the "next shift"
  countdown or reminder alarms.
- Backup: English hospital names, shift times, target unit and display unit were not in the backup; added.
  This phone's own settings (backup folder, alarms) are no longer carried to another phone.
- Restore: the roster is replaced first in one transaction, then the settings; a bad file changes nothing.
  Every value is type-checked and clamped, so a damaged backup can no longer crash the app on start.
- Old (pre-database) installs with an old attendance code no longer trip the migration check.
- Comparison card averaged a number of shifts as if it were hours.
- Hourly rate "per shift" mode divided by a fixed 12 instead of the day-shift hours.
- Story image weekly hours disagreed with the other screens about leave and absence.
- Calculator dialog: the keyboard could not open. Arabic-Indic digits in rate / calculator fields parse now.
- Progress bar fills from the left in English.
- Date ranges use an arrow that points the right way in English.
- Background task errors with no message no longer look like success.

Look and motion
- New AMOLED black theme: true #000 surfaces, hairline edges, no moving background (saves battery on OLED).
- Monet rebuilt on Material 3 tonal logic: surface = neutral tone 6 / 98, card one step up, accent tone 80 / 40.
  The sun/moon toggle remembers whether you came from AMOLED.
- Saving a day makes its calendar cell swell once with a haptic tick.
- Entrance animations run on a hardware layer; the animated background is capped at ~20 fps and stops on
  AMOLED, in battery saver and with "static background"; today's pulse stops in battery saver too.

Tests: ConsistencyTest (new). 31 pure-logic tests pass locally; Robolectric tests need the Android SDK.
