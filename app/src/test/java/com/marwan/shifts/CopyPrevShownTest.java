package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * «انسخ روستر الشهر اللي فات» must open its sheet. On 25 December he tapped it on the current month and again on
 * January copying December, and nothing happened either time: the sheet was built and the dialog was handed back to
 * a caller that dropped it, so it was never shown.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CopyPrevShownTest {

    static MainActivity app(boolean lastMonthHasShifts) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        if (lastMonthHasShifts) {
            // the last week of last month, so every weekday has a shift: the copy only offers days of this period
            // that are still ahead, and one seeded day is a weekday that may already have gone by today
            Calendar d = PeriodCalc.end(PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1));
            for (int i = 0; i < 7; i++) {
                a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
                d.add(Calendar.DAY_OF_MONTH, -1);
            }
        }
        return a;
    }

    static List<AlertDialog> shown() {
        List<AlertDialog> out = new ArrayList<>();
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) out.add((AlertDialog) d);
        return out;
    }

    @Test public void theCopySheetIsShownWhenLastMonthHasARoster() {
        MainActivity a = app(true);
        int before = shown().size();
        new CopyPrev(a).show();
        assertTrue("the sheet is on screen, not built and dropped: " + (shown().size() - before),
                shown().size() > before);
        assertNotNull("and it is the copy sheet", shown().get(shown().size() - 1));
    }

    @Test public void nothingToCopySaysSoInsteadOfOpeningAnEmptySheet() {
        MainActivity a = app(false);
        int before = shown().size();
        new CopyPrev(a).show();
        assertTrue("no sheet when there is nothing to copy: " + (shown().size() - before),
                shown().size() == before);
    }
}
