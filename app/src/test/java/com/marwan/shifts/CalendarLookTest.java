package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * The calendar's own furniture, drawn the way his picture of 24 December shows it: the month's clash warning is a
 * filled pill, and «انسخ روستر الشهر اللي فات» is a button that looks like one.
 *
 * Both were plain lines of text. The warning read as another header line, and the one control on the page that writes
 * a whole month looked like a caption under the legend.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class CalendarLookTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hk0", 0)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hk1", 1)
                .putInt("travelgap", 45).commit();
        a.hidsC = null;
        return a;
    }

    private static void walk(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out);
        }
    }

    private static List<View> all(View root) {
        List<View> out = new ArrayList<>();
        walk(root, out);
        return out;
    }

    private static TextView withText(View root, String text) {
        for (View v : all(root)) {
            if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        }
        return null;
    }

    @Test public void theMonthsClashWarningIsAPill() {
        MainActivity a = open();
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.putShift(k, l, 1, 1);
        a.saveShifts(k, l);
        assertTrue("the day clashes", !a.clashesOn(k).isEmpty());
        a.tab = MainActivity.TAB_CAL;
        a.render();
        String words = Loc.warn(Loc.f(R.string.clash_summary,
                MainActivity.ar(1), MainActivity.ar(today.get(Calendar.DAY_OF_MONTH))));
        TextView sum = withText(a.getWindow().getDecorView(), words);
        assertNotNull("the month says what clashes, in its own words: " + words, sum);
        assertNotNull("and it is a filled pill, not a bare sentence", sum.getBackground());
        assertEquals("the pill hugs its words instead of running the width of the page",
                ViewGroup.LayoutParams.WRAP_CONTENT, sum.getLayoutParams().width);
    }

    @Test public void theCopyLineIsAButtonWhenThereIsSomethingToCopy() {
        MainActivity a = open();
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        Calendar pe = PeriodCalc.end(ps);
        for (Calendar c = (Calendar) ps.clone(); !c.after(pe); c.add(Calendar.DAY_OF_MONTH, 1)) {
            a.db().putRaw("d_" + a.key(c), ShiftStore.encode(Arrays.asList(new int[][]{{1, 0, 0, 0}})));
        }
        a.tab = MainActivity.TAB_CAL;
        a.render();
        assertTrue("last month holds a roster to copy", !new CopyPrev(a).pairs(null).isEmpty());
        TextView copy = withText(a.getWindow().getDecorView(), Loc.s(R.string.cal_copy_prev));
        assertNotNull("the copy line is on the calendar", copy);
        assertNotNull("and it looks like the button it is", copy.getBackground());
        assertTrue("it can be pressed", copy.hasOnClickListeners());
    }

    @Test public void aDayWithTwoShiftsCarriesTwoChipsSideBySide() {
        MainActivity a = open();
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.putShift(k, l, 1, 1);
        a.saveShifts(k, l);
        a.tab = MainActivity.TAB_CAL;
        a.render();
        View cell = a.cellViews.get(k);
        assertNotNull("the day has its cell", cell);
        View chips = null;
        for (View v : all(cell)) {
            if (v instanceof android.widget.LinearLayout && v != cell && ((ViewGroup) v).getChildCount() == 2
                    && ((ViewGroup) v).getChildAt(0) instanceof TextView
                    && ((ViewGroup) v).getChildAt(1) instanceof TextView) chips = v;
        }
        assertNotNull("two shifts are two chips, one beside the other", chips);
        for (int i = 0; i < 2; i++) {
            TextView chip = (TextView) ((ViewGroup) chips).getChildAt(i);
            assertEquals("chip " + i + " names its shift", MainActivity.KIND_NAME[1], String.valueOf(chip.getText()));
        }
        assertTrue("each carries its own hospital's colour",
                ((TextView) ((ViewGroup) chips).getChildAt(0)).getCurrentTextColor()
                        != ((TextView) ((ViewGroup) chips).getChildAt(1)).getCurrentTextColor());
    }
}
