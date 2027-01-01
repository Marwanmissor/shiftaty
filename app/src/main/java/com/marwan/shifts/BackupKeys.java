package com.marwan.shifts;

/**
 * What a backup file may carry (pure logic, unit tested). Every saved setting has one fixed type; a restore that
 * wrote a value of another type would crash the app on its next start, so the type of each key is checked.
 */
final class BackupKeys {
    private BackupKeys() {}

    /** 's' string, 'i' int, 'b' boolean, 0 = not part of a backup (this phone's own folder choice, alarms, bookkeeping). */
    static char type(String k) {
        if (k == null) return 0;
        if (k.matches("[dr]_\\d{4}-\\d{2}-\\d{2}|n_(r_)?\\d{4}-\\d{2}-\\d{2}_\\d[0-9a-z]|h\\d{1,2}|he\\d{1,2}|hids|hfilt|swaps|recent|pattern|rate|rate_\\d{1,2}|lang|leadList|rn\\d+|tn\\d{1,2}|hrs\\d{1,2}")) return 's';
        if (k.matches("hc\\d{1,2}|ht_\\d{1,2}_\\d{4}-\\d{2}-\\d{2}|htl_\\d{1,2}|htu_\\d{1,2}|target|tgtUnit|startday|travelgap|lasthosp|leadMin|theme|leaveTotal|rateMode|weekLimit|wlh_\\d{1,2}|st_\\d|sh_\\d|hr\\d{1,2}|roster|hk\\d{1,2}|hp\\d{1,2}|themeFam|themeMode|layIdx|metIdx")) return 'i';
        // ht_hours is the marker that says the targets in this file are hours, not shifts: a restore needs it, or
        // it cannot tell a real 24-hour target from an old 24-shift one
        // the prayer preferences are settings like any other: without them a restore on a new phone turns the
        // alerts off, or loses the per-prayer choice. A new prayer key has to be added here too.
        // how a hospital pays him: without it a restore flips every contract hospital back to a salary while
        // its price survives, and a new hospital reusing a deleted id is born on the wrong arrangement
        if (k.matches("htype_\\d{1,2}")) return 's';
        if (k.matches("prayOn|prayPre|prayOn\\d|prayPre\\d")) return 'b';
        // askShift is the shift question's switch: without it a restore leaves the question on whatever the new
        // phone held, which is not the answer he gave (his rule, 21 Dec)
        // azOn is the azkar reminders' switch: without it a restore on a new phone leaves them on whatever that
        // phone held, the same trap the shift question's switch had
        if (k.matches("remind|remindPre|remind1h|staticBg|ht_hours|askShift|themeSel|azOn|napAlarm")) return 'b';
        // the two markers that say the look has already been moved onto the six. Without them a restore on a new
        // phone runs the migrations again over values that are already in the new numbering: the black palette
        // falls back to glass and the compact badge turns into the centred pair, which he would read as the app
        // changing his shape by itself
        if (k.matches("themeFam6|metSix|laySix")) return 'b';
        // the small tools keep one string each under an x_ name: the tasbih counter, the last dhikr he was reading,
        // the last place in the Quran, and whatever a later tool adds. Only x_tasbih used to be carried, so a
        // restore on a new phone lost his reading places without a word; a key this file carries is a key the
        // restore applies, which is also what makes the count in the confirm true.
        if (k.matches("x_[a-z0-9_]+")) return 's';
        // a target as the exact count he typed, "n/d" (Beta 1): the file carries it as written, never as hours
        if (k.matches("hs_\\d{1,2}_\\d{4}-\\d{2}-\\d{2}|hsl_\\d{1,2}")) return 's';
        return 0;
    }

    static boolean allowed(String k) { return type(k) != 0; }

    /** Keeps a restored number inside what the screens can show. */
    static int clamp(String k, int v) {
        if (k.equals("startday")) return Math.max(1, Math.min(28, v));
        // 0 is a real value: no target at all. Clamping it up to 12 handed every hospital 144 hours on restore
        if (k.equals("target")) return Math.max(0, Math.min(2000, v));
        if (k.equals("tgtUnit") || k.startsWith("htu_")) return v == 18 || v == 24 ? v : 12;
        if (k.startsWith("st_")) return Math.max(0, Math.min(1439, v));
        if (k.startsWith("sh_")) return Math.max(1, Math.min(24, v));
        if (k.equals("weekLimit") || k.startsWith("wlh_")) return Math.max(0, Math.min(168, v));
        // Beta 1: the roster a hospital sits in, the roster shown, the work type and a track's hospital
        if (k.startsWith("hr") || k.equals("roster")) return Math.max(1, Math.min(DataLayer.MAX_IDS, v));
        if (k.startsWith("hk")) return v == 1 ? 1 : 0;
        if (k.startsWith("hp")) return Math.max(0, Math.min(DataLayer.MAX_IDS - 1, v));
        if (k.equals("leaveTotal")) return Math.max(0, Math.min(365, v));
        // the travel gap is clamped where he sets it, and a file was trusted: a gap of 900 minutes would warn on
        // every journey, and a negative one on none
        if (k.equals("travelgap")) return Math.max(0, Math.min(240, v));
        if (k.equals("rateMode")) return v == 1 ? 1 : 0;
        // the look he picked: a family the app still has, and one of its three modes
        if (k.equals("themeFam")) return Math.max(0, Math.min(UiKit.FAMILIES.length - 1, v));
        if (k.equals("themeMode")) return Math.max(Selection.FOLLOW, Math.min(Selection.NIGHT, v));
        // the shape: a layout the app has, and a meter arrangement it has. A file from a later version is clamped
        // rather than trusted, or the next start would index past the end of the list
        if (k.equals(Shape.K_LAYOUT)) return Math.max(0, Math.min(LayoutSpec.ALL.length - 1, v));
        if (k.equals(Shape.K_METER))
            return Math.max(0, Math.min(LayoutSpec.MeterStyle.values().length - 1, v));
        if (k.equals("lasthosp")) return Math.max(0, Math.min(ShiftStore.MAX_IDS - 1, v));
        // the alert lead: -1 is a real value, "no alert", and a day is the most it can be
        if (k.equals("leadMin")) return v <= 0 ? -1 : Math.min(v, 24 * 60);
        if (k.startsWith("ht_") || k.startsWith("htl_")) return Math.max(0, Math.min(1000, v));
        return v;
    }
}
