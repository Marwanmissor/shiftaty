package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * AMOLED has one side, and the picker used to offer two.
 *
 * Its day and its night are the same black look, so tapping «نهار» while on it saved a side that drew exactly the
 * screen he was looking at: a control that does nothing. The segment offers only the sides the family has.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AmoledNoDeadDayTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
    }

    static void texts(View v, List<String> out) {
        if (v instanceof TextView && ((TextView) v).getText() != null) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    static List<String> segment(View v) {
        List<String> out = new ArrayList<>();
        texts(v, out);
        return out;
    }

    @Test public void aOneSidedFamilyIsNotOfferedADay() {
        int amoled = -1;
        for (int i = 0; i < UiKit.FAMILIES.length; i++)
            if (UiKit.FAMILIES[i].day == UiKit.FAMILIES[i].night) amoled = i;
        assertTrue("there is a one-sided family to check", amoled >= 0);

        List<String> one = segment(new SettingsScreen(a).modeSegment(new Selection(amoled, Selection.NIGHT)));
        assertFalse("no day is offered on a family that has none: " + one, one.contains(Loc.s(R.string.mode_day)));
        assertTrue("but the night is", one.contains(Loc.s(R.string.mode_night)));
        assertTrue("and following the phone is", one.contains(Loc.s(R.string.mode_follow)));

        List<String> two = segment(new SettingsScreen(a).modeSegment(new Selection(0, Selection.FOLLOW)));
        assertTrue("and a family with two sides still offers both: " + two, two.contains(Loc.s(R.string.mode_day)));
    }
}
