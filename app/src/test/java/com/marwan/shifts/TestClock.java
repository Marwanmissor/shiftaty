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

    /**
     * A leak that announces itself. A held date is a static, so a class that pins one and does not clear it freezes
     * the clock for whatever runs next in the same JVM - which is how a shift on «today» came to count as not begun
     * in a class that pins nothing. This fails the test that leaked, by name, instead of the test after it.
     */
    static org.junit.rules.TestRule noLeak() {
        return (base, desc) -> new org.junit.runners.model.Statement() {
            @Override public void evaluate() throws Throwable {
                long before = PeriodAgg.NOW;
                try {
                    base.evaluate();
                } finally {
                    long left = PeriodAgg.NOW;
                    PeriodAgg.NOW = before;
                    if (left != 0 && left != before)
                        throw new AssertionError(desc.getMethodName() + " ended with the clock still pinned at "
                                + left + "; clear it in @After or with a try/finally");
                }
            }
        };
    }

    /** For a class that pins nothing: if the clock arrives held, say so here rather than fail an hour later. */
    static void assertRealClock() {
        if (PeriodAgg.NOW != 0)
            throw new AssertionError("this test needs the real clock but arrived with it pinned at " + PeriodAgg.NOW
                    + ": some earlier test left the seam set");
    }
}
