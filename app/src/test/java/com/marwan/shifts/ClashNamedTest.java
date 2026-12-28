package com.marwan.shifts;

import android.app.AlertDialog;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The day's warnings say who and how long. A clash used to be a sign on a day number and the word «تعارض» in the
 * sheet; two shifts at two hospitals with no time to travel between them were not a warning at all. The threshold is
 * his own, 45 minutes unless he sets another.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ClashNamedTest {

    private MainActivity a;
    private String k;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        k = a.key((Calendar) a.periodStart().clone());
        a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
        a.saveShifts(k, new ArrayList<int[]>());
    }

    private void shift(int kind, int hid) {
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, hid);
        a.saveShifts(k, l);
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

    @Test public void anOverlapNamesBothHospitalsAndTheHours() {
        shift(2, 0);   // X, 08:00 to 08:00 the next morning, at صيدناوي
        shift(5, 1);   // A, 08:00 to 14:00, at الجوي
        List<DataLayer.Clash> cl = a.clashesOn(k);
        assertEquals("one warning", 1, cl.size());
        assertTrue("it is an overlap", cl.get(0).overlaps());
        assertEquals("six hours shared", 360, cl.get(0).overlap);
        String line = a.ex.clashLine(cl.get(0));
        assertTrue("names the first hospital: " + line, line.contains("صيدناوي"));
        assertTrue("names the second: " + line, line.contains("الجوي"));
        assertTrue("and says how long: " + line, line.contains("٦ ساعات"));
    }

    @Test public void twoHospitalsWithNoTimeBetweenThemAreAWarning() {
        shift(5, 0);   // A at صيدناوي, 08:00 to 14:00
        shift(6, 1);   // B at الجوي, 14:00 to 20:00: no gap at all
        assertTrue("the day is flagged", a.clashOn(k));
        List<DataLayer.Clash> cl = a.clashesOn(k);
        assertEquals("one warning", 1, cl.size());
        assertFalse("not an overlap", cl.get(0).overlaps());
        assertEquals("no minutes between them", 0, cl.get(0).gap);
        String line = a.ex.clashLine(cl.get(0));
        assertTrue("names both: " + line, line.contains("صيدناوي") && line.contains("الجوي"));
    }

    @Test public void theThresholdIsHisAndZeroTurnsItOff() {
        shift(5, 0);
        shift(6, 1);
        assertTrue("on by default", a.clashOn(k));
        a.setTravelGap(0);
        assertFalse("a threshold of zero means he does not want the warning", a.clashOn(k));
        assertEquals("and it is stored", 0, a.sp.getInt("travelgap", 45));
        a.setTravelGap(45);
        assertTrue("back on", a.clashOn(k));
    }

    @Test public void theSameHospitalIsNotATravelWarning() {
        shift(5, 0);   // A at صيدناوي
        shift(6, 0);   // B at the same hospital: he walks down the corridor
        assertFalse("one hospital is not a journey", a.clashOn(k));
    }

    /**
     * A second track is the same building: two shifts in one hospital's two tracks are not a journey between hospitals,
     * and the warning read the track's own record id as a different place.
     */
    @Test public void twoTracksOfOneHospitalAreNotATravelWarning() {
        int t = a.addTrack(0);
        assertTrue("the track exists", t > 0);
        a.hidsC = null;
        shift(5, 0);   // A at the hospital itself
        shift(6, t);   // B at its second track
        assertFalse("one building is not a journey", a.clashOn(k));
    }

    @Test public void theDaySheetSaysWhoAndHowLong() {
        shift(2, 0);
        shift(5, 1);
        a.dayDialog((Calendar) a.periodStart().clone());
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the day sheet opened", dlg);
        List<String> t = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), t);
        String want = a.ex.clashLine(a.clashesOn(k).get(0));
        assertTrue("the sheet carries the named warning: " + t, t.toString().contains(want));
    }
}
