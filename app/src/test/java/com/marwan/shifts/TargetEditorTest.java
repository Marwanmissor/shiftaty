package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * His own acceptance case for the target sheet, in his words: the hours hold 204 and he moves the shift-hours
 * selector from 12 to 24, the 204 hours stay and the count reads eight and a half. Whichever of the two fields he
 * touched last is the input and the other follows, so hours he typed are never rescaled under him.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TargetEditorTest {

    static void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2)); }

    static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    static List<View> all(View v) { List<View> out = new ArrayList<>(); collect(v, out); return out; }

    /** A label on the open target sheet, found by the words on it. */
    static TextView label(MainActivity a, String text) {
        SheetFragment f = (SheetFragment) a.getFragmentManager().findFragmentByTag(SheetFragment.TAG);
        assertNotNull("the target sheet is on screen", f);
        assertNotNull(f.getDialog());
        for (View v : all(f.getDialog().getWindow().getDecorView())) {
            if (v instanceof TextView && text.equals(((TextView) v).getText().toString())) return (TextView) v;
        }
        return null;
    }

    static MainActivity open() {
        MainActivity a = ShotTest.open("ar", 1, true);
        ShotTest.seedTargets(a);          // hospital 1 carries 204 hours on twelve hour units
        return a;
    }

    @Test public void theHoursHeTypedStayWhenHeMovesTheUnitToTwentyFour() {
        MainActivity a = open();
        a.targetDialog(1);
        idle();
        assertEquals("the hours field opens on the 204 he set", 204.0,
                Extras.parseNum(a.targetHoursField.getText().toString()), 0.001);
        assertEquals("with the count that follows from twelve hour units", 17.0,
                Extras.parseNum(a.targetShiftsField.getText().toString()), 0.001);

        TextView p24 = label(a, MainActivity.ar(24) + Loc.s(R.string.target_unit_h));
        assertNotNull("the twenty four pill is on the sheet", p24);
        p24.performClick();
        idle();

        assertEquals("the hours stay at 204", 204.0,
                Extras.parseNum(a.targetHoursField.getText().toString()), 0.001);
        assertEquals("and the count becomes eight and a half", 8.5,
                Extras.parseNum(a.targetShiftsField.getText().toString()), 0.001);

        TextView save = label(a, Loc.s(R.string.s27));
        assertNotNull("the sheet has its save action", save);
        save.performClick();
        idle();
        assertEquals("the saved target is still 204 hours", 204, a.hTarget(1));
        assertEquals("on twenty four hour units", 24, a.sp.getInt("htu_1", 12));
        assertEquals("which is eight and a half shifts", 8.5, DataLayer.unitsOf(204, 24), 0.001);
    }
}
