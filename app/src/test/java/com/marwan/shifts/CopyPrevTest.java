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
import static org.junit.Assert.assertNull;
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

    /**
     * One still date. Both checks read «today» - the weekday to copy, and the height of the period's grid - so on a
     * real clock they answered differently from one day to the next: they were green on 30 December and red on the
     * 31st, with nothing changed in the app. The date is held here, as the other date-bound checks already hold it.
     */
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }
    @org.junit.After public void realClockAgain() { TestClock.real(); }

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
        // the weekday the test works on is today's, not Tuesday by name: on the last days of a month the month
        // has no Tuesday left to come, and the set the copy should fill is then empty and the fixture meaningless
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        Calendar src = nthWeekday(prevStart, prevEnd, wd, 4);
        assertNotNull("the month before has four Tuesdays", src);
        night(a, src);

        List<CopyPrev.Pair> pairs = new CopyPrev(a).pairs();
        // how many Tuesdays are still to come: a fixed two was true early in a month and false from the 22nd on, so
        // the test failed for the last third of every month
        java.util.Set<Integer> want = new java.util.TreeSet<>(), got = new java.util.TreeSet<>();
        for (Calendar c = (Calendar) a.today().clone(); !c.after(a.periodEnd()); c.add(Calendar.DAY_OF_MONTH, 1))
            if (c.get(Calendar.DAY_OF_WEEK) == wd) want.add(c.get(Calendar.DAY_OF_MONTH));
        assertTrue("the month still has a Tuesday to come", want.size() >= 1);
        for (CopyPrev.Pair p : pairs) {
            assertEquals("the same weekday lands on the same weekday", wd, p.dst.get(Calendar.DAY_OF_WEEK));
            assertEquals("carrying the night", 1, p.shifts.get(0)[0]);
            assertTrue("and never on the same day number, which is the whole point",
                    p.dst.get(Calendar.DAY_OF_MONTH) != p.src.get(Calendar.DAY_OF_MONTH));
            got.add(p.dst.get(Calendar.DAY_OF_MONTH));
        }
        assertEquals("exactly the Tuesdays still to come, no more and no fewer", want, got);
    }

    /** A day already gone by in the actual roster takes nothing: copying never writes a day that holds attendance. */
    @Test public void aDayAlreadyGoneByTakesNothing() {
        MainActivity a = app();
        // the weekday the test works on is today's, not Tuesday by name: on the last days of a month the month
        // has no Tuesday left to come, and the set the copy should fill is then empty and the fixture meaningless
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        night(a, nthWeekday(prevStart, prevEnd, wd, 1));
        for (CopyPrev.Pair p : new CopyPrev(a).pairs())
            assertFalse("a past day is not offered", p.dst.before(a.today()));
    }

    /**
     * Where last month's Tuesdays were not all the same, the pattern that held on most of them wins, and a tie goes
     * to the latest: two Tuesdays on and two off is a month that ended up off.
     */
    @Test public void aSplitWeekdayFollowsTheLatestPattern() {
        MainActivity a = app();
        // the weekday the test works on is today's, not Tuesday by name: on the last days of a month the month
        // has no Tuesday left to come, and the set the copy should fill is then empty and the fixture meaningless
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        night(a, nthWeekday(prevStart, prevEnd, wd, 1));
        night(a, nthWeekday(prevStart, prevEnd, wd, 2));
        Calendar offDay = nthWeekday(prevStart, prevEnd, wd, 3);
        Calendar offDay2 = nthWeekday(prevStart, prevEnd, wd, 4);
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
        // the app's own answer, not a count of the dialogs open around it: that list holds weak references and the
        // collector shrinks it, so a count taken twice came back smaller the second time and read as a sheet the app
        // had opened (CI on 2c603738: expected 2, was 1). build() returns null when there is nothing to copy, and
        // show() hands that null back without showing anything.
        assertNull("no preview over an empty month", new CopyPrev(a).show());
    }

    /** The preview itself: the month he is about to write, with the shift each day would take. */
    @Test public void thePreviewDrawsTheMonthItWouldWrite() throws Exception {
        MainActivity a = app();
        // the weekday the test works on is today's, not Tuesday by name: on the last days of a month the month
        // has no Tuesday left to come, and the set the copy should fill is then empty and the fixture meaningless
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar prevStart = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar prevEnd = PeriodCalc.end(prevStart);
        night(a, nthWeekday(prevStart, prevEnd, wd, 4));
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
        night(b, nthWeekday(ps2, PeriodCalc.end(ps2), wd, 4));
        android.app.AlertDialog d2 = new CopyPrev(b).show();
        assertNotNull("the dark preview opened", d2);
        DlgShotsTest.shotDialog(d2, "copy-prev-ar-dark");
    }

    static MainActivity twoHospitals() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putInt("hc_0", MainActivity.PALETTE[0]).putInt("hc_1", MainActivity.PALETTE[1]).commit();
        a.hidsC = null;
        return a;
    }

    static void shiftAt(MainActivity a, Calendar day, int kind, int hosp) {
        a.db().putRaw("d_" + MainActivity.key(day),
                ShiftStore.encode(Arrays.asList(new int[][]{{kind, hosp, 0, 0}})));
    }

    /** Only the hospitals last month actually holds are offered: a registered hospital with no roster is not a choice. */
    @Test public void onlyHospitalsInLastMonthsRosterAreOffered() {
        MainActivity a = twoHospitals();
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar pe = PeriodCalc.end(ps);
        // last month holds one night at the second hospital and nothing at the first
        shiftAt(a, nthWeekday(ps, pe, wd, 4), 1, 1);
        assertEquals("one hospital was rostered", Arrays.asList(1), new CopyPrev(a).hospitalsInPrev());
        assertFalse("it has something to copy", new CopyPrev(a).pairs(null).isEmpty());
        assertTrue("the hospital that was not rostered has nothing", new CopyPrev(a).pairs(new java.util.HashSet<>(Arrays.asList(0))).isEmpty());
    }

    /** Switching hospital refills the month from that hospital's own pattern. */
    @Test public void eachHospitalBringsItsOwnPattern() {
        MainActivity a = twoHospitals();
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar pe = PeriodCalc.end(ps);
        shiftAt(a, nthWeekday(ps, pe, wd, 4), 1, 1);      // الجوي: a night on Tuesdays
        shiftAt(a, nthWeekday(ps, pe, Calendar.WEDNESDAY, 3), 0, 0);    // صيدناوي: a day shift on Wednesdays
        assertEquals("both hospitals were rostered", Arrays.asList(0, 1), new CopyPrev(a).hospitalsInPrev());
        int tueAll = 0, wedAll = 0;
        for (CopyPrev.Pair p : new CopyPrev(a).pairs(null)) {
            if (p.dst.get(Calendar.DAY_OF_WEEK) == wd) tueAll++;
            if (p.dst.get(Calendar.DAY_OF_WEEK) == Calendar.WEDNESDAY) wedAll++;
        }
        assertTrue("the whole roster has both weekdays", tueAll > 0 && wedAll > 0);
        for (CopyPrev.Pair p : new CopyPrev(a).pairs(new java.util.HashSet<>(Arrays.asList(1)))) {
            assertEquals("الجوي alone copies its own weekday", wd, p.dst.get(Calendar.DAY_OF_WEEK));
            assertEquals("and its own hospital", 1, p.shifts.get(0)[1]);
        }
        for (CopyPrev.Pair p : new CopyPrev(a).pairs(new java.util.HashSet<>(Arrays.asList(0)))) {
            assertEquals("صيدناوي alone copies its own weekday", Calendar.WEDNESDAY, p.dst.get(Calendar.DAY_OF_WEEK));
            assertEquals("and its own hospital", 0, p.shifts.get(0)[1]);
        }
    }

    /** Two hospitals in last month: the sheet asks which, and the picture shows the pills. */
    @Test public void theSheetAsksWhenLastMonthHoldsTwoHospitals() throws Exception {
        MainActivity a = twoHospitals();
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar pe = PeriodCalc.end(ps);
        shiftAt(a, nthWeekday(ps, pe, wd, 4), 1, 1);
        shiftAt(a, nthWeekday(ps, pe, Calendar.WEDNESDAY, 3), 0, 0);
        android.app.AlertDialog d = new CopyPrev(a).show();
        assertNotNull("the sheet opened", d);
        DlgShotsTest.shotDialog(d, "copy-prev-two-ar");
        List<String> t = LeaveCycleTest.texts(d.getWindow().getDecorView());
        assertTrue("each rostered hospital is a choice", t.contains(a.hospName(1)) && t.contains(a.hospName(0)));
        assertTrue("and nothing is chosen yet, so it says what to do: " + t,
                t.contains(Loc.s(R.string.copy_prev_pick)));
    }

    /** One hospital: no question, and the head says which one it is. */
    @Test public void theSheetNamesTheOneHospitalInsteadOfAsking() throws Exception {
        MainActivity a = twoHospitals();
        final int wd = a.today().get(Calendar.DAY_OF_WEEK);
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar pe = PeriodCalc.end(ps);
        shiftAt(a, nthWeekday(ps, pe, wd, 4), 1, 1);
        android.app.AlertDialog d = new CopyPrev(a).show();
        assertNotNull("the sheet opened", d);
        DlgShotsTest.shotDialog(d, "copy-prev-one-ar");
        List<String> t = LeaveCycleTest.texts(d.getWindow().getDecorView());
        assertFalse("no selector with one hospital", t.contains(a.hospName(0)));
        assertTrue("the head names it: " + t, t.contains(Loc.f(R.string.copy_prev_from, a.hospName(1))));
    }

    /** The most recently shown dialog, which is the preview. */
    static android.app.AlertDialog last() {
        android.app.Dialog d = Dlg.lastShown();
        return d instanceof android.app.AlertDialog ? (android.app.AlertDialog) d : null;
    }

    /**
     * Nothing chosen copies nothing. An empty selection kept every Off day of the previous month, so a copy with no
     * hospital picked still wrote rest days across the new month.
     */
    @Test public void anEmptySelectionCopiesNothing() {
        java.util.List<int[]> shifts = new java.util.ArrayList<>();
        shifts.add(new int[]{1, 0, 0, -1});   // a shift at hospital 0
        shifts.add(new int[]{3, 0, 0, -1});   // an Off day
        assertEquals("nothing chosen, nothing kept", 0,
                CopyPrev.keep(shifts, new java.util.HashSet<Integer>(), false).size());
    }

    /** Every hospital of last month chosen: the rest days travel with them, because a rest day belongs to the roster. */
    @Test public void everyHospitalChosenKeepsTheRestDays() {
        java.util.List<int[]> shifts = new java.util.ArrayList<>();
        shifts.add(new int[]{1, 0, 0, -1});
        shifts.add(new int[]{3, 0, 0, -1});
        java.util.Set<Integer> all = new java.util.HashSet<>(java.util.Arrays.asList(0));
        assertEquals("the shift and the rest day", 2, CopyPrev.keep(shifts, all, true).size());
    }

    /**
     * A partial choice of the first hospital is still a partial choice. Record 0 is a hospital - the default roster is
     * "0,1" - and a rest day is stored against record 0, so asking "is this hospital in the choice" answered yes for
     * every rest day the moment he ticked the first hospital alone.
     */
    @Test public void aPartialChoiceOfTheFirstHospitalDropsTheRestDays() {
        java.util.List<int[]> shifts = new java.util.ArrayList<>();
        shifts.add(new int[]{1, 0, 0, -1});   // a shift at hospital 0
        shifts.add(new int[]{3, 0, 0, -1});   // a rest day, stored against record 0
        java.util.Set<Integer> first = new java.util.HashSet<>(java.util.Arrays.asList(0));
        assertEquals("only the first hospital's shift", 1, CopyPrev.keep(shifts, first, false).size());
    }

    /** A partial choice copies its own hospitals only: a rest day is not one hospital's to carry. */
    @Test public void aPartialChoiceDropsTheRestDays() {
        java.util.List<int[]> shifts = new java.util.ArrayList<>();
        shifts.add(new int[]{1, 1, 0, -1});
        shifts.add(new int[]{3, 0, 0, -1});
        java.util.Set<Integer> some = new java.util.HashSet<>(java.util.Arrays.asList(1));
        assertEquals("only the chosen hospital's shift", 1, CopyPrev.keep(shifts, some, false).size());
    }
}
