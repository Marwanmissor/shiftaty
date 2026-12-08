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

    /** Less rest than this between two shifts is flagged. */
    static final int MIN_REST = 11;
    /** This many night shifts in a row is flagged. */
    static final int NIGHT_RUN = 4;

    static final int REST = 0, NIGHTS = 1;

    static final class Warn {
        final int type, from, to, value;
        Warn(int type, int from, int to, int value) { this.type = type; this.from = from; this.to = to; this.value = value; }
    }

    static List<Warn> analyze(List<List<int[]>> days) {
        List<Warn> w = new ArrayList<>();
        int streak = 0;
        for (int i = 0; i < days.size(); i++) {
            List<int[]> l = days.get(i);
            if (i > 0 && !l.isEmpty() && !days.get(i - 1).isEmpty()) {
                int gap = ShiftStore.restGap(days.get(i - 1), l);
                if (gap >= 0 && gap < MIN_REST) w.add(new Warn(REST, i - 1, i, gap));
            }
            if (l.size() > 1) {
                int sg = ShiftStore.sameDayRest(l);
                if (sg >= 0 && sg < MIN_REST) w.add(new Warn(REST, i, i, sg));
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
