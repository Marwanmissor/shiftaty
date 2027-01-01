package com.marwan.shifts;

/**
 * When each shift type actually starts and how long it runs, in minutes.
 * Everything that asks "do these two shifts collide?" or "how long is this shift?" reads this class.
 */
final class ShiftTimes {
    private ShiftTimes() {}

    static final int OFF = -1;
    static final int A = 5, B = 6, AC = 8, BC = 9, NIGHT = 1;

    /** Minutes past midnight, indexed by shift kind (see UiKit.KIND_NAME / ORDER). */
    static final int[] START_DEF = {
            8 * 60,    // 0 D    (long day)
            20 * 60,   // 1 N    (night)
            8 * 60,    // 2 X    24 hours
            OFF,       // 3 Off
            OFF,       // 4 retired leave
            8 * 60,    // 5 A    morning
            14 * 60,   // 6 B    afternoon
            20 * 60,   // 7 retired C
            8 * 60,    // 8 AC   morning + night
            14 * 60    // 9 BC   afternoon + night
    };

    /** Hours the shift counts toward the cycle, per kind. Editable. */
    static final int[] HOURS_DEF = {
            12, 12, 24, 0, 0, 6, 6, 12, 18, 18
    };

    static final int[] START = START_DEF.clone();
    static final int[] HOURS = HOURS_DEF.clone();

    /** Reads the saved start time and hours of every shift type, then derives AC/BC from A/B + NIGHT. */
    static synchronized void load(android.content.SharedPreferences sp) {
        for (int k = 0; k < START.length; k++) {
            if (START_DEF[k] == OFF) continue;
            if (k == AC || k == BC) continue; // derived below from their halves
            int st, sh;
            try { st = sp.getInt("st_" + k, START_DEF[k]); sh = sp.getInt("sh_" + k, HOURS_DEF[k]); }
            catch (ClassCastException e) { st = START_DEF[k]; sh = HOURS_DEF[k]; }
            START[k] = st < 0 || st >= 1440 ? START_DEF[k] : st;
            HOURS[k] = sh < 1 || sh > 24 ? HOURS_DEF[k] : sh;
        }
        // Combos always track their component halves so editing A, B or Night updates AC/BC hours too
        START[AC] = START[A];
        START[BC] = START[B];
        HOURS[AC] = HOURS[A] + HOURS[NIGHT];
        HOURS[BC] = HOURS[B] + HOURS[NIGHT];
        syncStore();
    }

    /** Pushes the editable times into ShiftStore's tables. */
    static synchronized void syncStore() {
        for (int k = 0; k < START.length; k++) {
            if (START_DEF[k] == OFF) { ShiftStore.START_MIN[k] = 0; ShiftStore.END_MIN[k] = 0; continue; }
            long first = Long.MAX_VALUE, last = Long.MIN_VALUE;
            for (long[] span : spans(k, 0)) { first = Math.min(first, span[0]); last = Math.max(last, span[1]); }
            if (first == Long.MAX_VALUE) continue;
            ShiftStore.START_MIN[k] = (int) first;
            ShiftStore.END_MIN[k] = (int) last;
            ShiftStore.START[k] = (int) (first / 60L);
            ShiftStore.END[k] = (int) ((last + 59L) / 60L);
        }
    }

    /** Back to the shipped times (tests). */
    static synchronized void reset() {
        System.arraycopy(START_DEF, 0, START, 0, START.length);
        System.arraycopy(HOURS_DEF, 0, HOURS, 0, HOURS.length);
        syncStore();
    }

    static int start(int kind) { return kind >= 0 && kind < START.length ? START[kind] : OFF; }
    static int hours(int kind) { return kind >= 0 && kind < HOURS.length ? HOURS[kind] : 0; }

    /**
     * One shift kind's length, read from these prefs exactly as load() would read it, without touching the shared
     * tables. A count must not read a length another thread can rewrite under it, and it must count with the same
     * numbers the screen it is counting for was drawn with.
     */
    static int hoursFrom(android.content.SharedPreferences sp, int kind) {
        if (kind < 0 || kind >= HOURS_DEF.length) return 0;
        if (kind == AC) return hoursFrom(sp, A) + hoursFrom(sp, NIGHT);
        if (kind == BC) return hoursFrom(sp, B) + hoursFrom(sp, NIGHT);
        if (START_DEF[kind] == OFF) return HOURS_DEF[kind];
        int sh;
        try { sh = sp.getInt("sh_" + kind, HOURS_DEF[kind]); }
        catch (ClassCastException e) { sh = HOURS_DEF[kind]; }
        return sh < 1 || sh > 24 ? HOURS_DEF[kind] : sh;
    }

    /** The hour of the day a shift ends, from its start and length. */
    static int endHour(int kind) { return ((start(kind) + hours(kind) * 60) / 60) % 24; }

    /** The length, in whole hours (1..24), from current start to the given endHour. */
    static int lengthTo(int kind, int endHour) {
        int len = ((endHour * 60 - start(kind)) % 1440 + 1440) % 1440;
        return len == 0 ? 24 : Math.max(1, (len + 59) / 60);
    }

    static int dur(int kind) {
        if (kind < 0 || kind >= HOURS.length) return 0;
        return hours(kind) * 60;
    }

    /** The stretches of real time a shift occupies, in minutes from midnight of its own day. */
    static long[][] spans(int kind, long day) {
        if (!timed(kind)) return new long[0][];
        if (kind == AC) return new long[][]{one(A, day), one(NIGHT, day)};
        if (kind == BC) return new long[][]{one(B, day), one(NIGHT, day)};
        return new long[][]{one(kind, day)};
    }

    private static long[] one(int kind, long day) { return new long[]{startAt(kind, day), endAt(kind, day)}; }

    static boolean timed(int kind) { return start(kind) != OFF && dur(kind) > 0; }
    static long startAt(int kind, long day) { return day * 1440L + start(kind); }
    static long endAt(int kind, long day) { return startAt(kind, day) + dur(kind); }

    static boolean overlap(int kindA, long dayA, int kindB, long dayB) {
        for (long[] a : spans(kindA, dayA))
            for (long[] b : spans(kindB, dayB))
                if (a[0] < b[1] && b[0] < a[1]) return true;
        return false;
    }

    static String clock(int minutes) {
        if (minutes < 0) return "";
        int m = ((minutes % 1440) + 1440) % 1440;
        return String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
    }
}
