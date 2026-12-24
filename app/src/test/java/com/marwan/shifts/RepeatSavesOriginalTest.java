package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * Repeating a shift keeps the day it repeats from (the third review, item 3).
 *
 * The quick sheet's «كرّرها على أيام تانية» dismissed the sheet and opened the day list without ever writing the day
 * he had just set: he picked a shift, asked to repeat it, and the day he started from stayed empty.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RepeatSavesOriginalTest {

    @Test public void theOriginalDayIsWrittenBeforeTheListOpens() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        assertTrue("the day starts empty", a.shiftsOn(k).isEmpty());
        a.saveOriginalDay(k, 1, 0);
        assertEquals("the day he repeated from holds the shift he set", 1, a.shiftsOn(k).size());
        assertEquals("the kind he chose", 1, a.shiftsOn(k).get(0)[0]);
        assertEquals("at the hospital he chose", 0, a.shiftsOn(k).get(0)[1]);
    }
}
