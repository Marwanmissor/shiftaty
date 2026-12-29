package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The data check names what is wrong and changes nothing: an orphan shift, a duplicate, a note with no shift. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DataCheckTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private List<String> check() {
        a.dataCheck();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the check opened", dlg);
        List<String> t = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), t);
        return t;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    @Test public void aCleanRosterSaysNothingIsWrong() {
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        String all = String.join(" | ", check());
        assertTrue("nothing wrong: " + all, all.contains(Loc.s(R.string.check_ok)));
        assertTrue("and it says it changes nothing", all.contains(Loc.s(R.string.check_no_fix)));
    }

    @Test public void anOffDayAtAHospitalThatIsGoneIsNotAnOrphan() {
        // an Off day still carries the last hospital he touched, so a hospital that has left the roster leaves Off
        // days pointing at nothing - and Off is not work at a hospital, so it is not an orphan
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 3, 11);
        a.saveShifts(k, l);
        String all = String.join(" | ", check());
        assertTrue("nothing is wrong: " + all, all.contains(Loc.s(R.string.check_ok)));
    }

    @Test public void aShiftAtAHospitalThatIsGoneIsNamed() {
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        a.db().putRaw("d_" + k, "1b" + "0");   // a night at hospital 11, which is not in the roster
        String all = String.join(" | ", check());
        assertTrue("the orphan is named: " + all, all.contains("مش موجود في الروستر"));
    }
}
