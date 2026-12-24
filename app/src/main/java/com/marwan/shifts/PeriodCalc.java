package com.marwan.shifts;

import java.util.Calendar;

/** Roster period maths, independent of any Activity. */
final class PeriodCalc {
    private PeriodCalc() {}

    static Calendar midnight(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    /** First day of the period that contains "today", moved by offset periods. */
    static Calendar start(Calendar today, int startDay, int offset) {
        // Calendar rolls 29 to 31 into the next month in February, and 0 or a negative day into the month before,
        // which would move the whole period without saying so. The settings field closes the range at 28; a value
        // saved by an older build does not, so it is closed here too.
        int sd = Math.max(1, Math.min(28, startDay));
        Calendar c = midnight((Calendar) today.clone());
        if (c.get(Calendar.DAY_OF_MONTH) < sd) c.add(Calendar.MONTH, -1);
        c.set(Calendar.DAY_OF_MONTH, sd);
        c.add(Calendar.MONTH, offset);
        c.set(Calendar.DAY_OF_MONTH, sd);
        return c;
    }

    /**
     * The first instant after the period: the last day's own midnight is the start of that day, not its end, so a
     * time on the last day is not "before" it (the third review, item 8).
     */
    static Calendar afterEnd(Calendar start) {
        Calendar e = end(start);
        e.add(Calendar.DAY_OF_MONTH, 1);
        return e;
    }

    static Calendar end(Calendar start) {
        Calendar e = (Calendar) start.clone();
        e.add(Calendar.MONTH, 1);
        e.add(Calendar.DAY_OF_MONTH, -1);
        return e;
    }
}
