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
        a.quickEntry(d);
        // the code is written by the tap itself, so the day the repeat starts from is there before the list opens
        QuickEntryTest.click(QuickEntryTest.last().getWindow().getDecorView(), MainActivity.KIND_NAME[1]);
        assertEquals("the day he repeated from holds the shift he set", 1, a.shiftsOn(k).size());
        assertEquals("the kind he chose", 1, a.shiftsOn(k).get(0)[0]);
        assertEquals("at the hospital he chose", 0, a.shiftsOn(k).get(0)[1]);
    }

    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }

    /**
     * The sheet lists the days still open. A day already locked was offered too, so a repeat could be written into a
     * day the app refuses to edit anywhere else.
     */
    @Test public void theRepeatSheetSkipsDaysThatAreAlreadyLocked() {
        TestClock.pin(TestClock.MID_MONTH);
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        Calendar from = (Calendar) a.periodStart().clone();
        int want = 0;
        Calendar c = (Calendar) from.clone(), end = (Calendar) a.periodEnd().clone();
        while (!c.after(end)) {
            if (!a.key(c).equals(a.key(from)) && !a.ex.locked(c)) want++;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        assertTrue("the period has days still open", want > 0);
        a.repeatDialog(from, a.key(from), 1, 0);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        int rows = 0;
        for (android.app.Dialog d : org.robolectric.shadows.ShadowDialog.getShownDialogs())
            if (d instanceof android.app.AlertDialog) rows = rows(d.getWindow().getDecorView());
        assertEquals("only the days that are still open", want, rows);
    }

    private static int rows(android.view.View v) {
        int n = 0;
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && (t.toString().startsWith("\u25CB ") || t.toString().startsWith("\u25CF "))) n++;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += rows(g.getChildAt(i));
        }
        return n;
    }
}
