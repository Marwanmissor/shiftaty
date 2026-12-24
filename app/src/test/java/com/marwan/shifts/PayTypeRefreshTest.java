package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Changing a hospital's pay type redraws the page (the fourth review, item 5).
 *
 * The note under the pills is drawn from the pay type, and the page was not drawn again after the tap: a monthly
 * salary showed its note only after he left the page and came back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PayTypeRefreshTest {

    private static boolean has(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return true;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (has(((ViewGroup) v).getChildAt(i), text)) return true;
        return false;
    }

    private static TextView pill(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                TextView t = pill(((ViewGroup) v).getChildAt(i), text);
                if (t != null) return t;
            }
        return null;
    }

    @Test public void aMonthlySalaryShowsItsNoteAtOnce() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0").putString("h0", "صيدناوي").commit();
        a.hidsC = null;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.setPayType(0, DataLayer.PAY_SHIFT);   // a shift price to start from, so the salary note has no reason to be there
        a.settingsOpen = true;
        a.render();
        a.settings.page = SettingsScreen.PAGE_ROSTER;
        a.render();
        View root = a.getWindow().getDecorView();
        String note = Loc.s(R.string.htype_salary_note);
        assertTrue("the page starts without the salary note", !has(root, note));
        TextView gov = pill(root, Loc.s(R.string.htype_gov));
        assertTrue("the pay-type pill is on the page", gov != null);
        gov.performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the pay type changed", DataLayer.PAY_SALARY, a.payType(0));
        assertTrue("and the note is on the page without leaving it", has(a.getWindow().getDecorView(), note));
    }
}
