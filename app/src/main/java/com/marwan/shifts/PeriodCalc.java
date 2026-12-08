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
        Calendar c = midnight((Calendar) today.clone());
        if (c.get(Calendar.DAY_OF_MONTH) < startDay) c.add(Calendar.MONTH, -1);
        c.set(Calendar.DAY_OF_MONTH, startDay);
        c.add(Calendar.MONTH, offset);
        c.set(Calendar.DAY_OF_MONTH, startDay);
        return c;
    }

    static Calendar end(Calendar start) {
        Calendar e = (Calendar) start.clone();
        e.add(Calendar.MONTH, 1);
        e.add(Calendar.DAY_OF_MONTH, -1);
        return e;
    }
}
