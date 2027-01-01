# The app as it is, measured

Numbers taken from the tree at bfc5be4 on main, before beta22, recounted there with the commands named beside them. Nothing
here is a verdict; it is what a change would have to move. A count that is not measured is marked as an estimate.

## Size

| | Files | Lines |
|---|---|---|
| app code (`app/src/main/java`) | 70 | 25,385 |
| tests (`app/src/test/java`) | 411 | 33,453 |

Counted with `find app/src -name '*.java' | wc -l` and `cat` through `wc -l`. 130 classes, interfaces and enums
in the app code (every `class`, `interface` and `enum` declaration, nested ones included). Two components outside the activity: the widget receiver and
the reminder receiver. Three libraries: androidx.biometric, JUnit and Robolectric, all of them test-side except
the biometric one.

The ten largest files, which is where a change costs the most:

| Lines | File |
|---|---|
| 1858 | SettingsScreen |
| 1580 | UiKit |
| 1549 | Extras |
| 1498 | ExportLayer |
| 1444 | MainActivity |
| 1397 | DataLayer |
| 1101 | DialogLayer |
| 1027 | TodayScreen |
| 966 | CalendarScreen |
| 953 | Reminder |

The method-length count is an estimate: the scanner that produces it reads a `switch` body as a method, so a
file full of glyph cases looks like one very long method. It is not used to decide anything here.

## Where the coupling is

| | Count | What it means for a change |
|---|---|---|
| mutable `static` fields in the app code | 52 | The state of a screen lives partly in the class, not in the object. Theme tokens are a handful of these; the rest are caches and last-value holders. This is the reason a screen cannot be tested alone and the reason two screens can disagree. |
| direct `sp.edit()` calls | 108, across 23 files | Preferences are written from wherever the code happens to be. RosterDb holds the roster, but settings still go straight to SharedPreferences, so a new setting is a new key in a new file with no one place that knows the set. |
| distinct `R.string` keys used in code | 735 | 633 strings defined in each language, Arabic and English in step. |
| Arabic literals in the app code | 46 in code | Of the 46, twenty-eight are data rather than prose: the twelve Hijri month names, the weekday initials, the two prayer markers, the name fragments the hospital names are built from, and the separators the team sheet splits on. Six are prose that never reaches the translator: «يوم واحد», the four day-count forms in UiKit, and the « و» that joins two labels. |
| methods over 60 lines | 10 (estimate, last measured before this count) | Each is a place where a change is read as a whole rather than by name. |

## What the structure is

One activity, four screens built as views (Today, Calendar, Insights, Tools), a settings board with four pages
of its own, sheets and dialogs, and a data layer that caches month strings and hospital lists. The roster is in
SQLite behind RosterDb; everything else is in SharedPreferences; photos are files. There is no view model layer,
no dependency injection and no coroutine or thread pool beyond one executor for the migration.

## What a change costs, in the same terms

These are estimates with what they are based on, not measurements.

| Change | Size | Why |
|---|---|---|
| Add a setting | small, under an hour | one string pair, one key, one control; the risk is that nothing enforces the key's name or its backup type, so it has to be added to BackupKeys by hand |
| Add a screen | medium, a day | a new class built as views, a tab or an entry point, and its own tests; it inherits the theme tokens for free |
| Move settings behind one store | medium, one to two days | 102 call sites across 22 files; mechanical, but every key name has to keep working for backups and old installs |
| Remove the mutable static state | large, several days | it reaches every screen; it would make the screens testable in isolation and would remove the class of bug where two screens disagree about the same day |
| Split the two biggest screens | medium, a day each | they are one board plus pages already, so the seams exist; the tests around them are thick enough to catch a mistake |

The cheapest useful change from this list is the settings store, because it removes the largest number of
duplicate decisions. The most valuable is the static state, and it is also the most expensive.
