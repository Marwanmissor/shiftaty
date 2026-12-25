package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * The hours follow the type. Changing the code in the day sheet used to leave the time where the day's own shift put
 * it, so N, A and BC all showed 20:00 to 08:00 +1 (his recording, item 3). The line under the codes states the span of
 * the chosen type, and the day's own shifts print theirs on their own rows.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DaySheetTypeTimeTest {

    MainActivity a;
    AlertDialog dlg;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        Calendar day = (Calendar) a.today().clone();
        day.add(Calendar.DAY_OF_MONTH, 3);
        a.dayDialog(day);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the day sheet opened", dlg);
    }

    static void texts(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out); }
    }

    List<TextView> sheet() {
        List<TextView> out = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), out);
        return out;
    }

    static boolean has(List<TextView> views, String text) {
        for (TextView t : views) if (text.contentEquals(t.getText())) return true;
        return false;
    }

    /** The chip carrying this code, picked out of the sheet's own views and tapped the way a finger would. */
    void choose(int kind) {
        for (TextView t : sheet()) {
            if (MainActivity.KIND_NAME[kind].contentEquals(t.getText()) && t.isClickable()) {
                t.performClick();
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
                return;
            }
        }
        throw new AssertionError("no chip for " + MainActivity.KIND_NAME[kind]);
    }

    @Test public void changingTheCodeMovesTheTimeWithIt() {
        String pickN = MainActivity.KIND_NAME[1] + " \u00b7 " + DialogLayer.span(1);
        String pickA = MainActivity.KIND_NAME[5] + " \u00b7 " + DialogLayer.span(5);
        String pickBC = MainActivity.KIND_NAME[ShiftTimes.BC] + " \u00b7 " + DialogLayer.span(ShiftTimes.BC);
        choose(1);
        assertTrue("the sheet states the chosen type's span: " + pickN, has(sheet(), pickN));
        choose(5);
        assertTrue("choosing A moves the time to A's own hours: " + pickA, has(sheet(), pickA));
        assertFalse("and the night's line is no longer the chosen one", has(sheet(), pickN));
        choose(ShiftTimes.BC);
        assertTrue("choosing BC moves it again: " + pickBC, has(sheet(), pickBC));
        assertFalse("and A's line is gone with the choice", has(sheet(), pickA));
    }
}
