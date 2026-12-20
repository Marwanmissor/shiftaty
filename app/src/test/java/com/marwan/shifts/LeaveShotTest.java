package com.marwan.shifts;

import android.app.AlertDialog;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.util.Calendar;
import java.util.List;

/**
 * The leave day's two options and the line under them, drawn in the day sheet in both languages.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LeaveShotTest {

    private MainActivity open(String lang) throws Exception {
        RosterDb.reset();
        MainActivity a = PerHospitalShotTest.seeded(lang);
        Fonts.load(a);
        UiKit.RTL = !"en".equals(lang);
        a.setTarget(0, TargetCount.parse("17"));
        Calendar c = (Calendar) a.today().clone();
        String k = a.key(c);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 2, 0);   // an X, taken as leave
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] == 2 && x[1] == 0) l.set(i, new int[]{2, 0, ShiftStore.ST_LEAVE, -1, ShiftStore.LEAVE_DEDUCTED});
        }
        a.saveShifts(k, l);
        a.hidsC = null;
        a.render();
        a.dayDialog(c);
        org.robolectric.shadows.ShadowDialog.getShownDialogs();
        return a;
    }

    @Test public void arabic() throws Exception {
        open("ar");
        java.util.List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        DlgShotsTest.shotDialog((AlertDialog) all.get(all.size() - 1), "leave-choice-ar");
    }

    @Test public void english() throws Exception {
        open("en");
        java.util.List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        DlgShotsTest.shotDialog((AlertDialog) all.get(all.size() - 1), "leave-choice-en");
    }
}
