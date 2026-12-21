package com.marwan.shifts;

import android.widget.EditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * The settings fields that take a number refuse letters, keep the rest of the draft, and leave the stored value
 * alone. This is the check the reviewers asked for: it is the field itself, not a shared helper, that is exercised.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class SettingsFieldTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private List<EditText> fields() {
        List<EditText> out = new ArrayList<>();
        collect(a.getWindow().getDecorView(), out);
        return out;
    }

    private void collect(android.view.View v, List<EditText> out) {
        if (v instanceof EditText) { out.add((EditText) v); return; }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    /** The week limit: letters are refused with the reason, and nothing is stored. */
    @Test public void aWeekLimitOfLettersIsRefusedAndNothingIsStored() {
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_ROSTER;   // the page that carries the hospital cards
        a.render();
        double before = a.weekLimitShifts(0);
        EditText target = null;
        for (EditText e : fields()) {
            String hint = e.getHint() == null ? "" : e.getHint().toString();
            if (hint.equals(Loc.s(R.string.week_open))) target = e;
        }
        assertNotNull("the week limit field is on the settings page", target);
        target.setText("abc");
        // the filter reports through the looper, so the reason is read after it has run, not before
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        target.requestFocus();      // the validator runs when the box is left, so the box has to hold the focus
        target.clearFocus();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNotNull("the field says why", target.getError());
        assertEquals("and the stored limit did not move", before, a.weekLimitShifts(0), 0.0001);
    }

    /** The same field with a number is accepted and stored. */
    @Test public void aWeekLimitOfANumberIsStored() {
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_ROSTER;   // the page that carries the hospital cards
        a.render();
        EditText target = null;
        for (EditText e : fields()) {
            String hint = e.getHint() == null ? "" : e.getHint().toString();
            if (hint.equals(Loc.s(R.string.week_open))) target = e;
        }
        assertNotNull(target);
        target.setText("5");
        target.requestFocus();
        target.clearFocus();
        assertNull("no error on a number", target.getError());
        assertEquals("five shifts a week is stored", 5.0, a.weekLimitShifts(0), 0.0001);
    }
}
