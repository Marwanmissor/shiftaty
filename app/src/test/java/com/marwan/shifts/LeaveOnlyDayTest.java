package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * A leave day with no shift on it counts as leave in the week's line (the fourth review, item 9).
 *
 * The line skipped every off entry before it read the leave mark, and a leave taken on a day with no shift is an off
 * entry carrying that mark: the day disappeared from the count.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeaveOnlyDayTest {

    @Test public void aLeaveOnAnOffDayIsCounted() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        // an off day two days ago, marked leave
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, -2);
        List<int[]> l = new ArrayList<>();
        int offKind = 3;
        l.add(new int[]{offKind, 0, ShiftStore.ST_LEAVE});
        a.saveShifts(a.key(d), l);
        android.widget.TextView line = new TodayScreen(a).changedLine(a.today());
        assertNotNull("the week's line is drawn", line);
        String text = line.getText().toString();
        assertTrue("and it says there was leave: «" + text + "»", text.contains(Loc.f(R.string.leave_days, MainActivity.ar(1))));
    }
}
