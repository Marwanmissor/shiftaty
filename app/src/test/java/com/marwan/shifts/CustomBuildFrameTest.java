package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.time.Duration;
import java.util.Calendar;

/**
 * The custom panel as the build draws it, five days selected, both languages. Not a mock: it is opened the way he opens
 * it - the add button on the selection bar, then «تخصيص» under it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CustomBuildFrameTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private View find(View v, String text) {
        if (v instanceof TextView && String.valueOf(((TextView) v).getText()).toString().startsWith(text)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = find(g.getChildAt(i), text);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private void shot(String lang, int theme, String name) throws Exception {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("lang", lang)
                .putInt("themeFam", 0).putInt("themeMode", theme)
                .putBoolean("themeSel", true).putBoolean("themeFam6", true)
                .putString("hids", "0,1").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        MainActivity.applyTheme(a, Selection.of(a).id(a));
        Loc.attach(a);
        a.tab = 1;
        a.render();
        idle();
        Calendar c = (Calendar) a.periodStart().clone();
        a.selMode = true;
        a.selected.clear();
        for (int i = 0; i < 5; i++) { a.selected.add(a.key(c)); c.add(Calendar.DAY_OF_MONTH, 1); }
        a.render();
        idle();
        a.selKind = 1;
        a.selHosp = 0;
        a.bulkDialog();
        idle();
        AlertDialog bulk = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull("the add sheet is up", bulk);
        View custom = find(bulk.getWindow().getDecorView(), Loc.s(R.string.custom_open));
        assertNotNull("the add sheet carries the way into the panel", custom);
        custom.performClick();
        idle();
        AlertDialog panel = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull("the panel is up", panel);
        assertNotNull("and it holds a row per day", a.customChosen);
        DlgShotsTest.shotDialog(panel, name);
    }

    @Test public void arabic() throws Exception { shot("ar", 1, "custom-build-ar"); }

    @Test public void english() throws Exception { shot("en", 1, "custom-build-en"); }

    @Test public void arabicDark() throws Exception { shot("ar", 2, "custom-build-ar-dark"); }

    @Test public void englishDark() throws Exception { shot("en", 2, "custom-build-en-dark"); }
}
