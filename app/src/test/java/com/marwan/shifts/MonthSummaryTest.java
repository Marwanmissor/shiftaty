package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The written month: the same figures the screens print, said in a sentence, and nothing the app does not print
 * anywhere - no hours, no averages, no projection.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MonthSummaryTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity app(String lang) {
        MainActivity a = ShotTest.open(lang, MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        a.setTarget(0, TargetCount.parse("17"));
        a.setTarget(1, TargetCount.parse("15"));
        Calendar d = (Calendar) a.periodStart().clone();
        // eight days at the first hospital, five at the second, and one leave. The absence is NOT in this fixture:
        // with one of each, the leave assertion passed on the absence count and nothing ever checked the absence
        // (Claude's finding 1, the fixture that passed by accident)
        for (int i = 0; i < 13; i++) {
            int h = i < 8 ? 0 : 1;
            int[] row = new int[]{0, h, 0, 0};
            if (i == 11) row = new int[]{0, h, ShiftStore.ST_LEAVE, -1};
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(row)));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        return a;
    }

    @Test public void theSummarySaysTheSameFiguresTheScreensPrint() {
        MainActivity a = app("ar");
        List<String> lines = MonthSummary.lines(a);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        for (int h : a.hospitals()) {
            Attendance at = Attendance.of(a, g, h);
            String want = a.hospNameShort(h) + ": " + DataLayer.attendedLine(at) + " · " + DataLayer.coverageLine(at);
            assertTrue("the summary carries the hospital's own line: " + lines, lines.contains(want));
        }
    }

    @Test public void theSummaryNeverSpeaksInHours() {
        MainActivity a = app("ar");
        String text = MonthSummary.text(a);
        assertFalse("no hours anywhere: " + text, text.contains("ساعة"));
        assertFalse("and no average", text.contains("متوسط"));
    }

    @Test public void theLeaveIsSaidOnlyWhenItHappens() {
        MainActivity a = app("ar");
        List<String> lines = MonthSummary.lines(a);
        boolean leave = false;
        for (String s : lines) if (s.startsWith(Loc.s(R.string.sum_leave).split("%")[0])) leave = true;
        assertTrue("the leave is in it: " + lines, leave);
        MainActivity b = app("ar");
        // a month with no absence at all says nothing about it
        Calendar d = (Calendar) b.periodStart().clone();
        for (int i = 0; i < 13; i++) {
            b.db().putRaw("d_" + b.key(d), ShiftStore.encode(Arrays.asList(new int[][]{{0, i < 8 ? 0 : 1, 0, 0}})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        for (String s : MonthSummary.lines(b))
            assertFalse("no leave line in a clean month: " + s, s.startsWith(Loc.s(R.string.sum_leave).split("%")[0]));
    }

    /** One absence and no leave: the absence is said, with its own count, and the leave line is not there. */
    @Test public void theAbsenceIsSaidWithItsOwnCount() {
        MainActivity a = app("ar");
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 13; i++) {
            int h = i < 8 ? 0 : 1;
            int[] row = new int[]{0, h, 0, 0};
            if (i == 12) row = new int[]{0, h, ShiftStore.ST_ABSENT, -1};
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(row)));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        List<String> lines = MonthSummary.lines(a);
        String absent = Loc.f(R.string.sum_absent, MainActivity.ar(1));
        assertTrue("the absence is in it with its own count: " + lines, lines.contains(absent));
        for (String s : lines)
            assertFalse("and no leave line: " + s, s.startsWith(Loc.s(R.string.sum_leave).split("%")[0]));
        // and the leave that was in the fixture is counted as one, not as the absence
        MainActivity b = app("ar");
        assertTrue("the leave is counted once", MonthSummary.lines(b).contains(Loc.f(R.string.sum_leave, MainActivity.ar(1))));
    }

    @Test public void theEnglishSummaryIsEnglish() {
        MainActivity a = app("en");
        String text = MonthSummary.text(a);
        assertTrue("the title is English: " + text, text.contains("Month summary"));
        assertFalse("and it carries no Arabic title", text.contains("ملخص"));
    }
}
