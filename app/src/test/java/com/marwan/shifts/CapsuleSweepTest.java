package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every rounded thing the app draws, checked for the one shape he asked to be rid of: a capsule, the radius at half
 * the height. Not a guess about which file draws it - the radius and the box are read off the view that carries them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CapsuleSweepTest {

    private static void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    /** The corner radius a drawable was built with, or -1 when this is not a rounded box we can read. */
    private static float radiusOf(Drawable d, View v) {
        if (d instanceof GradientDrawable) {
            GradientDrawable g = (GradientDrawable) d;
            float[] rr = g.getCornerRadii();
            if (rr != null && rr.length > 0) return Math.max(rr[0], Math.max(rr[1], rr[2]));
            return g.getCornerRadius();
        }
        if (d instanceof Glass.Surface) return ((Glass.Surface) d).cornerFor(v.getWidth(), v.getHeight());
        if (d instanceof Glass.Accent) return ((Glass.Accent) d).cornerFor(v.getWidth(), v.getHeight());
        if (d instanceof Glass.Soft) return ((Glass.Soft) d).cornerFor(v.getWidth(), v.getHeight());
        return -1;
    }

    private static String label(View v) {
        if (v instanceof TextView) {
            String t = String.valueOf(((TextView) v).getText());
            return t.length() > 18 ? t.substring(0, 18) + "…" : t;
        }
        String cd = v.getContentDescription() == null ? "" : String.valueOf(v.getContentDescription());
        return cd.length() > 18 ? cd.substring(0, 18) + "…" : cd;
    }

    private MainActivity a;
    private void walk(String screen, View v, Map<String, String> out) {
        Drawable bg = v.getBackground();
        float r = bg == null ? -1 : radiusOf(bg, v);
        int h = v.getHeight(), w = v.getWidth();
        if (r > 0 && h > 0 && w > 0) {
            // a capsule: the corner reaches half the short side. 0.85 leaves a 6dp corner on a 20dp chip alone.
            float half = Math.min(w, h) / 2f;
            if (r >= half * 0.85f && Math.min(w, h) >= Glass.dp(10)) {
                String key = screen + " | " + v.getClass().getSimpleName() + " " + w + "x" + h
                        + " r=" + Math.round(r) + "px/" + String.format("%.1f", r / a.getResources().getDisplayMetrics().density) + "dp"
                        + " bg=" + bg.getClass().getSimpleName()
                        + (w == h && r >= half * 0.95f ? " CIRCLE" : " CAPSULE")
                        + " \"" + label(v) + "\" parent=" + (v.getParent() instanceof View
                        ? ((View) v.getParent()).getClass().getSimpleName() + "\"" + label((View) v.getParent()) + "\"" : "-");
                out.putIfAbsent(key, key);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(screen, g.getChildAt(i), out);
        }
    }

    private void save(String name, MainActivity a) {
        try {
            View d = a.getWindow().getDecorView();
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(d.getWidth(), d.getHeight(),
                    android.graphics.Bitmap.Config.ARGB_8888);
            d.draw(new android.graphics.Canvas(b));
            java.io.File dir = new java.io.File("/tmp/shots");
            dir.mkdirs();
            java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(dir, name + ".png"));
            b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
            o.close();
        } catch (Exception e) { System.out.println("SAVE FAILED " + e); }
    }

    private void fit(MainActivity a) {
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        idle();
    }

    @Test public void everyRoundedThingOnEveryScreen() {
        Map<String, String> out = new LinkedHashMap<>();
        MainActivity a = ShotTest.open("ar-rEG", 0, true);
        this.a = a;
        System.out.println("LOOK radiusPill=" + UiKit.skin().m.radiusPill + " radius=" + UiKit.skin().m.radius
                + " radiusSmall=" + UiKit.skin().m.radiusSmall + " ctrlCorner=" + Ctrl.CORNER + " ctrlOn=" + Ctrl.on()
                + " lang=" + Ctrl.LANG);
        ShotTest.seed(a);
        for (int tab = 0; tab < 4; tab++) {
            a.tab = tab;
            a.render();
            idle();
            fit(a);
            walk("tab" + tab, a.getWindow().getDecorView(), out);
        }
        // the calendar with days picked: the selection bar, its chips and the hospital rows only draw then
        a.tab = 1;
        a.selMode = true;
        a.selected.clear();
        java.util.Calendar c0 = (java.util.Calendar) a.periodStart().clone();
        for (int i = 0; i < 4; i++) { a.selected.add(a.key(c0)); c0.add(java.util.Calendar.DAY_OF_MONTH, 2); }
        a.render();
        idle();
        fit(a);
        walk("calendar with a selection", a.getWindow().getDecorView(), out);
        save("cal-selection", a);
        a.selMode = false;
        a.render();
        idle();
        fit(a);
        a.openSettings();
        idle();
        fit(a);
        walk("settings board", a.getWindow().getDecorView(), out);
        for (int p : new int[]{SettingsScreen.PAGE_ROSTER, SettingsScreen.PAGE_ALERTS,
                SettingsScreen.PAGE_LOOK, SettingsScreen.PAGE_BACKUP}) {
            a.settings.page = p;
            a.render();
            idle();
            fit(a);
            walk("settings page " + p, a.getWindow().getDecorView(), out);
        }
        // the first run, four screens
        for (int step = 0; step < SetupScreen.STEPS; step++) {
            a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, step).commit();
            a.render();
            idle();
            fit(a);
            walk("setup step " + step, a.getWindow().getDecorView(), out);
        }
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, false).commit();
        a.render();
        idle();
        fit(a);
        // the sheets: add hospital, the roster list, the delete sheet
        a.addHospital();
        idle();
        for (Dialog d : ShadowDialog.getShownDialogs()) walk("add hospital sheet", d.getWindow().getDecorView(), out);
        a.confirmDeleteRoster(1);
        idle();
        AlertDialog del = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) del = (AlertDialog) d;
        if (del != null) walk("delete roster sheet", del.getWindow().getDecorView(), out);
        for (String line : out.values()) System.out.println("CAP " + line);
        System.out.println("CAP TOTAL " + out.size());
    }
}
