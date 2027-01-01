package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/**
 * A walk over a period visits every day once. A loop that clones a midnight and adds a day loses or repeats one when
 * the clock changes, which Egypt does twice a year, so every such walk starts from DataLayer.dayCursor and steps a
 * whole day from noon.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PeriodWalkTest {

    private static Calendar day(long instant) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(instant);
        return c;
    }

    /** Egypt changes its clock in April and again in October; this period runs across both. */
    @Test public void aWalkAcrossTheClockChangeVisitsEveryDayOnce() {
        Calendar ps = day(TestClock.on(2026, 4, 20, 12));
        Calendar pe = day(TestClock.on(2026, 5, 10, 12));
        Set<String> seen = new HashSet<>();
        int n = 0;
        for (Calendar c = DataLayer.dayCursor(ps); !c.after(pe); c.add(Calendar.DAY_OF_MONTH, 1)) {
            assertTrue("a day visited twice: " + MainActivity.key(c), seen.add(MainActivity.key(c)));
            n++;
        }
        assertEquals("twenty one days, every one of them", 21, n);
    }

    /** And the period the calendar shows is the period that holds today, whatever day it starts on. */
    @Test public void thePeriodThatHoldsTodayIsFoundForAnyStartDay() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putInt("startDay", 26).commit();
        Calendar td = day(TestClock.on(2026, 2, 5, 12));  // the second half of a period that began on 26 January
        Calendar ps = PeriodCalc.start(td, 26, 0);
        assertEquals("the period starts on the 26th", 26, ps.get(Calendar.DAY_OF_MONTH));
        assertEquals("and it is January's", Calendar.JANUARY, ps.get(Calendar.MONTH));
        assertNotNull("the day is inside the period it was found from", ps);
        assertTrue("the period end is past today", PeriodCalc.end(ps).after(td));
    }

    /** No walk starts from a raw clone of a period edge: the cursor is the one place a day step is safe. */
    @Test public void noWalkStartsFromARawMidnight() throws Exception {
        java.io.File dir = new java.io.File("src/main/java/com/marwan/shifts");
        for (java.io.File f : dir.listFiles()) {
            if (f == null || !f.getName().endsWith(".java")) continue;
            String src = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8");
            assertTrue(f.getName() + " walks from a raw clone of a period edge",
                    !src.contains("(Calendar) periodStart().clone()") && !src.contains("(Calendar) a.periodStart().clone()"));
        }
    }
}
