package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;

/**
 * Copy last month offers the second track (reviewer M5).
 *
 * The chooser walked the hospitals alone, so a track that held last month's shifts was never offered and its days
 * could not be copied at all. It walks every record now, and each pill carries the name the app prints for that
 * record, the track after its hospital.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CopyPrevTrackTest {

    @Before public void fresh() { RosterDb.reset(); }

    /** A hospital with a second track under it. */
    private static MainActivity withTrack() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1").putString("h0", "مستشفى النور").putString("h1", "مستشفى النور")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("hp1", 0).putString("tn1", "تاني").commit();
        a.hidsC = null;
        return a;
    }

    /**
     * The fourth day of today's weekday in the previous period. Today's weekday and not Tuesday by name: on the last
     * days of a month the current period has no Tuesday left to come, so the set the copy should fill is empty and the
     * fixture proves nothing.
     */
    private static Calendar fourthWeekday(MainActivity a) {
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1), pe = PeriodCalc.end(ps);
        Calendar c = (Calendar) ps.clone();
        int seen = 0;
        while (!c.after(pe)) {
            if (c.get(Calendar.DAY_OF_WEEK) == wd && ++seen == 4) return (Calendar) c.clone();
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return null;
    }

    @Test public void aTrackThatHeldLastMonthsShiftsIsOfferedAndItsDaysCopy() {
        MainActivity a = withTrack();
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        assertEquals("the fixture really has a track", 1, a.trackOf(0));
        Calendar src = fourthWeekday(a);
        assertTrue("the month before has four of today's weekday", src != null);
        // last month's night was filed under the track, not under the hospital
        a.db().putRaw("d_" + MainActivity.key(src),
                ShiftStore.encode(Arrays.asList(new int[][]{{1, 1, 0, 0}})));

        assertEquals("the track is offered, and the hospital that held nothing is not",
                Arrays.asList(1), new CopyPrev(a).hospitalsInPrev());
        assertFalse("the track has something to copy", new CopyPrev(a).pairs(null).isEmpty());
        List<CopyPrev.Pair> mine = new CopyPrev(a).pairs(new HashSet<>(Arrays.asList(1)));
        assertFalse("and its own days come with it", mine.isEmpty());
        for (CopyPrev.Pair p : mine) {
            assertEquals("every copied shift stays on the track", 1, p.shifts.get(0)[1]);
            assertEquals("and lands on the same weekday", wd, p.dst.get(Calendar.DAY_OF_WEEK));
        }
    }

    @Test public void theTrackIsNamedAfterItsHospitalSoThePillsAreNotOneNameTwice() {
        MainActivity a = withTrack();
        assertFalse("the track reads as its own record: " + a.hospName(1), a.hospName(1).equals(a.hospName(0)));
        assertTrue("with its own name after the hospital: " + a.hospName(1), a.hospName(1).contains("تاني"));
    }
}
