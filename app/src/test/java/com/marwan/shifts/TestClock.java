package com.marwan.shifts;

import java.util.Calendar;

/**
 * One still date for the tests that read «today». A test that counts the days of a month, or whether a shift has
 * begun, must not change its answer on the 1st of the month or at midnight: the date is held here instead.
 */
final class TestClock {

    private TestClock() {}

    /** Midday on the 15th of a month of thirty one days: neither a month boundary nor a shift's start. */
    static final long MID_MONTH = local(2026, Calendar.MAY, 15, 12, 0);
    /** The same day before the 08:00 start, for the tests that need a shift still ahead. */
    static final long MID_MONTH_EARLY = local(2026, Calendar.MAY, 15, 6, 0);
    /** Late enough in a month of thirty one days that the first ten days have come. */
    static final long LATE_MONTH = local(2026, Calendar.MAY, 20, 20, 0);

    static long local(int year, int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.set(year, month, day, hour, minute, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** A date written the way a person writes it, month from one. */
    static long on(int year, int month1, int day, int hour) {
        return local(year, month1 - 1, day, hour, 0);
    }

    static void pin(long instant) { PeriodAgg.NOW = instant; }

    static void real() { PeriodAgg.NOW = 0; }
}
