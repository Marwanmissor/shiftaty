package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * One shift counts once in the status chips. His own day sheet offers one status per shift, so a shift carrying two
 * marks is a state the app cannot produce; the stats card counted every mark separately and read twenty-one events
 * beside thirteen shifts. Older data that holds two marks is resolved at read time by the priority absence, leave,
 * late, deducted, attended early — never rewritten in his records.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class StatusOnePerShiftTest {

    static MainActivity with(int[]... shifts) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ")
                .putInt("htu_0", 12).putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        for (int[] s : shifts) {
            a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(s)));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        return a;
    }

    static int[] shift(int kind, int status) { return new int[]{kind, 0, status, -1}; }

    /**
     * The deduction's reason rides with the shift like its marks: changing the code of a shift at the same hospital
     * deleted the old row and with it the note, so the reason he typed vanished on an edit that changed nothing else.
     */
    @Test public void theDeductionsReasonSurvivesAChangeOfCode() {
        MainActivity a = with(shift(1, ShiftStore.ST_DEDUCT));
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        java.util.List<int[]> l = a.shiftsOn(k);
        a.db().setNote("d", k, l.get(0)[0], l.get(0)[1], "تأخير من الزحمة");
        a.putShift(k, l, 2, 0);
        a.saveShifts(k, l);
        assertEquals("the reason is still there", "تأخير من الزحمة", a.note(k, a.shiftsOn(k).get(0)));
    }

    static PeriodAgg agg(MainActivity a) {
        return PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
    }

    static int chips(PeriodAgg g) {
        int n = 0;
        for (int q = 0; q < ShiftStore.ST_BIT.length; q++) n += g.stc[q];
        return n;
    }

    @Test public void aShiftMarkedTwiceCountsOnce() {
        // legacy data: attended early and marked as leave on the same shift
        MainActivity a = with(shift(0, ShiftStore.ST_EARLY | ShiftStore.ST_LEAVE));
        PeriodAgg g = agg(a);
        assertEquals("the shift counts once", 1, chips(g));
        assertEquals("under the higher status, leave", 1, g.stc[3]);
        assertEquals("and not also as attended", 0, g.stc[0]);
    }

    @Test public void thePriorityIsAbsenceThenLeaveThenLateThenDeductedThenEarly() {
        assertEquals("absence beats everything", 4, ShiftStore.statusOf(
                ShiftStore.ST_ABSENT | ShiftStore.ST_LEAVE | ShiftStore.ST_LATE | ShiftStore.ST_DEDUCT | ShiftStore.ST_EARLY));
        assertEquals("leave beats late", 3, ShiftStore.statusOf(ShiftStore.ST_LEAVE | ShiftStore.ST_LATE));
        assertEquals("late beats deducted", 1, ShiftStore.statusOf(ShiftStore.ST_LATE | ShiftStore.ST_DEDUCT));
        assertEquals("deducted beats early", 2, ShiftStore.statusOf(ShiftStore.ST_DEDUCT | ShiftStore.ST_EARLY));
        assertEquals("early alone stays early", 0, ShiftStore.statusOf(ShiftStore.ST_EARLY));
        assertEquals("no status at all is none", -1, ShiftStore.statusOf(0));
    }

    @Test public void everyMarkedShiftIsOneChipAndNoShiftIsTwo() {
        MainActivity a = with(
                shift(0, ShiftStore.ST_EARLY),
                shift(0, ShiftStore.ST_LATE),
                shift(0, ShiftStore.ST_EARLY | ShiftStore.ST_LATE),   // the old double mark
                shift(0, ShiftStore.ST_LEAVE),
                shift(0, 0));                                          // a shift he has not answered for yet
        PeriodAgg g = agg(a);
        assertEquals("five shifts on the card", 5, g.cnt);
        assertEquals("four of them carry a status, so four chips", 4, chips(g));
        assertEquals("one attended early", 1, g.stc[0]);
        assertEquals("two late: the late one and the double mark, which counts once", 2, g.stc[1]);
        assertEquals("one leave", 1, g.stc[3]);
        assertEquals("the unanswered shift is not a chip at all", 0, g.stc[2] + g.stc[4]);
    }

    @Test public void theExportAndTheMonthSummaryCountItOnceToo() {
        MainActivity a = with(shift(0, ShiftStore.ST_EARLY | ShiftStore.ST_LEAVE));
        Extras.St st = a.ex.stats();
        int total = 0;
        for (int q = 0; q < ShiftStore.ST_BIT.length; q++) total += st.stc[q];
        assertEquals("the sheet that feeds the PDF counts the shift once", 1, total);
        assertEquals("under leave, not under attended", 1, st.stc[3]);
        assertEquals("and the attended column is empty", 0, st.stc[0]);
    }

    @Test public void theRecordsAreNotRewritten() {
        MainActivity a = with(shift(0, ShiftStore.ST_EARLY | ShiftStore.ST_LEAVE));
        Calendar d = (Calendar) a.periodStart().clone();
        String key = a.key(d);
        int stored = a.shiftsOnL("d_", key).get(0)[2];
        agg(a);                                                    // a read
        a.ex.stats();                                              // and the other reader
        int after = a.shiftsOnL("d_", key).get(0)[2];
        assertEquals("the double mark is still in his record, unchanged", stored, after);
        assertTrue("both marks are still set", ShiftStore.has(after, ShiftStore.ST_EARLY) && ShiftStore.has(after, ShiftStore.ST_LEAVE));
    }
}
