package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * DeepSeek's finding 16: adding a hospital made its record before the editor opened, so backing out left a nameless
 * hospital on Today and Calendar and the empty install stopped being recognised as empty. The record is written by
 * Save now, and these two tests go through the save path rather than a dismiss listener.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AddHospitalCancelTest {

    private static MainActivity empty() {
        MainActivity a = AbsentPayTest.app();
        a.sp.edit().clear().putInt("theme", MainActivity.THEME_LIGHT).commit();
        a.hidsC = null;
        a.render();
        return a;
    }

    private static <T extends View> T find(View v, Class<T> type, String text) {
        if (type.isInstance(v) && (text == null || (v instanceof TextView && text.contentEquals(((TextView) v).getText())))) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T r = find(g.getChildAt(i), type, text);
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void backingOutOfTheEditorWritesNothing() {
        MainActivity a = empty();
        assertTrue("the install starts empty", a.hospitals().isEmpty());
        android.app.AlertDialog d = a.addHospital();
        assertNotNull("the editor opened", d);
        assertTrue("and no record was made for it", a.allHids().isEmpty());
        d.dismiss();
        assertTrue("backing out leaves no hospital behind", a.hospitals().isEmpty());
        assertEquals("and nothing in the list at all", 0, a.allHids().size());
    }

    @Test public void namingItAndSavingMakesExactlyOneHospital() {
        MainActivity a = empty();
        android.app.AlertDialog d = a.addHospital();
        assertNotNull("the editor opened", d);
        View root = d.getWindow().getDecorView();
        EditText name = find(root, EditText.class, null);
        assertNotNull("the name field is there", name);
        name.setText("مستشفى النور");
        TextView save = find(root, TextView.class, Loc.s(R.string.s27));
        assertNotNull("the save button is there", save);
        save.performClick();
        assertEquals("one hospital was made", 1, a.hospitals().size());
        assertEquals("with the name he typed", "مستشفى النور", a.sp.getString("h" + a.hospitals().get(0), ""));
        assertTrue("and it is on the roster he was on", a.sharesRoster(a.hospitals().get(0), a.activeRoster()));
    }
}
