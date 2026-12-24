package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * Every chip in the alerts sheet is a switch (his voice note, 24 December): tap to choose, tap again to clear.
 * «مخصص» only ever turned on, so it stayed lit beside «مفيش تنبيه» and the sheet showed two answers at once.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LeadChipToggleTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    private static void walk(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), out);
        }
    }

    private static TextView text(View root, String want) {
        List<View> all = new ArrayList<>();
        walk(root, all);
        for (View v : all) if (v instanceof TextView && want.contentEquals(((TextView) v).getText())) return (TextView) v;
        return null;
    }

    private static List<EditText> fields(View root) {
        List<View> all = new ArrayList<>();
        walk(root, all);
        List<EditText> out = new ArrayList<>();
        for (View v : all) if (v instanceof EditText) out.add((EditText) v);
        return out;
    }

    @Test public void customTurnsOnAndOffAgain() {
        MainActivity a = open();
        a.leadPicker();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        Dialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = d;
        assertNotNull("the picker opened", dlg);
        View root = dlg.getWindow().getDecorView();
        TextView custom = text(root, Loc.s(R.string.lead_custom));
        assertNotNull("«مخصص» is on the sheet", custom);
        List<EditText> f = fields(root);
        assertFalse("its fields start closed", f.isEmpty() || f.get(0).isEnabled());
        custom.performClick();
        assertTrue("one tap opens them", fields(dlg.getWindow().getDecorView()).get(0).isEnabled());
        TextView again = text(dlg.getWindow().getDecorView(), Loc.s(R.string.lead_custom));
        again.performClick();
        assertFalse("and a second tap closes them again", fields(dlg.getWindow().getDecorView()).get(0).isEnabled());
    }

    @Test public void noAlertIsTheOneAnswerWhenItIsOn() {
        MainActivity a = open();
        a.setLeadList(new int[0]);
        a.leadPicker();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        Dialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = d;
        assertNotNull(dlg);
        View root = dlg.getWindow().getDecorView();
        TextView off = text(root, "\u2713\u2002" + Loc.s(R.string.lead_off));
        assertNotNull("«مفيش تنبيه» carries the tick when there is no alert", off);
        off.performClick();
        assertTrue("and tapping it again leaves no alert, rather than choosing something else",
                a.leadList().length == 0);
    }
}
