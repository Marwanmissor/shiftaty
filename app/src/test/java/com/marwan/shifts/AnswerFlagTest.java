package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The answer flag: whether he has said anything about a shift at all.
 *
 * «في الميعاد» is an answer that leaves no mark, so before this flag a shift he had answered on time was stored
 * exactly like a shift he had never touched - the month review counted it as unanswered, and Today lit «في الميعاد»
 * on a shift nobody had answered. The flag is written as a trailing a on the same entry; a row that already carries
 * a status is read as answered without being rewritten.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AnswerFlagTest {

    private MainActivity a;
    private TodayScreen t;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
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

    private int[] row(Calendar day, int kind) {
        for (int[] x : a.shiftsOn(a.key(day))) if (x[0] == kind) return x;
        return null;
    }

    /** The day a shift that has actually begun belongs to, set by started(). */
    private Calendar startedDay;

    /** A shift that has begun at the hour this test runs, and is still open on Today (until six hours after its end). */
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

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence s = ((TextView) v).getText();
            if (s != null) out.add(s.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    private List<String> chipsText(int[] s, Calendar day) {
        List<String> out = new ArrayList<>();
        texts(t.focusChips(s, day), out);
        return out;
    }

    // ---- the display: unanswered says so, answered does not ----

    @Test public void anUnansweredShiftThatHasBegunShowsUnknown() {
        int[] s = started();
        assertFalse("nothing has been said about this shift", ShiftStore.answered(s));
        assertTrue("it has begun", t.unanswered(s, startedDay));
        assertTrue("Today says «مش متأكد»: " + chipsText(s, startedDay),
                chipsText(s, startedDay).contains(Loc.s(R.string.st_unsure)));
    }

    @Test public void answeringClearsTheUnknown() {
        int[] s = started();
        a.qk.toggleStatus(startedDay, a.key(startedDay), s[0], s[1], ShiftStore.ST_EARLY);
        int[] after = row(startedDay, s[0]);
        assertTrue("the tap is an answer", ShiftStore.answered(after));
        assertFalse("so the row no longer says unknown", t.unanswered(after, startedDay));
        assertFalse("and Today drops the word: " + chipsText(after, startedDay),
                chipsText(after, startedDay).contains(Loc.s(R.string.st_unsure)));
    }

    @Test public void onTimeIsAnAnswerToo() {
        int[] s = started();
        a.qk.clearStatus(startedDay, a.key(startedDay), s[0], s[1]);
        int[] after = row(startedDay, s[0]);
        assertEquals("on time leaves no mark", 0, after.length > 2 ? after[2] : 0);
        assertTrue("but it is an answer", ShiftStore.answered(after));
        assertTrue("and it is stored as one: " + a.db().getDay("d", a.key(startedDay)),
                a.db().getDay("d", a.key(startedDay)).contains("a"));
        assertFalse("so Today stops asking", t.unanswered(after, startedDay));
    }

    @Test public void leaveAndAbsenceAreAnswers() {
        int[] s = started();
        a.qk.toggleStatus(startedDay, a.key(startedDay), s[0], s[1], ShiftStore.ST_LEAVE);
        assertTrue("leave answers the shift", ShiftStore.answered(row(startedDay, s[0])));
        a.qk.toggleStatus(startedDay, a.key(startedDay), s[0], s[1], ShiftStore.ST_LEAVE);   // back off
        a.qk.toggleStatus(startedDay, a.key(startedDay), s[0], s[1], ShiftStore.ST_ABSENT);
        assertTrue("absence answers it too", ShiftStore.answered(row(startedDay, s[0])));
        assertFalse("and neither says unknown", t.unanswered(row(startedDay, s[0]), startedDay));
    }

    @Test public void aShiftThatHasNotBegunNeverShowsUnknown() {
        Calendar tm = (Calendar) a.today().clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        int[] s = paint(tm, 0);
        assertFalse("tomorrow's shift is not unknown, it is simply ahead", ShiftStore.unknown(s, System.currentTimeMillis(),
                TodayScreen.at(tm, ShiftStore.START_MIN[0])));
        assertFalse("and Today does not ask about it", t.unanswered(s, tm));
        assertFalse("nothing to tap, so no word either", t.open(s, tm));
    }

    // ---- the day sheet says the same thing ----

    private List<String> daySheet(Calendar day) {
        a.dayDialog(day);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the day sheet opened", dlg);
        List<String> out = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), out);
        return out;
    }

    @Test public void theDaySheetSaysUnknownForAPastShiftAndNotForAFutureOne() {
        Calendar y = (Calendar) a.today().clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        paint(y, 0);
        assertTrue("yesterday's shift was never answered: " + daySheet(y),
                daySheet(y).contains(Loc.s(R.string.st_unsure)));

        Calendar tm = (Calendar) a.today().clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        paint(tm, 0);
        assertFalse("tomorrow's shift is ahead, not unknown: " + daySheet(tm),
                daySheet(tm).contains(Loc.s(R.string.st_unsure)));
    }

    // ---- the stored row ----

    @Test public void aRowThatAlreadyCarriesAStatusReadsBackAsAnswered() {
        assertTrue("«0104» was answered, before the flag existed",
                ShiftStore.answered(ShiftStore.parseAll("0004").get(0)));
        assertFalse("«00» was not", ShiftStore.answered(ShiftStore.parseAll("00").get(0)));
    }

    @Test public void theFlagTravelsWithTheRowAndSurvivesAChangeOfMark() {
        int[] e = ShiftStore.parseAll("00a").get(0);
        assertEquals("the row reads as answered on time", 0, e[2]);
        assertTrue("and as answered", ShiftStore.answered(e));
        assertEquals("it is written back the way it came", "00a", ShiftStore.encode(ShiftStore.parseAll("00a")));
        // a mark on top of it keeps it, and taking the mark off again does not lose it
        int[] marked = ShiftStore.withAnswer(ShiftStore.withLeaveFlag(
                new int[]{0, 0, ShiftStore.toggle(0, ShiftStore.ST_LATE), -1}, ShiftStore.LEAVE_COUNTED), true);
        assertEquals("0002a", ShiftStore.encode(java.util.Collections.singletonList(marked)));
        int[] cleared = ShiftStore.withAnswer(ShiftStore.withLeaveFlag(
                new int[]{0, 0, ShiftStore.toggle(ShiftStore.ST_LATE, ShiftStore.ST_LATE), -1}, ShiftStore.LEAVE_COUNTED), true);
        assertEquals("00a", ShiftStore.encode(java.util.Collections.singletonList(cleared)));
    }

    // ---- no number moves: the flag is not a mark ----

    @Test public void theFlagAddsNothingToTheCounts() {
        int[] s = started();
        PeriodAgg before = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        int[] stcBefore = before.stc.clone();
        a.qk.clearStatus(startedDay, a.key(startedDay), s[0], s[1]);
        assertTrue("answered", ShiftStore.answered(row(startedDay, s[0])));
        PeriodAgg after = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        for (int q = 0; q < stcBefore.length; q++)
            assertEquals("status " + q + " counts the same as before the answer", stcBefore[q], after.stc[q]);
        assertEquals("leave is unmoved", before.leaveCnt, after.leaveCnt);
        assertEquals("absence is unmoved", before.absentCnt, after.absentCnt);
    }

    // ---- item 22: the review counts both ways ----

    private List<String> review() {
        a.monthReview();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the review opened", dlg);
        List<String> out = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), out);
        return out;
    }

    /** The review's unanswered line for the one hospital, or null when it is not listed. */
    private String unansweredLine(List<String> t) {
        String head = a.hospName(0) + ":";
        // the template's own words after the count, so the test never hard-codes the Arabic
        String[] parts = Loc.s(R.string.review_unanswered).split("%2\\$s");
        String tail = parts.length > 1 ? parts[1].trim() : "";
        for (String s : t) if (s.startsWith(head) && s.endsWith(tail)) return s;
        return null;
    }

    @Test public void theReviewDropsAnAnsweredShiftAndKeepsAnUnansweredOne() {
        // the review reads the period he is in, and on the 1st that period's second day is still ahead of him, so the
        // case asserted one shift where it had painted two. The finished month has every day behind the clock, which
        // is what ScenarioTest does for the same reason (month-start sweep, 26 December).
        a.periodOffset = -1;
        Calendar d1 = (Calendar) a.periodStart().clone();
        Calendar d2 = (Calendar) d1.clone();
        d2.add(Calendar.DAY_OF_MONTH, 1);
        paint(d1, 0);
        paint(d2, 0);
        String both = unansweredLine(review());
        assertNotNull("two shifts, nobody answered: " + review(), both);
        assertTrue("and it says two: " + both, both.contains(MainActivity.ar(2)));

        // answer the first one «في الميعاد»: it leaves no mark, so only the flag can take it out of this list
        a.qk.clearStatus(d1, a.key(d1), 0, 0);
        String one = unansweredLine(review());
        assertNotNull("one is still unanswered: " + review(), one);
        assertTrue("so the line counts one, not two: " + one, one.contains(MainActivity.ar(1)));
        assertFalse("and it no longer counts two: " + one, one.contains(MainActivity.ar(2)));

        // answer the second one with a mark: the list goes quiet
        a.qk.toggleStatus(d2, a.key(d2), 0, 0, ShiftStore.ST_EARLY);
        assertNull("nothing left to answer: " + review(), unansweredLine(review()));
        assertTrue("the review says so", review().contains(Loc.s(R.string.review_ok)));
    }

    private static View find(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().equals(text)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = find(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    /**
     * The day sheet offers On time beside the marks, and it clears them: the answer Today gives a begun shift had no
     * place in the sheet that writes the day, so the only ways to answer there were the ways to say it went wrong.
     */
    @Test public void theDaySheetOffersOnTimeAndItClearsTheMark() {
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        int[] s = paint(d, 1);
        a.qk.toggleStatus(d, k, s[0], s[1], ShiftStore.ST_LATE);
        a.dayDialog(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog x : ShadowDialog.getShownDialogs()) if (x instanceof AlertDialog) dlg = (AlertDialog) x;
        assertNotNull("the day sheet opened", dlg);
        View onTime = find(dlg.getWindow().getDecorView(), Loc.s(R.string.ask_ontime));
        assertNotNull("the sheet offers On time", onTime);
        onTime.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        int[] after = a.shiftsOn(k).get(0);
        assertEquals("the mark is cleared", 0, after.length > 2 ? after[2] : 0);
        assertTrue("and the shift counts as answered", ShiftStore.answered(after));
    }
}
