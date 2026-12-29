package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * «ضيف مستشفى تاني» opens a record that its own Save makes. Backing out of that form used to keep the step on the
 * record he never wanted, so the hospital he came from was unreachable and Next refused him until he invented a
 * second hospital. His word: the app asks «متأكد عايز تلغي؟», yes cancels and returns him to the saved hospital, no
 * keeps him in the form he was filling. A back press with nothing unsaved asks nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupCancelFormTest {

    MainActivity a;
    SetupScreen setup;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear()
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12)
                .putBoolean(SetupScreen.K_RUNNING, true)
                .putInt(SetupScreen.K_STEP, 1)
                .putInt(SetupScreen.K_HID, 0).commit();
        a.hidsC = null;
        a.render();
        setup = new SetupScreen(a);
    }

    /** The state «ضيف مستشفى تاني» leaves behind: the saved hospital remembered, a fresh record open. */
    private void openAFreshForm() {
        a.sp.edit().putInt(SetupScreen.K_PREV, 0).putInt(SetupScreen.K_HID, 7).putInt(SetupScreen.K_STEP, 1).commit();
        a.render();
    }

    private static TextView withText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView t = withText(g.getChildAt(i), text);
                if (t != null) return t;
            }
        }
        return null;
    }

    private AlertDialog question() {
        for (Dialog d : ShadowDialog.getShownDialogs())
            if (d instanceof AlertDialog && withText(d.getWindow().getDecorView(), Loc.s(R.string.setup_cancel_title)) != null)
                return (AlertDialog) d;
        return null;
    }

    @Test public void backingOutOfAFreshFormAsksFirst() {
        openAFreshForm();
        setup.back(1);
        assertTrue("the form he never saved asks before it throws his hospital away", question() != null);
    }

    @Test public void yesCancelsAndLandsOnTheSavedHospital() {
        openAFreshForm();
        setup.back(1);
        AlertDialog q = question();
        assertTrue("the question is up", q != null);
        TextView yes = withText(q.getWindow().getDecorView(), Loc.s(R.string.setup_cancel_yes));
        assertTrue("the question has its yes", yes != null);
        yes.performClick();
        assertEquals("he is back on the hospital he came from", 0, a.sp.getInt(SetupScreen.K_HID, -1));
        assertEquals("still on the hospital step", 1, a.sp.getInt(SetupScreen.K_STEP, -1));
        assertTrue("and the form is that hospital's own", withText(a.getWindow().getDecorView(), "صيدناوي") != null);
    }

    @Test public void noKeepsHimInTheForm() {
        openAFreshForm();
        setup.back(1);
        AlertDialog q = question();
        TextView no = withText(q.getWindow().getDecorView(), Loc.s(R.string.setup_cancel_no));
        assertTrue("the question has its no", no != null);
        no.performClick();
        assertEquals("he stays on the record he was filling", 7, a.sp.getInt(SetupScreen.K_HID, -1));
        assertEquals("on the same step", 1, a.sp.getInt(SetupScreen.K_STEP, -1));
    }

    @Test public void aBackPressWithNothingUnsavedAsksNothing() {
        // the saved hospital's own form: stepping back is not a question about work he has already saved
        setup.back(1);
        assertNull("no question for a form he has saved", question());
        assertEquals("and it steps back", 0, a.sp.getInt(SetupScreen.K_STEP, -1));
    }
}
