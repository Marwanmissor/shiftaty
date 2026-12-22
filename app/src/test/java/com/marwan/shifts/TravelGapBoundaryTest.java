package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The direction of the travel warning, at the boundary: it warns when the gap is LESS than the travel time he set,
 * and stays quiet at the setting and above it. A warning that fires when he has plenty of time is worse than no
 * warning at all. And a pair at one hospital can never be a travel warning, so it must never print.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TravelGapBoundaryTest {

    /** A night at hospital 0 today, and a day at hospital 1 tomorrow starting at {@code startMin}. */
    private MainActivity withGap(int startMin, int travelGap) {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12)
                .putString("h1", "الجوي").putInt("htu_1", 12)
                .putInt("travelgap", travelGap)
                .putInt("st_0", startMin).commit();
        a.hidsC = null;
        MainActivity.applyTimes(a.sp);
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);          // night at hospital 0
        a.saveShifts(k, l);
        Calendar tom = (Calendar) today.clone();
        tom.add(Calendar.DAY_OF_MONTH, 1);
        String k2 = a.key(tom);
        List<int[]> l2 = a.shiftsOn(k2);
        a.putShift(k2, l2, 0, 1);        // day at hospital 1
        a.saveShifts(k2, l2);
        return a;
    }

    private boolean warns(MainActivity a) {
        Calendar tom = (Calendar) a.today().clone();
        tom.add(Calendar.DAY_OF_MONTH, 1);
        for (DataLayer.Clash c : a.clashesOn(a.key(tom))) if (!c.overlaps()) return true;
        return false;
    }

    private String line(MainActivity a) {
        Calendar tom = (Calendar) a.today().clone();
        tom.add(Calendar.DAY_OF_MONTH, 1);
        for (DataLayer.Clash c : a.clashesOn(a.key(tom))) if (!c.overlaps()) return a.ex.clashLine(c);
        throw new AssertionError("no warning");
    }

    @Test public void zeroMinutesIsSaidAsNoTimeAtAll() {
        // the night ends at 08:00 and the day starts at 08:00
        String l = line(withGap(8 * 60, 40));
        org.junit.Assert.assertTrue("no «٠ دقيقة»: " + l, !l.contains("٠ دقيقة"));
        org.junit.Assert.assertTrue("it says there is no time between them: " + l, l.contains("مفيش وقت"));
    }

    @Test public void oneMinuteIsSaidAsOneMinute() {
        String l = line(withGap(8 * 60 + 1, 40));
        org.junit.Assert.assertTrue("a minute is named: " + l, l.contains("دقيقة") && !l.contains("مفيش وقت"));
    }

    @Test public void aMiddleNumberIsSaidAsThatNumber() {
        String l = line(withGap(8 * 60 + 20, 40));
        org.junit.Assert.assertTrue("twenty is named: " + l, l.contains("٢٠") && !l.contains("مفيش وقت"));
    }

    @Test public void underTheTravelTimeItWarns() {
        // the night ends at 08:00, so a day starting 08:39 leaves 39 minutes against a setting of 40
        assertTrue("39 minutes is under 40, so it warns", warns(withGap(8 * 60 + 39, 40)));
    }

    @Test public void exactlyTheTravelTimeDoesNotWarn() {
        assertFalse("40 against 40 is enough time", warns(withGap(8 * 60 + 40, 40)));
    }

    @Test public void aboveTheTravelTimeDoesNotWarn() {
        assertFalse("41 against 40 is enough time", warns(withGap(8 * 60 + 41, 40)));
    }

    @Test public void twoShiftsAtOneHospitalAreNeverATravelWarning() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12)
                .putInt("travelgap", 240).commit();
        a.hidsC = null;
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.saveShifts(k, l);
        Calendar tom = (Calendar) today.clone();
        tom.add(Calendar.DAY_OF_MONTH, 1);
        String k2 = a.key(tom);
        List<int[]> l2 = a.shiftsOn(k2);
        a.putShift(k2, l2, 0, 0);
        a.saveShifts(k2, l2);
        for (DataLayer.Clash c : a.clashesOn(k2)) assertTrue("a pair at one hospital is never a gap warning", c.overlaps());
    }
}
