package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import static org.junit.Assert.*;

/**
 * The comparison card on a cycle that carries leave and no shifts. A plain leave day raises the period's shift
 * tally - it counts one shift of the target it covers - so the card used to count that cycle as a cycle with shifts,
 * print the caption over no hospital at all, and let the empty cycle pull the average down.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeaveCycleTest {

    static MainActivity app() {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htu_1", 12).commit();
        return a;
    }

    /**
     * The first day of a period far from the one the other tests write in. The roster database is one file for the
     * whole run, so a test that seeds the period on screen seeds it for every later test too; a period of its own
     * keeps each one reading only what it wrote.
     */
    static Calendar period(MainActivity a, int offset) {
        a.periodOffset = offset;
        return PeriodCalc.start(a.today(), a.startDay(), offset);
    }

    static void leave(MainActivity a, Calendar day) {
        a.db().putRaw("d_" + MainActivity.key(day),
                ShiftStore.encode(Arrays.asList(new int[][]{{3, 0, ShiftStore.ST_LEAVE, 0}})));
    }

    static void worked(MainActivity a, Calendar day) {
        a.db().putRaw("d_" + MainActivity.key(day),
                ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
    }

    static List<String> texts(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(texts(((ViewGroup) v).getChildAt(i)));
        return out;
    }

    /** A period of leave only: the card still speaks, and it does not head an average over a figure it cannot show. */
    @Test public void aLeaveOnlyCycleShowsLeaveWithoutAnAverageCaption() {
        MainActivity a = app();
        Calendar d = period(a, 100);
        for (int i = 0; i < 3; i++) { leave(a, d); d.add(Calendar.DAY_OF_MONTH, 1); }
        View card = new Extras(a).compareCard();
        assertNotNull("a period holding three leave days is not an empty card", card);
        List<String> t = texts(card);
        assertFalse("no caption over an empty figure", t.contains(Loc.s(R.string.s302)));
        assertFalse("and no average of nothing", t.contains(Loc.s(R.string.s304)));
        boolean leaveRow = false;
        for (String s : t) if (s.contains(Loc.s(R.string.cmp_leave))) leaveRow = true;
        assertTrue("the leave count is the one thing this cycle has to say", leaveRow);
    }

    /** A cycle with nothing on it at all still shows nothing, as before. */
    @Test public void anEmptyCycleShowsNoCard() {
        MainActivity a = app();
        period(a, 300);
        assertNull(new Extras(a).compareCard());
    }

    /** A leave-only cycle before this one does not turn this cycle's count into an average of two. */
    @Test public void aLeaveOnlyCycleBeforeThisOneIsNotCountedInTheAverage() {
        MainActivity a = app();
        Calendar cur = period(a, 200);
        worked(a, cur);
        leave(a, period(a, 199));
        a.periodOffset = 200;
        View card = new Extras(a).compareCard();
        assertNotNull(card);
        List<String> t = texts(card);
        assertTrue("one cycle with a shift is still one cycle", t.contains(Loc.s(R.string.s302)));
        assertFalse("so there is no two-cycle average to name", t.contains(Loc.s(R.string.s304)));
    }

    /** A night and the 24 hour shift end on the next day's clock; a day, an A and a B do not. */
    @Test public void onlyTheShiftsThatRunPastMidnightAreMarked() {
        assertTrue(TodayScreen.crossesMidnight(1));   // night 20:00 - 08:00
        assertTrue(TodayScreen.crossesMidnight(2));   // X 08:00 - 08:00, twenty four hours
        assertTrue(TodayScreen.crossesMidnight(8));   // AC 08:00 - 08:00 next day
        assertFalse(TodayScreen.crossesMidnight(0));  // D 08:00 - 20:00
        assertFalse(TodayScreen.crossesMidnight(5));  // A 08:00 - 14:00
        assertFalse(TodayScreen.crossesMidnight(6));  // B 14:00 - 20:00
    }

    /** And the row itself carries the plus-one, on the same line as the times. */
    @Test public void theDayRowMarksAShiftThatEndsTomorrow() {
        MainActivity a = app();
        TodayScreen ts = new TodayScreen(a);
        // the marker is in the reader's own numerals: a Latin 1 in an Arabic line was the breach he named
        String plus = "+" + MainActivity.ar(1);
        assertTrue("an X back to its own start is marked", texts(ts.clockRow(new int[]{2, 0, 0, 0})).contains(plus));
        assertFalse("a day shift is not", texts(ts.clockRow(new int[]{0, 0, 0, 0})).contains(plus));
    }
}
