package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * What the card says about the shift he is in and about the day he is in. His report of 27 December: at 04:28 on Sunday
 * he was inside a BC shift that began Saturday 14:00, the card called it «شيفت النهاردة» and told him nothing about
 * Sunday, which was a leave day. An overnight shift that began yesterday is named for yesterday, and today's own status
 * gets its own line.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CarriedShiftLabelTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    @org.junit.After public void real() { TestClock.real(); }

    private void paint(Calendar day, int kind) {
        String k = a.key(day);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, kind, 0);
        a.saveShifts(k, l);
    }

    private List<String> texts() {
        a.tab = 0;
        a.render();
        List<String> out = new ArrayList<>();
        walk(a.getWindow().getDecorView(), out);
        return out;
    }

    private static void walk(View v, List<String> out) {
        if (v instanceof TextView) out.add(String.valueOf(((TextView) v).getText()));
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) walk(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void insideANightFromYesterdayItIsNamedForYesterdayAndTodaySaysWhatItIs() {
        TestClock.pin(TestClock.local(2026, Calendar.MAY, 15, 4, 28));   // 04:28, inside the night from yesterday
        Calendar y = (Calendar) a.today().clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        paint(y, 9);                                     // BC: 14:00 to 08:00 the next day
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 3, 0);                          // today: Off
        a.saveShifts(k, l);
        List<String> t = texts();
        assertTrue("the carried night is named for yesterday: " + t, t.contains(Loc.s(R.string.badge_yesterday)));
        assertFalse("and not as today's shift", t.contains(Loc.s(R.string.badge_today)));
        assertTrue("today says what it is: " + t, t.stream().anyMatch(x -> x.startsWith("النهاردة")));
        assertTrue("and names today's own state: " + t,
                t.stream().anyMatch(x -> x.contains(Loc.s(R.string.today_is_fmt).split("%")[0]) && x.contains(MainActivity.KIND_NAME[3])));
    }

    @Test public void afterItHasEndedTodayIsStillSaid() {
        TestClock.pin(TestClock.local(2026, Calendar.MAY, 15, 9, 0));   // 09:00, the night has ended
        Calendar y = (Calendar) a.today().clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        paint(y, 9);
        List<String> t = texts();
        assertTrue("today still says what it is: " + t, t.stream().anyMatch(x -> x.startsWith("النهاردة")));
        assertTrue("and does not claim a shift he does not have: " + t,
                t.stream().anyMatch(x -> x.startsWith("النهاردة") && !x.contains(MainActivity.KIND_NAME[0])));
    }

    @Test public void aDayWithItsOwnShiftIsNamedForToday() {
        paint(a.today(), 0);
        List<String> t = texts();
        assertTrue("today's own shift keeps its own word: " + t,
                t.contains(Loc.s(R.string.badge_today)) || t.contains(Loc.s(R.string.badge_now)));
        assertTrue("and the card names that shift: " + t, t.contains(MainActivity.KIND_NAME[0]));
        assertFalse("once, not again on a line of its own: " + t,
                t.stream().anyMatch(x -> x.startsWith("النهاردة") && x.contains(MainActivity.KIND_NAME[0])));
    }
}
