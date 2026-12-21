package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * DeepSeek's finding 3. A day cursor at midnight repeats or skips a day on the night the clocks go back, so every
 * walk over the roster is done at noon. The story's week and the key parser were the two that still started at
 * midnight: they now start at noon, and a week is seven different days even across the change.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DstCursorTest {

    @Test public void theWeeksCursorIsNoonNotMidnight() {
        MainActivity a = AbsentPayTest.app();
        assertEquals("the week starts at noon", 12, new Extras(a).weekStart(0).get(Calendar.HOUR_OF_DAY));
        assertEquals("and so does a parsed key", 12, new Extras(a).parseKey("2026-10-29").get(Calendar.HOUR_OF_DAY));
    }

    /** Cairo's clocks go back at the end of the last Thursday of October: that week must still be seven days. */
    @Test public void theWeekOfTheChangeIsSevenDifferentDays() {
        MainActivity a = AbsentPayTest.app();
        Calendar c = DataLayer.dayCursor(a.today());
        c.set(2026, Calendar.OCTOBER, 26, 12, 0, 0);
        Set<String> keys = new LinkedHashSet<>();
        for (int i = 0; i < 7; i++) {
            keys.add(MainActivity.key(c));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        assertEquals("seven days, seven keys", 7, keys.size());
        assertTrue("the change itself is one of them", keys.contains("2026-10-29"));
    }
}
