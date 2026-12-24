package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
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
import java.util.List;

/**
 * Today with hospitals and nothing written on them (his voice note, 24 December): «لسه مفيش شفتات» and a button that
 * takes him to the calendar, instead of «أجازة النهاردة», which claims a day off from a roster he has not started.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TodayEmptyShiftsTest {

    private MainActivity open(boolean withShift) {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putInt("htu_0", 12)
                .putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
        if (withShift) {
            String k = a.key(a.today());
            List<int[]> l = new ArrayList<>(a.shiftsOn(k));
            a.putShift(k, l, 1, 0);
            a.saveShifts(k, l);
        }
        a.tab = MainActivity.TAB_TODAY;
        a.render();
        return a;
    }

    private static void walk(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out);
        }
    }

    private static TextView text(View root, String want) {
        List<View> all = new ArrayList<>();
        walk(root, all);
        for (View v : all) if (v instanceof TextView && want.contentEquals(((TextView) v).getText())) return (TextView) v;
        return null;
    }

    @Test public void aRosterWithNoShiftsSaysSoAndOffersTheCalendar() {
        MainActivity a = open(false);
        View root = a.getWindow().getDecorView();
        assertTrue("the roster really has nothing", a.rosterHasNoShifts());
        TextView line = text(root, Loc.s(R.string.today_no_shifts));
        assertNotNull("Today says there are no shifts yet", line);
        TextView go = text(root, Loc.s(R.string.today_add_shifts));
        assertNotNull("and offers the way to the calendar", go);
        assertTrue("the button does something", go.hasOnClickListeners());
        assertNull("and it is not called a day off", text(root, Loc.s(R.string.tc_off)));
        go.performClick();
        assertTrue("the button lands on the calendar", a.tab == MainActivity.TAB_CAL);
    }

    @Test public void onceAShiftExistsTodayIsADayOffAgain() {
        MainActivity a = open(true);
        assertTrue("a shift is recorded, so the roster is not empty", !a.rosterHasNoShifts());
        View root = a.getWindow().getDecorView();
        assertNull("the empty line is gone", text(root, Loc.s(R.string.today_no_shifts)));
    }
}
