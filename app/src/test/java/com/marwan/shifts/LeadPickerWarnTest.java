package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * «تمام» in the custom alert picker closed the sheet and then refused the number, so the warning - the cap, or an
 * alert he already has - was written into a sheet that was already going away. A refusal keeps the sheet open now and
 * says why; a number that is taken closes it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeadPickerWarnTest {

    static List<String> texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
        return out;
    }

    static View findText(View v, String want) {
        if (v instanceof TextView && want.equals(((TextView) v).getText().toString()) && v.hasOnClickListeners()) return v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                View r = findText(((ViewGroup) v).getChildAt(i), want);
                if (r != null) return r;
            }
        return null;
    }

    static List<EditText> fields(View v, List<EditText> out) {
        if (v instanceof EditText) out.add((EditText) v);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) fields(((ViewGroup) v).getChildAt(i), out);
        return out;
    }

    @Test public void aRefusedNumberKeepsTheSheetAndSaysWhy() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.setLeadList(new int[]{60});
        new SettingsScreen(a).showLeadPicker(() -> { });
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull("the picker is up", d);
        View root = d.getWindow().getDecorView();
        View custom = findText(root, Loc.s(R.string.lead_custom));
        assertNotNull("«مخصص» is on the sheet and is a switch", custom);
        custom.performClick();
        assertTrue("the fields open when he asks for «مخصص»", fields(root, new ArrayList<EditText>()).get(0).isEnabled());
        List<EditText> f = fields(root, new ArrayList<EditText>());
        assertTrue("the two fields are there: " + f.size(), f.size() >= 2);
        f.get(0).setText("1");
        f.get(1).setText("0");
        // the button he actually presses: Dlg.Builder draws its own «تمام», and getButton(BUTTON_POSITIVE) is the
        // platform's own button, which this builder never adds. Clicking that one passed while a real phone had no
        // working «تمام» at all, which is the defect this test exists to catch.
        View yes = findText(root, Loc.s(R.string.s23));
        assertNotNull("«تمام» is on the sheet", yes);
        yes.performClick();
        assertTrue("the sheet stays open on a refused number", d.isShowing());
        String want = Loc.f(R.string.lead_exists, Reminder.leadWord(60));

        // the warning carries its own mark before the words, so the line is matched on what it says
        boolean said = false;
        for (String t : texts(root, new ArrayList<String>())) if (t.contains(want)) said = true;
        assertTrue("and says which alert he already has: " + texts(root, new ArrayList<String>()), said);
    }
}
