package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/** The delete confirmation as he reads it, so the wording can be shown rather than described. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterDeleteShotTest {

    @Test public void theConfirmation() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        java.util.List<Integer> hs = a.allHids();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        if (!hs.isEmpty()) e.putString("hrs" + hs.get(0), "1,2");
        if (hs.size() > 1) e.putString("hrs" + hs.get(1), "1,3");
        e.commit();
        // one shift inside roster 2, so the count line is real and not a zero
        String k = a.key(a.today());
        java.util.List<int[]> l = new java.util.ArrayList<>(a.shiftsOn(k));
        a.putShift(k, l, 1, 1);
        a.saveShifts(k, l);
        a.confirmDeleteRoster(2);
        DlgShotsTest.shotDialog((android.app.AlertDialog) ShadowDialog.getLatestDialog(), "roster-delete-ar");
    }

    /** The second confirmation: four hospitals in the other roster, so these two go with it. */
    @Test public void theSecondConfirmation() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        android.content.SharedPreferences.Editor e = a.sp.edit();
        e.putString("hids", "0,1,2,3,4,5");
        for (int h = 0; h <= 3; h++) e.putString("hrs" + h, "1");
        e.putString("hrs4", "2");
        e.putString("hrs5", "2");
        e.commit();
        a.hidsC = null;
        a.confirmDeleteRoster(2);
        DlgShotsTest.shotDialog((android.app.AlertDialog) ShadowDialog.getLatestDialog(), "roster-delete-second-ar");
    }
}
