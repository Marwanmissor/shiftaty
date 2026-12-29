package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Clearing the month's wishes takes the notes written on them with it, and can be undone in one tap.
 *
 * The wishes were deleted and their notes were not, so a note he wrote for one shift stayed on the day and the next
 * wish written there wore it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WishesClearTest {

    @Test public void clearingTakesTheNotesAndUndoBringsBothBack() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, 2);
        String k = a.key(d);
        a.db().putRaw("r_" + k, ShiftStore.encode(new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1}))));
        a.db().setNote("r", k, 0, 0, "ملاحظة على الرغبة");

        CalendarScreen cs = new CalendarScreen(a);
        int n = cs.clearWishesNow();
        assertEquals("one day held a wish", 1, n);
        assertEquals("the wish is gone", 0, a.shiftsOnL("r_", k).size());
        String gone = a.db().getNote("r", k, 0, 0);
        assertTrue("and so is the note written on it", gone == null || gone.isEmpty());

        cs.lastUndo.run();
        assertEquals("undo brings the wish back", 1, a.shiftsOnL("r_", k).size());
        assertEquals("with its note", "ملاحظة على الرغبة", a.db().getNote("r", k, 0, 0));
    }
}
