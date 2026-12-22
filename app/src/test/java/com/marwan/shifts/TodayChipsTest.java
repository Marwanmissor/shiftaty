package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The answers belong to a shift that has begun. Before its start the block shows the time and the hospital and
 * nothing to tap; after it ends they stay a while, so a late mark is still possible.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class TodayChipsTest {

    private MainActivity a;
    private TodayScreen t;

    @Before public void fresh() {
        RosterDb.reset();
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        t = new TodayScreen(a);
    }

    private int[] paint(Calendar day, int kind) {
        String k = a.key(day);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, 0);
        a.saveShifts(k, l);
        for (int[] x : a.shiftsOn(k)) if (x[0] == kind) return x;
        return null;
    }

    @Test public void aShiftThatHasNotStartedHasNothingToAnswer() {
        Calendar tm = (Calendar) a.today().clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        assertFalse("tomorrow's shift is not open to answers", t.open(paint(tm, 1), tm));
    }

    /** The day a started shift belongs to, set by started(). */
    private Calendar startedDay;

    /**
     * A shift that has actually begun at the hour this test runs. A day shift is open from eight in the morning, and
     * before that the night that began at eight the evening before is the one that has started - which is why the
     * fixture reads the clock instead of assuming the working day.
     */
    private int[] started() {
        Calendar now = Calendar.getInstance();
        int m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        if (m >= ShiftStore.START_MIN[0] && m < ShiftStore.END_MIN[0]) { startedDay = a.today(); return paint(a.today(), 0); }
        if (m >= ShiftStore.START_MIN[1]) { startedDay = a.today(); return paint(a.today(), 1); }
        Calendar y = (Calendar) a.today().clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        startedDay = y;
        return paint(y, 1);
    }

    @Test public void aShiftThatHasStartedIsOpenToAnswers() {
        int[] s = started();
        assertTrue("a shift that has begun is open", t.open(s, startedDay));
    }

    @Test public void theCaptionAndTheChipsAgree() {
        // a shift that has started: the caption says when it ends, and the answers are there
        int[] today = started();
        assertTrue("started: answers open", t.open(today, startedDay));
        String cap = t.countdown(today, startedDay);
        assertTrue("started: the caption says the shift is running, and when it ends: " + cap,
                cap.startsWith(Loc.s(R.string.tod_running) + " \u00b7 " + Loc.s(R.string.tod_ends_at)));
        // tomorrow's: the caption says when it starts, and there is nothing to tap
        Calendar tm = (Calendar) a.today().clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        int[] nx = paint(tm, 1);
        assertFalse("not started: nothing to tap", t.open(nx, tm));
        String nc = t.countdown(nx, tm);
        assertTrue("not started: the caption says when it starts: " + nc,
                nc.startsWith(Loc.s(R.string.tod_starts_at)));
    }

    @Test public void aShiftLongPastIsClosedAgain() {
        // two days back, not one: yesterday's day shift ends at eight in the evening and its window stays open
        // until two in the morning, so "long past" was only true from two o'clock onward and the test failed
        // between midnight and then
        Calendar y = (Calendar) a.today().clone();
        y.add(Calendar.DAY_OF_MONTH, -2);
        assertFalse("a day shift two days ago is long past its window", t.open(paint(y, 0), y));
    }
}
