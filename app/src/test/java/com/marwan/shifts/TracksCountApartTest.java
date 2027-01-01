package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Two tracks at one hospital count apart, not together (his decision, 23 Dec).
 *
 * The app folded them: DataLayer.placeTarget added the hospital's target to the target on each of its tracks, and
 * Attendance.of summed the hospital and its tracks into one figure, so a place with ten shifts on the hospital record
 * and six on its track read 16 of 16. Each record now answers for itself - the hospital 10 of 10 and the track 6 of 6.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TracksCountApartTest {
    /**
     * One still date, late enough in the month for the sixteen days this fixture needs behind it: on the 1st of a
     * month whose period starts on the 1st the period has no day behind him at all, so the counts came out 0 and 4.
     * Green on 31 December, red on 1 January, with nothing changed in the app.
     */
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.LATE_MONTH); }
    @org.junit.After public void realClockAgain() { TestClock.real(); }

    @Before public void fresh() { RosterDb.reset(); }

    /** Hospital 0 with a second track, ten day shifts on the hospital record and six on the track. */
    private MainActivity twoTracks() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putInt("htu_0", 12).commit();
        int t = a.addTrack(0);
        assertTrue("the fixture needs a track", t > 0);
        a.sp.edit().putInt("htu_" + t, 12).commit();
        a.hidsC = null;
        a.setTarget(0, TargetCount.of(10, 1));
        a.setTarget(t, TargetCount.of(6, 1));
        Calendar c = (Calendar) a.periodStart().clone();
        int i = 0;
        while (!c.after(a.periodEnd())) {
            List<int[]> l = new ArrayList<int[]>();
            // a day already behind him, so the shift has begun and the figure is attendance, not a plan
            if (c.before(a.today())) {
                if (i < 10) l.add(new int[]{0, 0});
                else if (i < 16) l.add(new int[]{0, t});
            }
            a.saveShifts(a.key(c), l);
            c.add(Calendar.DAY_OF_MONTH, 1);
            i++;
        }
        return a;
    }

    private static PeriodAgg period(MainActivity a) {
        return PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
    }

    @Test public void theHospitalsOwnRecordAnswersForItself() {
        MainActivity a = twoTracks();
        Attendance at = Attendance.of(a, period(a), 0);
        assertEquals("the hospital's own shifts only", 10.0, at.roster, 0.0001);
        assertEquals("and its own target", 10.0, at.target.value(), 0.0001);
    }

    @Test public void theTrackAnswersForItself() {
        MainActivity a = twoTracks();
        int t = a.tracksOf(0).get(0);
        Attendance at = Attendance.of(a, period(a), t);
        assertEquals("the track's own shifts", 6.0, at.roster, 0.0001);
        assertEquals("and its own target", 6.0, at.target.value(), 0.0001);
    }

    @Test public void noPlaceTargetAddsTheTwoTogether() {
        MainActivity a = twoTracks();
        assertEquals("a record's target is its own, never the sum", 10.0, a.placeTarget(0).value(), 0.0001);
    }
}
