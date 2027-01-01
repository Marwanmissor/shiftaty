package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;

/**
 * «طبّق رغبات الشهر»: the wishes of the month, laid on the actual roster on their own dates, and nothing else. Each case
 * here is one line of his specification: the wishes land, they stay where they were, a past day is never touched, a
 * choice of one record takes only that record, an actual shift he typed is kept unless he says otherwise, the write
 * goes to "d_" even when the sheet was opened from the wishes tab, and the undo puts the month back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ApplyWishesTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
        // the month he is filling: every day of it is still ahead, so nothing in it is a locked day and the cases
        // below test the fill rather than the clock. The locked case sets its own period, this one.
        a.periodOffset = 1;
    }

    @After public void real() {
        PeriodAgg.NOW = 0;
        // a fill renders and syncs, so work of this class's can still be in the queue when it ends: wait for it to
        // drain and only then wipe, or a late write lands in the next class's roster in the same JVM - the shape that
        // made CompareCycleCaptionTest and then ReminderSigOrderTest red in company and green alone
        TestWait.wipe();
        Sync.OFF = false;
    }

    private String day(int offset) {
        Calendar c = (Calendar) a.periodStart().clone();
        c.add(Calendar.DAY_OF_MONTH, offset);
        return a.key(c);
    }

    /** A wish is written on the layer he is standing on, which is "r_" while reqMode is true. */
    private void wish(String k, int kind, int hosp) {
        boolean was = a.reqMode;
        a.reqMode = true;
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, hosp);
        a.saveShifts(k, l);
        a.reqMode = was;
    }

    private void actual(String k, int kind, int hosp) {
        a.reqMode = false;
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, hosp);
        a.saveShifts(k, l);
    }

    private static boolean holds(List<int[]> l, int kind, int hosp) {
        for (int[] s : l) if (s[0] == kind && s[1] == hosp) return true;
        return false;
    }

    private List<String> keys(List<ApplyWishes.Day> days) {
        List<String> out = new ArrayList<>();
        for (ApplyWishes.Day d : days) out.add(d.key);
        return out;
    }

    @Test public void everyWishLandsOnItsOwnDate() {
        String k3 = day(2), k4 = day(3), k5 = day(4);
        wish(k3, 0, 0);      // a day shift
        wish(k4, 1, 0);      // a night
        wish(k5, 3, 0);      // off
        ApplyWishes aw = new ApplyWishes(a);
        List<ApplyWishes.Day> days = aw.days(null, false);
        assertEquals("the three wish days are the three it would write", 3, days.size());
        aw.apply(days, new HashSet<String>());
        assertTrue("day 3 holds the day shift", holds(a.shiftsOnL("d_", k3), 0, 0));
        assertTrue("day 4 holds the night", holds(a.shiftsOnL("d_", k4), 1, 0));
        assertTrue("day 5 holds the rest day", holds(a.shiftsOnL("d_", k5), 3, 0));
        assertEquals("and nothing else was written", 3, keys(days).size());
    }

    @Test public void theWishesStayWhereTheyWere() {
        String k = day(2);
        wish(k, 0, 0);
        ApplyWishes aw = new ApplyWishes(a);
        aw.apply(aw.days(null, false), new HashSet<String>());
        assertTrue("the wish is still in the wishes layer", holds(a.shiftsOnL("r_", k), 0, 0));
        assertTrue("and now in the actual roster too", holds(a.shiftsOnL("d_", k), 0, 0));
    }

    @Test public void aPastDayOfTheActualRosterIsNotTouched() {
        // the month he is living, and a clock in the middle of it: on the 1st there is no day behind him, and this
        // case asserted a fact that is only true on twenty-nine days of the month
        a.periodOffset = 0;
        Calendar mid = (Calendar) a.periodStart().clone();
        mid.add(Calendar.DAY_OF_MONTH, 9);
        mid.set(Calendar.HOUR_OF_DAY, 12);
        PeriodAgg.NOW = mid.getTimeInMillis();
        a.hidsC = null;
        String past = day(0);
        assertTrue("the first day of this month is behind him today", past.compareTo(a.key(a.today())) < 0);
        wish(past, 0, 0);
        ApplyWishes aw = new ApplyWishes(a);
        assertTrue("a wish on a past day is not offered at all", aw.days(null, false).isEmpty());
        aw.apply(aw.days(null, false), new HashSet<String>());
        assertTrue("and the actual roster of that day is untouched", a.shiftsOnL("d_", past).isEmpty());
    }

    @Test public void aChoiceOfOneRecordTakesOnlyThatRecord() {
        a.sp.edit().putString("hids", "0,1").putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
        String k = day(2);
        wish(k, 0, 0);
        wish(k, 1, 1);
        ApplyWishes aw = new ApplyWishes(a);
        List<ApplyWishes.Day> days = aw.days(new HashSet<>(Arrays.asList(1)), false);
        aw.apply(days, new HashSet<String>());
        assertTrue("the record he chose is filled", holds(a.shiftsOnL("d_", k), 1, 1));
        assertFalse("the record he did not choose is not", holds(a.shiftsOnL("d_", k), 0, 0));
    }

    @Test public void anActualShiftHeTypedIsKeptUnlessHeReplacesIt() {
        String k = day(2);
        actual(k, 1, 0);      // he typed a night by hand
        wish(k, 0, 0);        // the wish asks for a day shift
        ApplyWishes aw = new ApplyWishes(a);
        // the keeping pass drops that day, so the report comes from the replacing pass - the one that reaches it
        assertTrue("the month reports a day that already holds a shift",
                ApplyWishes.holdsAny(aw.days(null, true)));
        List<ApplyWishes.Day> empty = aw.days(null, false);
        aw.apply(empty, new HashSet<String>());
        assertTrue("the night he typed is still there", holds(a.shiftsOnL("d_", k), 1, 0));
        assertFalse("and the wish did not overwrite it", holds(a.shiftsOnL("d_", k), 0, 0));

        List<ApplyWishes.Day> replace = aw.days(null, true);
        aw.apply(replace, new HashSet<String>());
        assertTrue("with replace chosen, the wish is written", holds(a.shiftsOnL("d_", k), 0, 0));
        assertFalse("and the shift it replaced is gone", holds(a.shiftsOnL("d_", k), 1, 0));
    }

    @Test public void aWishThatWouldClashIsRefusedWithItsDay() {
        a.sp.edit().putString("hids", "0,1").putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
        String k = day(2);
        actual(k, 0, 0);        // a day shift at the first hospital
        wish(k, 0, 1);          // the wish is the same day shift at the second: they overlap
        ApplyWishes aw = new ApplyWishes(a);
        List<ApplyWishes.Day> days = aw.days(null, true);
        assertFalse("the clashing day is offered", days.isEmpty());
        assertNotNull("and it carries its refusal", days.get(0).refused);
        aw.apply(days, new HashSet<String>());
        assertFalse("nothing was written for it", holds(a.shiftsOnL("d_", k), 0, 1));
    }

    @Test public void applyingFromTheWishesTabWritesTheActualRoster() {
        String k = day(2);
        wish(k, 0, 0);
        a.reqMode = true;     // he is standing on the wishes tab when he taps the button
        ApplyWishes aw = new ApplyWishes(a);
        aw.apply(aw.days(null, false), new HashSet<String>());
        assertFalse("the sheet lands him on the actual roster", a.reqMode);
        assertTrue("and the shift is in the actual layer", holds(a.shiftsOnL("d_", k), 0, 0));
        assertTrue("while the wish is still there", holds(a.shiftsOnL("r_", k), 0, 0));
    }

    @Test public void theUndoPutsTheMonthBack() {
        String k = day(2);
        wish(k, 0, 0);
        ApplyWishes aw = new ApplyWishes(a);
        aw.apply(aw.days(null, false), new HashSet<String>());
        assertTrue("written first", holds(a.shiftsOnL("d_", k), 0, 0));
        assertNotNull("the undo bar is up", a.undoBar);
        TextView undo = find(a.undoBar, Loc.s(R.string.s24));
        assertNotNull("with its undo on it", undo);
        undo.performClick();
        assertTrue("and the day is back to empty", a.shiftsOnL("d_", k).isEmpty());
    }

    @Test public void thePreviewOffersTheChoiceWhenAWishDayIsTaken() {
        String k = day(2);
        actual(k, 1, 0);      // he typed a night there
        wish(k, 0, 0);        // the wish asks for a day shift
        ApplyWishes aw = new ApplyWishes(a);
        android.app.AlertDialog d = aw.build();
        assertNotNull("the preview opens", d);
        TextView onlyEmpty = find(d.getWindow().getDecorView(), Loc.s(R.string.aw_fill_empty_only));
        TextView replace = find(d.getWindow().getDecorView(), Loc.s(R.string.aw_fill_replace));
        assertNotNull("the choice between empty days and replacing is on the sheet", onlyEmpty);
        assertNotNull("and so is the replacing half of it", replace);
        assertTrue("with empty days as the default", onlyEmpty.isEnabled() && replace.isEnabled());
        d.dismiss();
    }

    @Test public void aMonthWithNoWishesSaysSoAndWritesNothing() {
        ApplyWishes aw = new ApplyWishes(a);
        assertFalse("nothing to apply", aw.any());
        assertTrue("and no day is offered", aw.days(null, false).isEmpty());
    }

    private static TextView find(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                TextView t = find(((ViewGroup) v).getChildAt(i), text);
                if (t != null) return t;
            }
        return null;
    }

    @Test public void aRestWishDoesNotWipeAShiftHeTyped() {
        String k = day(2);
        actual(k, 1, 0);      // a night he typed
        wish(k, 3, 0);        // the wish is a rest day
        ApplyWishes aw = new ApplyWishes(a);
        List<ApplyWishes.Day> empty = aw.days(null, false);
        aw.apply(empty, new HashSet<String>());
        assertTrue("with empty days only, the rest wish does not land on his night", holds(a.shiftsOnL("d_", k), 1, 0));
        assertTrue("and the day says it is held back", ApplyWishes.holdsAny(aw.days(null, true)));
        aw.apply(aw.days(null, true), new HashSet<String>());
        assertFalse("replacing does clear his night", holds(a.shiftsOnL("d_", k), 1, 0));
        assertTrue("and the day is the rest day the wish asked for", holds(a.shiftsOnL("d_", k), 3, 0));
    }

    @Test public void aMonthOfRestWishesStillApplies() {
        String k = day(2);
        actual(k, 0, 0);      // something to clear
        wish(k, 3, 0);        // the only wish of the month is a rest day
        ApplyWishes aw = new ApplyWishes(a);
        assertTrue("a month of rest wishes is offered", aw.any());
        assertFalse("and it is not dropped for naming no record", aw.days(null, true).isEmpty());
        aw.apply(aw.days(null, true), new HashSet<String>());
        assertFalse("the shift that was there is gone", holds(a.shiftsOnL("d_", k), 0, 0));
        assertTrue("and the rest day is written", holds(a.shiftsOnL("d_", k), 3, 0));
    }

    @Test public void twoWishesThatClashAcrossMidnightAreRefused() {
        a.sp.edit().putString("hids", "0,1").putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
        String night = day(2), morning = day(3);
        wish(night, 1, 0);    // a night at the first hospital
        wish(morning, 0, 1);  // a day shift at the second the next morning: they meet with no travel
        ApplyWishes aw = new ApplyWishes(a);
        List<ApplyWishes.Day> days = aw.days(null, true);
        assertEquals("both wish days are offered", 2, days.size());
        assertNotNull("the second one is refused against the first, which is not written yet",
                days.get(1).refused);
        aw.apply(days, new HashSet<String>());
        assertTrue("the night is written", holds(a.shiftsOnL("d_", night), 1, 0));
        assertFalse("and the morning that clashes with it is not", holds(a.shiftsOnL("d_", morning), 0, 1));
    }

    /** The other way round: the morning is already on his roster, and the wish is the night before it. */
    @Test public void aNightIsNotWrittenInFrontOfAShiftHeAlreadyHas() {
        a.sp.edit().putString("hids", "0,1").putString("h1", "السلام").putInt("htu_1", 12).commit();
        a.hidsC = null;
        String night = day(4), morning = day(5);
        actual(morning, 0, 1);
        wish(night, 1, 0);
        ApplyWishes.Day d = new ApplyWishes(a).days(null, false).get(0);
        assertEquals(night, d.key);
        assertNotNull("the night ends at eight, when the other hospital's day begins", d.refused);
    }
}
