package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * The calendar's day cell says what clashes, and the two loads that write the shift tables are synchronized
 * (the beta4 work order, item 8).
 *
 * The cell built a description for its clash and then wrote the day's own description over it, so a day that clashed
 * said nothing about it to a screen reader.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class TouchAndDescriptionTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hk0", 0)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hk1", 1)
                .putInt("travelgap", 45).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void aClashingDaySaysSoInItsOneDescription() {
        MainActivity a = open();
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.putShift(k, l, 1, 1);
        a.saveShifts(k, l);
        List<DataLayer.Clash> cs = a.clashesOn(k);
        assertTrue("the day has a clash", !cs.isEmpty());
        a.tab = MainActivity.TAB_CAL;
        a.render();
        View cell = a.cellViews.get(k);
        assertNotNull("the day has its cell", cell);
        CharSequence cd = cell.getContentDescription();
        assertNotNull("and a description", cd);
        String line = a.ex.clashLine(cs.get(0));
        assertTrue("the description carries the clash line: " + cd, cd.toString().contains(line));
        assertTrue("and still names the day", cd.toString().contains(MainActivity.ar(today.get(Calendar.DAY_OF_MONTH))));
    }

    @Test public void theShiftTablesAreWrittenUnderALock() throws Exception {
        for (String m : new String[]{"load", "syncStore"}) {
            Method found = null;
            for (Method x : ShiftTimes.class.getDeclaredMethods()) if (x.getName().equals(m)) found = x;
            assertNotNull("ShiftTimes." + m + " exists", found);
            assertTrue("ShiftTimes." + m + " is synchronized", Modifier.isSynchronized(found.getModifiers()));
        }
    }
}
