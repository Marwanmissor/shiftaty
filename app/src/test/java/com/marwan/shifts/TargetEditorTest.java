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
 * Rule 3, decided on 14 December: the count he types is the target and the 12 / 18 / 24 chip only says what one
 * shift is worth. Moving the chip never rewrites the count, on the sheet or on the Settings page, and the two
 * editors give the same result for the same tap. (This test used to pin the opposite: the hours held and the
 * count moved to 8.5. The owner's later decision replaced that behaviour, and the hours field is gone.)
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
        ShotTest.seedTargets(a);          // hospital 1 carries 204 hours on twelve hour units: 17 shifts
        return a;
    }

    @Test public void theCountHeSetStaysWhenHeMovesTheUnitOnTheSheet() {
        MainActivity a = open();
        a.targetDialog(1);
        idle();
        assertEquals("the sheet opens on the seventeen his 204 hours always showed", 17.0,
                Extras.parseNum(a.targetShiftsField.getText().toString()), 0.001);

        TextView p24 = label(a, MainActivity.ar(24) + " " + Loc.s(R.string.target_unit_h));
        assertNotNull("the twenty four pill is on the sheet", p24);
        p24.performClick();
        idle();
        assertEquals("the count does not move under the chip", 17.0,
                Extras.parseNum(a.targetShiftsField.getText().toString()), 0.001);

        TextView save = label(a, Loc.s(R.string.s27));
        assertNotNull("the sheet has its save action", save);
        save.performClick();
        idle();
        assertEquals("the saved target is still seventeen shifts", TargetCount.of(17, 1), a.target(1));
        assertEquals("on twenty four hour units", 24, a.unitOf(1));
    }

    @Test public void theSettingsPageGivesTheSameResultForTheSameTap() {
        MainActivity a = open();
        a.setUnit(1, 24);
        assertEquals("the Settings route: the same seventeen after the same move to twenty four",
                TargetCount.of(17, 1), a.target(1));
        assertEquals(24, a.unitOf(1));
    }

    /** 17 through 12, 18 and 24 and back, in both orders: the count never changes, only what a shift is worth. */
    @Test public void seventeenSurvivesEveryUnit() {
        MainActivity a = open();
        a.setTarget(1, TargetCount.parse("١٧"));
        for (int u : new int[]{18, 24, 12, 24, 18, 12}) {
            a.setUnit(1, u);
            assertEquals("after " + u, TargetCount.of(17, 1), a.target(1));
        }
    }

    /** An «٨٫٥» typed with the Arabic decimal mark is eight and a half, never zero (K-1). */
    @Test public void theArabicDecimalMarkIsAHalfNotZero() {
        MainActivity a = open();
        a.targetDialog(1);
        idle();
        a.targetShiftsField.setText("٨٫٥");
        label(a, Loc.s(R.string.s27)).performClick();
        idle();
        assertEquals(TargetCount.of(17, 2), a.target(1));
    }

    /** Text that is not a count is refused with a word in the box; the saved target stays as it was. */
    @Test public void junkIsRefusedAndNothingChanges() {
        MainActivity a = open();
        a.targetDialog(1);
        idle();
        a.targetShiftsField.setText("abc");
        label(a, Loc.s(R.string.s27)).performClick();
        idle();
        assertNotNull("the box says what is wrong", a.targetShiftsField.getError());
        assertEquals("and the target is untouched", TargetCount.of(17, 1), a.target(1));
    }
}
