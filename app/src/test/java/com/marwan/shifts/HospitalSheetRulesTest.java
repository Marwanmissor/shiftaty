package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The Add-hospital sheet cannot save a value it should not. A blank name, a name another hospital in the same roster
 * already has, and a target that is not a count are all refused in the sheet, with the reason on the field, and
 * nothing is written. «٨٫٥» typed on the digits pad saves as eight and a half, never as zero.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class HospitalSheetRulesTest {

    private MainActivity a;

    private MainActivity app() {
        if (a == null) {
            a = Robolectric.buildActivity(MainActivity.class).setup().get();
            a.sp.edit().clear().putString("hids", "0,1")
                    .putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                    .putInt("htu_0", 12).putInt("htu_1", 12).apply();
            a.hidsC = null;
        }
        return a;
    }

    /** The sheet's own views, found the way the user meets them: the fields in order and the Save row. */
    private AlertDialog open(int hid, EditText[][] fields, TextView[] save) {
        MainActivity a = app();
        if (a.settings == null) { a.openSettings(); }
        AlertDialog d = a.settings.editHospital(hid);
        java.util.List<EditText> es = new java.util.ArrayList<>();
        collect(d.getWindow().getDecorView(), es);
        fields[0] = es.toArray(new EditText[0]);
        save[0] = text(d.getWindow().getDecorView(), Loc.s(R.string.s27));
        return d;
    }

    @Test public void aBlankNameIsRefusedAndNothingIsWritten() {
        EditText[][] f = new EditText[1][];
        TextView[] save = new TextView[1];
        AlertDialog d = open(0, f, save);
        f[0][0].setText("");
        save[0].performClick();
        assertTrue("the sheet stays open", d.isShowing());
        assertNotNull("the field says why", f[0][0].getError());
        assertEquals("the saved name is untouched", "مستشفى أ", a.sp.getString("h0", ""));
    }

    @Test public void aNameAnotherHospitalAlreadyHasIsRefused() {
        EditText[][] f = new EditText[1][];
        TextView[] save = new TextView[1];
        AlertDialog d = open(0, f, save);
        f[0][0].setText("مستشفى ب");
        save[0].performClick();
        assertTrue(d.isShowing());
        assertNotNull(f[0][0].getError());
        assertEquals("مستشفى أ", a.sp.getString("h0", ""));
    }

    @Test public void aTargetThatIsNotACountIsRefusedAndTheOldOneStays() {
        MainActivity a = app();
        a.setTarget(0, TargetCount.parse("17"));
        EditText[][] f = new EditText[1][];
        TextView[] save = new TextView[1];
        AlertDialog d = open(0, f, save);
        EditText target = f[0][f[0].length - 1];
        target.setText("سبعة");
        // since the numeric filter (item 8) a letter cannot sit in the target field at all: it is dropped as it
        // arrives, the field says why, and Save is left with the old value rather than a zero
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNotNull("the field says why the letters did not land", target.getError());
        assertEquals("and the number he had is still in it", a.ar(17), target.getText().toString());
        save[0].performClick();
        assertTrue("the sheet stays open", d.isShowing());
        assertEquals("the saved target did not move", 17.0, a.target(0).value(), 0.0001);
    }

    @Test public void theArabicCommaSavesAsEightAndAHalf() {
        MainActivity a = app();
        EditText[][] f = new EditText[1][];
        TextView[] save = new TextView[1];
        AlertDialog d = open(0, f, save);
        f[0][0].setText("مستشفى أ");
        EditText target = f[0][f[0].length - 1];
        target.setText("٨٫٥");
        save[0].performClick();
        assertEquals("eight and a half is saved as itself", 8.5, a.target(0).value(), 0.0001);
    }

    private void collect(View v, java.util.List<EditText> out) {
        if (v instanceof EditText) out.add((EditText) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private TextView text(View v, String label) {
        if (v instanceof TextView && label.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView hit = text(g.getChildAt(i), label);
                if (hit != null) return hit;
            }
        }
        return null;
    }
}
