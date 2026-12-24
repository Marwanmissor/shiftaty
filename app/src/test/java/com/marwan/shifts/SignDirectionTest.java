package com.marwan.shifts;

import android.text.Layout;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The warning sign belongs at the head of its line. Arabic reads right to left, so a leading sign sits at the right
 * end of the words; left to inherit, the paragraph can come out left to right and the sign lands at the end, which
 * reads as if the warning came last.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SignDirectionTest {

    static Layout layout(MainActivity a, String text, boolean withDirection) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextSize(22);
        t.setGravity(Gravity.RIGHT);
        if (withDirection) Loc.direction(t);
        t.measure(View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.UNSPECIFIED));
        return t.getLayout();
    }

    /** With the line's own direction, an Arabic warning line leads with the sign. */
    @Test public void anArabicWarningLineLeadsWithTheSign() {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        Layout l = layout(a, Loc.warn(Loc.s(R.string.quran_missing)), true);
        assertEquals("the paragraph reads right to left", Layout.DIR_RIGHT_TO_LEFT, l.getParagraphDirection(0));
        assertTrue("and the sign is its first character, at the right end",
                l.getPrimaryHorizontal(0) > l.getPrimaryHorizontal(l.getText().length()));
    }

    /** Left to inherit it can come out the other way, which is what the direction is there to prevent. */
    @Test public void withoutItsOwnDirectionTheSignCanFallToTheEnd() {
        MainActivity a = PerHospitalShotTest.seeded("en");
        Layout l = layout(a, Loc.warn("Two shifts overlap on this day"), false);
        assertEquals("an English line reads left to right", Layout.DIR_LEFT_TO_RIGHT, l.getParagraphDirection(0));
        assertFalse("so its sign is not at the right end", l.getPrimaryHorizontal(0) > l.getPrimaryHorizontal(l.getText().length()));
    }

    /** And no invisible marks are needed to get there: the plain sign leads in an Arabic paragraph. */
    @Test public void theSignNeedsNoInvisibleMarks() {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        assertEquals("\u26a0 ", Loc.warn("x").substring(0, 2));
        Layout l = layout(a, "\u26a0 \u0662\u0660", true);
        assertTrue("a plain sign and Arabic-Indic digits lead with the sign",
                l.getPrimaryHorizontal(0) > l.getPrimaryHorizontal(l.getText().length()));
    }
}
