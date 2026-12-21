package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.os.Looper;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * DeepSeek's finding: a widget row for a day in the next period opened the current month's grid, because the intent
 * handler only walked the period offset backwards. The sheet opened on a day the month behind it did not contain.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NextPeriodTapTest {

    @Test public void aDayInTheNextPeriodOpensThatPeriod() {
        MainActivity a = AbsentPayTest.app();
        Calendar next = (Calendar) a.periodEnd().clone();
        next.add(Calendar.DAY_OF_MONTH, 1);
        Intent i = new Intent(a, MainActivity.class);
        i.putExtra("day", MainActivity.key(next));
        a.openDayFromIntent(i);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("the calendar tab is showing", MainActivity.TAB_CAL, a.tab);
        assertEquals("and it moved to the period that holds the day", 1, a.periodOffset);
        assertTrue("the day is inside the period on screen",
                !next.before(a.periodStart()) && !next.after(a.periodEnd()));
        assertNotNull("the day's sheet is open", Dlg.lastShown());
    }
}
