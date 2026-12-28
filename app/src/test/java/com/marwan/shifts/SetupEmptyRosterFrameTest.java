package com.marwan.shifts;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/**
 * The roster step's guard, as he reads it: «التالي» with no day added asks before it carries an empty roster on. Both
 * languages, so the words and the direction can be looked at rather than described.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SetupEmptyRosterFrameTest {

    private static boolean holds(View v, String text) {
        if (v instanceof TextView && String.valueOf(((TextView) v).getText()).equals(text)) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (holds(g.getChildAt(i), text)) return true;
        }
        return false;
    }

    private static View find(View v, String text) {
        if (v instanceof TextView && String.valueOf(((TextView) v).getText()).equals(text)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = find(g.getChildAt(i), text);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private void shot(String lang, String name) throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        a.sp.edit().clear()
                .putString("lang", lang)
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 2).putInt(SetupScreen.K_HID, 0)
                .commit();
        a.hidsC = null;
        Loc.attach(a);
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View next = find(a.root, Loc.s(R.string.setup_next));
        org.junit.Assert.assertNotNull("the roster step draws «التالي»", next);
        next.performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        org.junit.Assert.assertNotNull("pressing it with no day added asks first", d);
        org.junit.Assert.assertTrue("the question is up, not the next step", holds(d.getWindow().getDecorView(),
                Loc.s(R.string.setup_empty_title)));
        DlgShotsTest.shotDialog(d, name);
    }

    @Test public void arabic() throws Exception { shot("ar", "setup-empty-ar"); }

    @Test public void english() throws Exception { shot("en", "setup-empty-en"); }
}
