# Shiftaty keeps no reflection of its own: the app draws every screen in code, and the only class it asks for by
# name is the test harness probe in RosterDb, which is never on a phone. R8 is told not to warn about it.
-dontwarn org.robolectric.**

# The four entry points the manifest names. R8 reads the manifest and keeps them, and these lines say so out loud
# rather than leaving it to be inferred: an entry point that gets renamed is a widget or an alarm that never runs.
-keep class com.marwan.shifts.MainActivity { *; }
-keep class com.marwan.shifts.FileProv { *; }
-keep class com.marwan.shifts.ShiftWidget { *; }
-keep class com.marwan.shifts.Reminder { *; }
-keep class com.marwan.shifts.NetJob { *; }
# Every fragment the platform re-creates by name: a rotation rebuilds it from the saved state, and a renamed class is a
# crash on the way back. SheetFragment was the first; PhotoFragment is the viewer kept across a rotation, and without
# this line a minified build throws Fragment$InstantiationException the first time the photo comes back.
-keep public class com.marwan.shifts.SheetFragment { public <init>(); }
-keep public class com.marwan.shifts.PhotoFragment { public <init>(); }

# The widget's update period and the app's own names are read through the platform's reflection on the manifest,
# so the annotations on the kept classes are kept with them.
-keepattributes *Annotation*

# A crash report is only worth sending if its lines name the code. The source is public, so renaming hides nothing: the
# release is still shrunk and optimised, and its stack traces read as they are written here.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable
