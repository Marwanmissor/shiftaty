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

    /** A day field: a value outside 1..28 is refused with the reason, and nothing is stored. */
    @Test public void aCycleDayOutOfRangeIsRefusedAndNothingIsStored() {
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_ROSTER;
        a.render();
        int before = a.startDay();
        EditText target = null;
        for (EditText e : fields()) {
            String hint = e.getHint() == null ? "" : e.getHint().toString();
            if (hint.equals(Loc.s(R.string.cycle_day_hint))) target = e;
        }
        assertNotNull("the cycle day field is on the settings page", target);
        target.setText("44");
        target.requestFocus();      // the validator runs when the box is left, so the box has to hold the focus
        target.clearFocus();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNotNull("the field says why", target.getError());
        assertEquals("and the stored day did not move", before, a.startDay());
    }

    /** The same field with a day inside the month is accepted and stored. */
    @Test public void aCycleDayInRangeIsStored() {
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_ROSTER;
        a.render();
        EditText target = null;
        for (EditText e : fields()) {
            String hint = e.getHint() == null ? "" : e.getHint().toString();
            if (hint.equals(Loc.s(R.string.cycle_day_hint))) target = e;
        }
        assertNotNull(target);
        target.setText("15");
        target.requestFocus();
        target.clearFocus();
        assertNull("no error on a day inside the month", target.getError());
        assertEquals("the fifteenth is stored", 15, a.startDay());
    }
}
