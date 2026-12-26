package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * A track's shifts are on the track's line only (reviewer H1).
 *
 * Each hospital's line still added its track's counts after the track got a line of its own, so the two lines counted
 * the same shifts twice: month 10 printed 22 shifts where the roster holds 16. His decision of 23 Dec is that a track
 * counts apart, so the hospital answers for the hospital and the track for itself.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class KindsLineTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.After public void realClockAgain() { TestClock.real(); }
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }


    static MainActivity twoRecords() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        // hospital 0 with a second track 1
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى أ")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("hp1", 0).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        // three day shifts on the hospital, two nights on the track
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 3; i++) {
            a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        for (int i = 0; i < 2; i++) {
            a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{1, 1, 0, -1})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        return a;
    }

    @Test public void theHospitalDoesNotAnswerForItsTrack() {
        MainActivity a = twoRecords();
        assertTrue("the fixture really has a track under the hospital", a.tracksOf(0).contains(1));
        Extras.St s = a.ex.stats();
        String hospital = a.ex.kindsLine(s, 0), track = a.ex.kindsLine(s, 1);
        assertTrue("the hospital's own three day shifts are on its line: " + hospital, hospital.contains(MainActivity.KIND_NAME[0]));
        assertFalse("and its track's nights are not: " + hospital, hospital.contains(MainActivity.KIND_NAME[1]));
        assertTrue("the track answers for its own nights: " + track, track.contains(MainActivity.KIND_NAME[1]));
        assertFalse("and not for the hospital's days: " + track, track.contains(MainActivity.KIND_NAME[0]));
    }

    @Test public void theLinesAddUpToTheRoster() {
        MainActivity a = twoRecords();
        Extras.St s = a.ex.stats();
        int sum = 0;
        for (int h : a.records()) for (int i = 0; i < 10; i++) sum += s.kc[h][i];
        assertEquals("every shift is counted once across the records", 5, sum);
        assertEquals("and the period holds the same number", 5, s.shifts);
    }
}
