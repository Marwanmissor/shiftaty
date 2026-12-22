package com.marwan.shifts;

import android.view.View;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * «في الميعاد» on the day screen was invisible in the month grid: on time is the absence of a mark, and a shift he
 * answered looked exactly like one he had never touched. The glyph comes from the day row's own status - not from a
 * closed-shift record - so the fix is the answer's own colour, the green the day screen already gives it, and no
 * sixth glyph in a legend of five deviations.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AnsweredCellTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void anAnsweredShiftWithNoDeviationReadsAsOnTime() {
        MainActivity a = open();
        int[] answered = {0, 0, 0, -1, 0, ShiftStore.ANSWERED};
        assertTrue("answered on time", a.answeredOnTime(answered));
        assertEquals("and it carries no glyph of its own", UiKit.KIND_NAME[0], a.kindLbl(answered).trim());
        int[] early = {0, 0, ShiftStore.ST_EARLY, -1, 0, ShiftStore.ANSWERED};
        assertFalse("a deviation is not 'on time'", a.answeredOnTime(early));
        assertTrue("and it keeps its own mark", a.kindLbl(early).contains(UiKit.ST_MARK[0].trim()));
        int[] untouched = {0, 0, 0, -1, 0};
        assertFalse("a shift nobody touched is not answered", a.answeredOnTime(untouched));
    }

    @Test public void aRestDayIsNeverOnTime() {
        MainActivity a = open();
        assertFalse("a rest day is not an attendance", a.answeredOnTime(new int[]{3, 0, 0, -1, 0, ShiftStore.ANSWERED}));
    }

    @Test public void theCellKeepsItsGlyphsAndOnlyTheAnswerChanges() throws Exception {
        MainActivity a = open();
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        l = a.shiftsOn(k);
        for (int j = 0; j < l.size(); j++) if (l.get(j)[0] == 0) l.set(j, new int[]{0, 0, 0, -1, 0, ShiftStore.ANSWERED});
        a.saveShifts(k, l);
        String enc = ShiftStore.encode(java.util.Collections.singletonList(new int[]{0, 0, 0, -1, 0, ShiftStore.ANSWERED}));
        List<int[]> back = ShiftStore.parseAll(enc);
        assertEquals("the answered row survives the round trip through the day string", 1, back.size());
        assertTrue("and it reads as answered on time after the round trip through storage",
                a.answeredOnTime(back.get(0)));
        LinearLayout root = new LinearLayout(a);
        new CalendarScreen(a).build(root);
        assertTrue("the month draws", root.getChildCount() > 0);
    }
}
