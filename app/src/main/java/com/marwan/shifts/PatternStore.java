package com.marwan.shifts;

/**
 * Pure logic for the repeating pattern ("نمط متكرر"): a short cycle of slots, each one a shift kind
 * (or SKIP = an empty rest day) plus a hospital, laid over consecutive days.
 * No Android classes here so it can be unit tested.
 */
final class PatternStore {
    private PatternStore() {}

    static final int MAX = 8;
    /** Slot value for a day with nothing on it. */
    static final int SKIP = -1;
    /** The order a tap on a slot walks through. C and leave are retired, so they are not in the cycle. */
    static final int[] CYCLE = {SKIP, 0, 1, 5, 6, 2, 8, 9, 3};

    static boolean valid(int kind) {
        for (int k : CYCLE) if (k == kind) return true;
        return false;
    }

    /** The kind that follows `kind` in the tap cycle (unknown values restart the cycle). */
    static int next(int kind) {
        for (int i = 0; i < CYCLE.length; i++) if (CYCLE[i] == kind) return CYCLE[(i + 1) % CYCLE.length];
        return CYCLE[0];
    }

    /** "0:0,1:0,-1:0" */
    static String encode(int[] kinds, int[] hosps, int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            if (i > 0) sb.append(',');
            sb.append(kinds[i]).append(':').append(hosps[i]);
        }
        return sb.toString();
    }

    /** {kinds, hosps} of equal length 1..MAX, or null when the text is not a valid pattern. */
    static int[][] decode(String s) {
        if (s == null || s.length() == 0) return null;
        String[] parts = s.split(",");
        if (parts.length < 1 || parts.length > MAX) return null;
        int[] kinds = new int[parts.length], hosps = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String[] kh = parts[i].split(":");
            if (kh.length != 2) return null;
            try {
                kinds[i] = ShiftStore.normKind(Integer.parseInt(kh[0].trim()));
                hosps[i] = Integer.parseInt(kh[1].trim());
            } catch (NumberFormatException e) { return null; }
            // a record id is one character in the roster's own encoding, so it runs to 35 (reviewer M6): the check
            // stopped at 9, and a pattern naming a tenth record was thrown away as if the text were damaged
            if (!valid(kinds[i]) || hosps[i] < 0 || hosps[i] >= ShiftStore.MAX_IDS) return null;
        }
        return new int[][]{kinds, hosps};
    }

    /** Which slot the day `daysSinceStart` days after the pattern's first day falls on. */
    static int slotFor(int daysSinceStart, int len) {
        if (len <= 0) return 0;
        return ((daysSinceStart % len) + len) % len;
    }

    /**
     * In "املأ الأيام الفاضية فقط" mode a day is written only when the pattern puts a shift on it and the day
     * still holds nothing. The normal button writes every editable day, as before.
     */
    static boolean fillable(boolean fillEmptyOnly, int kind, boolean dayTaken) {
        if (!fillEmptyOnly) return true;
        return kind != SKIP && !dayTaken;
    }
}
