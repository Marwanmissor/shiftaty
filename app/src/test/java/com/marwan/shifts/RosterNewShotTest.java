package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/**
 * The new-roster sheet, rendered in both languages so it can be looked at without a phone: the hospitals already on
 * the phone, each with its shifts and its target, and the question that follows about the roster they came from.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterNewShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    static File outDir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    static AlertDialog find(String needle) {
        java.util.List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        for (int i = all.size() - 1; i >= 0; i--) {
            android.app.Dialog d = all.get(i);
            if (!(d instanceof AlertDialog)) continue;
            if (carries(d.getWindow().getDecorView(), needle)) return (AlertDialog) d;
        }
        return null;
    }

    static boolean carries(View v, String needle) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (carries(g.getChildAt(i), needle)) return true;
        }
        return false;
    }

    /** Taps the row whose text starts with this marker and carries this name, so the render shows a ticked row. */
    static void click(View v, String marker, String name) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().startsWith(marker) && t.toString().contains(name)) { v.performClick(); return; }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) click(g.getChildAt(i), marker, name);
        }
    }

    static void shot(AlertDialog d, String name) throws Exception {
        if (d == null) { System.out.println("SHOT " + name + " MISSING"); return; }
        View v = d.getWindow().getDecorView();
        int w = 1080, h = 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int vw = Math.max(1, v.getMeasuredWidth()), vh = Math.max(1, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + vw + "x" + vh);
    }

    static void run(String lang, int theme) throws Exception {
        MainActivity a = ShotTest.open(lang, theme, true);
        UiKit.applyTheme(a, theme);
        a.sp.edit().putInt("htu_0", 12).putInt("htu_1", 12).putInt("htu_2", 12)
                .putString("hsl_0", "17/1").putString("hsl_1", "21/1").putString("hsl_2", "15/1")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        a.newRoster();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        String tag = lang + (theme == MainActivity.THEME_DARK ? "-dark" : "-light");
        AlertDialog sheet = find(Loc.s(R.string.roster_new));
        click(sheet == null ? null : sheet.getWindow().getDecorView(), "\u25CB ", "ar".equals(lang) ? "الجوي" : "Air Force");
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(sheet, "newroster-" + tag);
        a.makeRoster(Arrays.asList(0));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(find(Loc.s(R.string.roster_off_prev)), "newroster-ask-" + tag);
    }

    @Test public void arabicLight() throws Exception { run("ar", MainActivity.THEME_LIGHT); }
    @Test public void arabicDark() throws Exception { run("ar", MainActivity.THEME_DARK); }
    @Test public void englishLight() throws Exception { run("en", MainActivity.THEME_LIGHT); }
    @Test public void englishDark() throws Exception { run("en", MainActivity.THEME_DARK); }
}
