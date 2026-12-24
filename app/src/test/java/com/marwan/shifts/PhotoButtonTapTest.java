package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A thumb that lands beside the photo button does not hide the hospital (the fourth review, item 6).
 *
 * The whole hospital row carried the hide-from-the-grid tap, and the photo button inside it was fourteen dp wide with
 * no fat finger: a tap that missed the camera by a millimetre hid the hospital from the month instead of opening its
 * photo.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoButtonTapTest {

    private static View byDesc(View v, String desc) {
        if (v.getContentDescription() != null && desc.contentEquals(v.getContentDescription())) return v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                View r = byDesc(((ViewGroup) v).getChildAt(i), desc);
                if (r != null) return r;
            }
        return null;
    }

    @Test public void theRowItselfNoLongerHidesTheHospital() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.tab = 1;
        a.render();
        View nameBox = byDesc(a.getWindow().getDecorView(), Loc.s(R.string.cal_hide_hosp));
        assertNotNull("the hospital's name box is on the calendar", nameBox);
        View row = (View) nameBox.getParent();
        assertNotNull("and it sits in the hospital's row", row);
        String before = a.sp.getString("hfilt", "");
        row.performClick();
        assertEquals("a tap on the row does not hide the hospital", before, a.sp.getString("hfilt", ""));
        nameBox.performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("a tap on the name still hides it", a.sp.getString("hfilt", "").length() > before.length());
    }
}
