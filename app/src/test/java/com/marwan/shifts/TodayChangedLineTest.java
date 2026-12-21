package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The "what changed" line on Today: the shifts he worked and the leave he took over the last seven days. It is a new
 * line, and it says nothing at all when the week held neither.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TodayChangedLineTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private void day(int back, int kind, int status) {
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, -back);
        String k = a.key(d);
        a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, 0);
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] == kind) l.set(i, new int[]{kind, 0, status, -1, 0});
        }
        a.saveShifts(k, l);
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    private List<String> renderToday() {
        a.tab = 0;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        List<String> t = new ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        return t;
    }

    @Test public void theWeekBehindHimIsCountedInShiftsAndLeave() {
        day(1, 0, 0);
        day(2, 0, 0);
        day(3, 0, 0);
        day(4, 0, ShiftStore.ST_LEAVE);
        day(5, 0, ShiftStore.ST_LEAVE);
        List<String> t = renderToday();
        boolean found = false;
        for (String s : t) if (s.startsWith("آخر") && s.contains("شيفت") && s.contains("إجازة")) found = true;
        assertTrue("one line with both counts: " + t, found);
        String line = null;
        for (String s : t) if (s.startsWith("آخر")) line = s;
        assertTrue("three shifts: " + line, line.contains("٣ شيفتات"));
        assertTrue("two days of leave: " + line, line.contains("٢ إجازة"));
    }

    @Test public void anEmptyWeekSaysNothing() {
        for (String s : renderToday()) assertFalse("no line on an empty week: " + s, s.startsWith("آخر ٧ أيام"));
    }

    @Test public void aDayOffIsNotAShift() {
        day(1, 3, 0);   // off
        day(2, 0, ShiftStore.ST_ABSENT);   // absent: not worked
        for (String s : renderToday()) assertFalse("nothing he worked, nothing to report: " + s, s.startsWith("آخر ٧ أيام"));
    }
}
