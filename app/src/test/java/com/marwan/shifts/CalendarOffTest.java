package com.marwan.shifts;

import android.view.View;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * One state, one word. A rest day used to read «راحة» when it was a recorded Off and Off when the day was empty, on
 * the same month, on the same screen. Both are the same state - the day is not worked - so both read Off, which is
 * the decision from Dec 9: Off stays Off in both languages.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CalendarOffTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity app(String lang) {
        MainActivity a = ShotTest.open(lang, MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        // a recorded rest on the thirteenth, and a real shift two days later, so the month has both states on it
        Calendar off = (Calendar) a.periodStart().clone();
        off.add(Calendar.DAY_OF_MONTH, 12);
        a.db().putRaw("d_" + MainActivity.key(off), ShiftStore.encode(Arrays.asList(new int[][]{{3, 0, 0, 0}})));
        Calendar work = (Calendar) a.periodStart().clone();
        work.add(Calendar.DAY_OF_MONTH, 14);
        a.db().putRaw("d_" + MainActivity.key(work), ShiftStore.encode(Arrays.asList(new int[][]{{1, 0, 0, 0}})));
        a.tab = MainActivity.TAB_CAL;
        a.render();
        return a;
    }

    @Test public void aRecordedOffDayReadsOff() {
        MainActivity a = app("ar");
        List<String> t = LeaveCycleTest.texts(a.getWindow().getDecorView());
        assertFalse("«راحة» is gone from the calendar: " + t, t.contains("راحة"));
        assertTrue("and the rest day reads Off", t.contains("Off"));
    }

    /** The picture of that month, for the eye: the recorded rest and the empty days now read the same. */
    @Test public void theMonthWithARecordedOff() throws Exception {
        MainActivity a = app("ar");
        ThemeShotsTest.shot(a, "calendar-off-ar");
        View v = a.getWindow().getDecorView();
        assertTrue("a calendar was drawn", v != null);
    }
}
