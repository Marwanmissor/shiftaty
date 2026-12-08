package com.marwan.shifts;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure fatigue analysis (no Android classes, unit tested).
 * Input: one list of work shifts per consecutive day (off/leave already removed); index 0 is the day before the period.
 * Output: warnings that refer to day indexes, so the UI can turn them into dates and text.
 */
final class Fatigue {
    private Fatigue() {}

    /** Less rest than this (in whole hours) between two shifts is flagged. */
    static final int MIN_REST = 11;
    /** This many night shifts in a row is flagged. */
    static final int NIGHT_RUN = 4;

    static final int REST = 0, NIGHTS = 1;

    static final class Warn {
        final int type, from, to, value;
        /** value: the gap in whole hours (rounded down) for a rest warning, the number of nights otherwise. */
        Warn(int type, int from, int to, int value) { this.type = type; this.from = from; this.to = to; this.value = value; }
    }

    static List<Warn> analyze(List<List<int[]>> days) {
        List<Warn> w = new ArrayList<>();
        int streak = 0;
        for (int i = 0; i < days.size(); i++) {
            List<int[]> l = days.get(i);
            if (i > 0 && !l.isEmpty() && !days.get(i - 1).isEmpty()) {
                // measured in minutes, so a shift starting at 07:30 is not treated as 08:00
                int gapMin = ShiftStore.restGapMin(days.get(i - 1), l);
                if (gapMin >= 0 && gapMin < MIN_REST * 60) w.add(new Warn(REST, i - 1, i, gapMin / 60));
            }
            if (l.size() > 1) {
                int sgMin = ShiftStore.sameDayRestMin(l);
                if (sgMin >= 0 && sgMin < MIN_REST * 60) w.add(new Warn(REST, i, i, sgMin / 60));
            }
            boolean night = false;
            for (int[] x : l) if (ShiftStore.nightType(x[0])) night = true;
            if (night) streak++;
            if (!night || i == days.size() - 1) {
                if (streak >= NIGHT_RUN) {
                    int end = night ? i : i - 1;
                    w.add(new Warn(NIGHTS, end - streak + 1, end, streak));
                }
                streak = 0;
            }
        }
        return w;
    }
}
