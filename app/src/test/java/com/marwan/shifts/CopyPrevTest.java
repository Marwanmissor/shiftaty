package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Copying last month onto this one, as he described it in the voice note: matched by weekday, previewed before it is
 * written, and editable in the preview.
 *
 * The point of the weekday match is that the day numbers change: last month's fourth Tuesday is the 24th, this
 * month's is the 22nd, and the night has to land on the 22nd. A day-of-month copy would put it on the 24th, which is
 * the bug this replaces.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CopyPrevTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity app() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    /** The nth (1-based) weekday of a period, which is how the copy thinks about a day. */
    static Calendar nthWeekday(Calendar start, Calendar end, int weekday, int n) {
        Calendar c = (Calendar) start.clone();
        int seen = 0;
        while (!c.after(end)) {
            if (c.get(Calendar.DAY_OF_WEEK) == weekday && ++seen == n) return (Calendar) c.clone();
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return null;
    }

    static void night(MainActivity a, Calendar day) {
        a.db().putRaw("d_" + MainActivity.key(day),
                ShiftStore.encode(Arrays.asList(new int[][]{{1, 0, 0, 0}})));
    }

    /**
     * Every day of a weekday takes that weekday's shift: last month's fourth Tuesday is the 24th, this month's
     * Tuesdays are the 22nd and the 29th, and both take the night. A day-of-month copy would have written the 24th,
     * which is the bug this replaces.
     */
    @Test public void everyDayOfTheWeekdayTakesThatWeekdaysShift() {
        MainActivity a = app();
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        Calendar src = nthWeekday(prevStart, prevEnd, Calendar.TUESDAY, 4);
        assertNotNull("the month before has four Tuesdays", src);
        night(a, src);

        List<CopyPrev.Pair> pairs = new CopyPrev(a).pairs();
        assertTrue("more than one Tuesday is still to come", pairs.size() >= 2);
        for (CopyPrev.Pair p : pairs) {
            assertEquals("a Tuesday lands on a Tuesday", Calendar.TUESDAY, p.dst.get(Calendar.DAY_OF_WEEK));
            assertEquals("carrying the night", 1, p.shifts.get(0)[0]);
            assertTrue("and never on the same day number, which is the whole point",
                    p.dst.get(Calendar.DAY_OF_MONTH) != p.src.get(Calendar.DAY_OF_MONTH));
        }
        assertEquals("every Tuesday still to come", 2, pairs.size());
    }

    /** A day already gone by in the actual roster takes nothing: copying never writes a day that holds attendance. */
    @Test public void aDayAlreadyGoneByTakesNothing() {
        MainActivity a = app();
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        night(a, nthWeekday(prevStart, prevEnd, Calendar.TUESDAY, 1));
        for (CopyPrev.Pair p : new CopyPrev(a).pairs())
            assertFalse("a past day is not offered", p.dst.before(a.today()));
    }

    /**
     * Where last month's Tuesdays were not all the same, the pattern that held on most of them wins, and a tie goes
     * to the latest: two Tuesdays on and two off is a month that ended up off.
     */
    @Test public void aSplitWeekdayFollowsTheLatestPattern() {
        MainActivity a = app();
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        night(a, nthWeekday(prevStart, prevEnd, Calendar.TUESDAY, 1));
        night(a, nthWeekday(prevStart, prevEnd, Calendar.TUESDAY, 2));
        Calendar offDay = nthWeekday(prevStart, prevEnd, Calendar.TUESDAY, 3);
        Calendar offDay2 = nthWeekday(prevStart, prevEnd, Calendar.TUESDAY, 4);
        for (Calendar d : new Calendar[]{offDay, offDay2})
            a.db().putRaw("d_" + MainActivity.key(d),
                    ShiftStore.encode(Arrays.asList(new int[][]{{3, 0, 0, 0}})));
        List<CopyPrev.Pair> pairs = new CopyPrev(a).pairs();
        assertFalse("a tie goes to the later pattern", pairs.isEmpty());
        for (CopyPrev.Pair p : pairs)
            assertEquals("Off, the way the month ended", 3, p.shifts.get(0)[0]);
    }

    /** With nothing to copy the preview does not open at all: it says so instead of showing an empty month. */
    @Test public void anEmptySourceSaysSoAndShowsNoPreview() {
        MainActivity a = app();
        assertTrue("nothing to copy", new CopyPrev(a).pairs().isEmpty());
        int before = Dlg.openCount();
        new CopyPrev(a).show();
        assertEquals("no dialog is opened over an empty month", before, Dlg.openCount());
    }

    /** The preview itself: the month he is about to write, with the shift each day would take. */
    @Test public void thePreviewDrawsTheMonthItWouldWrite() throws Exception {
        MainActivity a = app();
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        night(a, nthWeekday(prevStart, prevEnd, Calendar.TUESDAY, 4));
        List<CopyPrev.Pair> pairs = new CopyPrev(a).pairs();
        assertFalse("the preview has days on it", pairs.isEmpty());
        android.app.AlertDialog d = new CopyPrev(a).show();
        assertNotNull("the preview opened", d);
        DlgShotsTest.shotDialog(d, "copy-prev-ar");
        List<String> t = LeaveCycleTest.texts(d.getWindow().getDecorView());
        assertTrue("the preview names the shift: " + t, t.contains(a.kindLbl(pairs.get(0).shifts.get(0))));
        Dlg.dismissAll();
        // the same preview after dark: a screen of this app has to work in both, and this one is drawn entirely from
        // the theme's own tokens, so a second picture is the check
        MainActivity b = ShotTest.open("ar", MainActivity.THEME_DARK, false);
        b.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").putInt("htu_0", 12).commit();
        b.hidsC = null;
        Calendar ps2 = PeriodCalc.start(b.today(), b.startDay(), b.periodOffset - 1);
        night(b, nthWeekday(ps2, PeriodCalc.end(ps2), Calendar.TUESDAY, 4));
        android.app.AlertDialog d2 = new CopyPrev(b).show();
        assertNotNull("the dark preview opened", d2);
        DlgShotsTest.shotDialog(d2, "copy-prev-ar-dark");
    }

    /** The most recently shown dialog, which is the preview. */
    static android.app.AlertDialog last() {
        android.app.Dialog d = Dlg.lastShown();
        return d instanceof android.app.AlertDialog ? (android.app.AlertDialog) d : null;
    }
}
