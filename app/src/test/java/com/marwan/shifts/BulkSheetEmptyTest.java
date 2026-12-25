package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * The bulk sheet with no hospital to pick. On 25 December a recording showed the calendar sitting under a scrim with
 * nothing on it and no way out: the sheet emptied itself for a rebuild, then indexed an empty hospital list, and the
 * exception left the dialog showing an empty box with the scrim still up.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BulkSheetEmptyTest {

    static MainActivity noHospitals() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "").putString("h0", "").putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        return a;
    }

    static List<String> texts(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(texts(g.getChildAt(i)));
        }
        return out;
    }

    static AlertDialog shown() {
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) {
            if (d instanceof AlertDialog) return (AlertDialog) d;
        }
        return null;
    }

    @Test public void theBulkSheetOpensWithNoHospitalAndSaysSomething() {
        MainActivity a = noHospitals();
        a.selected.clear();
        a.selected.add(a.key(a.periodStart()));
        a.bulkDialog();
        AlertDialog d = shown();
        assertNotNull("the sheet is up", d);
        List<String> t = texts(d.getWindow().getDecorView());
        assertTrue("and it has its own words in it, not an empty box: " + t, t.size() >= 2);
        assertTrue("the shift kinds are offered even with no hospital: " + t,
                t.contains(MainActivity.KIND_NAME[0]) || t.contains(MainActivity.KIND_NAME[1]));
    }

    @Test public void theQuickSheetRebuildsIntoItselfWithoutEmptyingTheDialog() {
        MainActivity a = noHospitals();
        java.util.Calendar d = a.today();
        String k = a.key(d);
        a.saveShifts(k, new java.util.ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, 0, -1})));
        final android.widget.LinearLayout box = a.dialogBox();
        final android.app.AlertDialog dlg = a.styled(box);
        a.buildQuick(box, d, k, dlg, new int[]{-1, 0});
        int before = ((ViewGroup) box).getChildCount();
        assertTrue("the quick sheet has content", before > 0);
        a.buildQuick(box, d, k, dlg, new int[]{0, 0});   // the rebuild a tap on a kind does
        assertTrue("and it still has content after the rebuild", ((ViewGroup) box).getChildCount() > 0);
        java.util.List<String> t = texts(box);
        assertTrue("with its own words in it: " + t, t.size() >= 2);
    }

    @Test public void pickingAKindWithNoHospitalRebuildsInsteadOfLeavingAScrim() {
        MainActivity a = noHospitals();
        a.selected.clear();
        a.selected.add(a.key(a.periodStart()));
        a.bulkDialog();
        AlertDialog d = shown();
        assertNotNull(d);
        // the sheet's own rebuild: this is the path that threw and left the empty scrim
        a.buildBulk((android.widget.LinearLayout) ((ViewGroup) d.getWindow().getDecorView()).getChildAt(0), d);
        List<String> t = texts(d.getWindow().getDecorView());
        assertTrue("the rebuilt sheet still has content: " + t, t.size() >= 2);
    }
}
