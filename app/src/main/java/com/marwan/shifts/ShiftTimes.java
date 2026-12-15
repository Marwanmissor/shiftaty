package com.marwan.shifts;

/**
 * When each shift type actually starts and how long it runs, in minutes.
 *
 * Arabic rosters put a shift on a calendar day, but the shift itself can run into the next morning:
 * X is 24 hours, and AC / BC are A or B followed by the night, so they end at 08:00 the next day.
 * Everything that asks "do these two shifts collide?" or "how long is this shift?" reads this class,
 * never a flat 12. The times are defaults; the user can change each one in Settings (prefs st_<kind>
 * and sh_<kind>), which is what lets the app work for any hospital and any roster.
 */
final class ShiftTimes {
    private ShiftTimes() {}

    static final int OFF = -1;

    /** Minutes past midnight, indexed by shift kind (see UiKit.KIND_NAME / ORDER). */
    static final int[] START_DEF = {
            8 * 60,    // 0 داي  (long day)
            20 * 60,   // 1 نايت (night)
            8 * 60,    // 2 X    24 hours
            OFF,       // 3 أوف
            OFF,       // 4 إجازة
            8 * 60,    // 5 A    morning
            14 * 60,   // 6 B    afternoon
            20 * 60,   // 7 C    night
            8 * 60,    // 8 AC   morning, then the night: 08:00 to 08:00 next day
            14 * 60    // 9 BC   afternoon then night
    };

    /** Hours the shift counts toward the cycle, per kind. Editable. */
    static final int[] HOURS_DEF = {
            12, 12, 24, 0, 0, 6, 6, 12, 18, 18
    };

    /** AC has a 14:00-20:00 break between the morning and the night, so its span is 6h longer than its hours. */
    static final int[] GAP = {
            0, 0, 0, 0, 0, 0, 0, 0, 6 * 60, 0
    };

    static final int[] START = START_DEF.clone();
    static final int[] HOURS = HOURS_DEF.clone();

    /** Reads the saved start time and hours of every shift type (the defaults when nothing was saved or the value is nonsense). */
    static void load(android.content.SharedPreferences sp) {
        for (int k = 0; k < START.length; k++) {
            if (START_DEF[k] == OFF) continue;
            int st, sh;
            try { st = sp.getInt("st_" + k, START_DEF[k]); sh = sp.getInt("sh_" + k, HOURS_DEF[k]); }
            catch (ClassCastException e) { st = START_DEF[k]; sh = HOURS_DEF[k]; }
            // A start is a real time of day and a length is a real length; nothing else is judged here. A shift is
            // allowed to run past midnight - 8pm to 8am is one shift, and it stays on the day it started for every
            // count - so a rule that start plus hours has to fit inside one day would clamp a legitimate night shift.
            START[k] = st < 0 || st >= 1440 ? START_DEF[k] : st;
            HOURS[k] = sh < 1 || sh > 24 ? HOURS_DEF[k] : sh;
        }
        syncStore();
    }

    /**
     * Pushes the editable times into ShiftStore's tables, which the rest-gap and fatigue checks, the reminders
     * and the screens read. The minute tables are the exact ones; the hour tables are kept for the labels that
     * print a whole hour. AC and BC start with A / B and end where the night ends.
     */
    static void syncStore() {
        for (int k = 0; k < START.length; k++) {
            if (START_DEF[k] == OFF) { ShiftStore.START_MIN[k] = 0; ShiftStore.END_MIN[k] = 0; continue; }
            // the real stretches of the shift: AC and BC are two, so the first start and the last end are what count
            long first = Long.MAX_VALUE, last = Long.MIN_VALUE;
            for (long[] span : spans(k, 0)) { first = Math.min(first, span[0]); last = Math.max(last, span[1]); }
            if (first == Long.MAX_VALUE) continue;
            ShiftStore.START_MIN[k] = (int) first;
            ShiftStore.END_MIN[k] = (int) last;
            ShiftStore.START[k] = (int) (first / 60L);
            ShiftStore.END[k] = (int) ((last + 59L) / 60L);   // a shift ending 19:30 reads as 20, never as 19
        }
    }

    /** Back to the shipped times (tests). */
    static void reset() {
        System.arraycopy(START_DEF, 0, START, 0, START.length);
        System.arraycopy(HOURS_DEF, 0, HOURS, 0, HOURS.length);
        syncStore();
    }

    static int start(int kind) { return kind >= 0 && kind < START.length ? START[kind] : OFF; }
    static int hours(int kind) { return kind >= 0 && kind < HOURS.length ? HOURS[kind] : 0; }

    /** The hour of the day a shift ends, from its start and length: what Settings shows in place of the length. */
    static int endHour(int kind) { return ((start(kind) + hours(kind) * 60) / 60) % 24; }

    /**
     * The length, in whole hours, of a shift that starts where it does now and ends at the given hour: 1 to 24, so
     * an end equal to the start is a whole day, and an end before the start runs past midnight.
     */
    static int lengthTo(int kind, int endHour) {
        int len = ((endHour * 60 - start(kind)) % 1440 + 1440) % 1440;
        return len == 0 ? 24 : Math.max(1, (len + 59) / 60);
    }

    /** How long one stretch of the shift occupies real time, in minutes. */
    static int dur(int kind) {
        if (kind < 0 || kind >= HOURS.length) return 0;
        return hours(kind) * 60;
    }

    static final int A = 5, B = 6, AC = 8, BC = 9, NIGHT = 1;

    /**
     * The stretches of real time a shift actually occupies, in minutes from midnight of its own day.
     * AC and BC are A or B followed by the night with a break in between, so they are two stretches:
     * he is free during the gap and a shift there is not a double booking.
     */
    static long[][] spans(int kind, long day) {
        if (!timed(kind)) return new long[0][];
        if (kind == AC) return new long[][]{one(A, day), one(NIGHT, day)};
        if (kind == BC) return new long[][]{one(B, day), one(NIGHT, day)};
        return new long[][]{one(kind, day)};
    }

    private static long[] one(int kind, long day) { return new long[]{startAt(kind, day), endAt(kind, day)}; }

    /** True when a kind actually occupies time (off and leave do not). */
    static boolean timed(int kind) { return start(kind) != OFF && dur(kind) > 0; }

    /** Start of the shift, in minutes from midnight of its own calendar day. */
    static long startAt(int kind, long day) { return day * 1440L + start(kind); }

    /** End of the shift, in the same absolute minutes. */
    static long endAt(int kind, long day) { return startAt(kind, day) + dur(kind); }

    /**
     * True when two shifts overlap in real time, on any hospital and across midnight.
     * Shifts that only touch (one ends exactly when the other starts) do not overlap.
     */
    static boolean overlap(int kindA, long dayA, int kindB, long dayB) {
        for (long[] a : spans(kindA, dayA))
            for (long[] b : spans(kindB, dayB))
                if (a[0] < b[1] && b[0] < a[1]) return true;
        return false;
    }

    /** "08:00" / "20:00" style clock label for a start minute. */
    static String clock(int minutes) {
        if (minutes < 0) return "";
        int m = ((minutes % 1440) + 1440) % 1440;
        return String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
    }
}
