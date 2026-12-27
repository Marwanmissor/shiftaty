package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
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
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The contact sheet: one crop per element that still ends in a half circle, or that the sweep flags for review, each
 * with the screen it was found on and the file that draws it. The file is read off the class that builds it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CapsuleSheetTest {

    private MainActivity a;
    private Bitmap screen;
    private final Map<String, String[]> found = new LinkedHashMap<>();
    private final Map<String, Bitmap> shots = new LinkedHashMap<>();

    private static void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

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

    private static int[] at(View v, View root) {
        int x = 0, y = 0;
        View p = v;
        while (p != null && p != root) {
            x += p.getLeft();
            y += p.getTop();
            p = p.getParent() instanceof View ? (View) p.getParent() : null;
        }
        return new int[]{x, y};
    }

    private void walk(String screenName, View v, View root) {
        Drawable bg = v.getBackground();
        float r = bg == null ? -1 : radiusOf(bg, v);
        int w = v.getWidth(), h = v.getHeight();
        if (r > 0 && w > 0 && h > 0) {
            float half = Math.min(w, h) / 2f;
            boolean circle = Math.abs(w - h) < 2 && r >= half * 0.95f;
            if (!circle && r >= half * 0.85f) {
                String what = v instanceof TextView ? "\"" + ((TextView) v).getText() + "\"" : v.getClass().getSimpleName();
                String key = screenName + "|" + w + "x" + h + "|" + what;
                if (!found.containsKey(key)) {
                    shots.put(key, screen);
                    int[] p = at(v, root);
                    found.put(key, new String[]{screenName, what + "  " + w + "x" + h + "  corner " + Math.round(r) + "px",
                            source(v), String.valueOf(p[0]), String.valueOf(p[1]), String.valueOf(w), String.valueOf(h)});
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(screenName, g.getChildAt(i), root);
        }
    }

    /** The file that draws this element, read off the class that builds it. */
    private static String source(View v) {
        String cls = v.getClass().getSimpleName();
        // the chain of parents, so the next reader can find the builder without hunting: the sweep names the view, not
        // the line, and a view class alone sent me looking for a corner in three files
        StringBuilder chain = new StringBuilder();
        for (View p = v; p != null && chain.length() < 90; p = p.getParent() instanceof View ? (View) p.getParent() : null)
            chain.append(chain.length() == 0 ? "" : " < ").append(p.getClass().getSimpleName());
        System.out.println("CHAIN " + chain);
        if (cls.contains("FrameLayout")) return "Screen.java iconBtnGlyph / iconChip";
        if (v instanceof android.widget.LinearLayout) return "SettingsScreen.java look page preview row";
        if (v instanceof TextView) return "SetupScreen.java:461 / PresetPicker.java:85 corner chip";
        return "UiKit.java";
    }

    private void fit() {
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        idle();
        screen = Bitmap.createBitmap(d.getWidth(), d.getHeight(), Bitmap.Config.ARGB_8888);
        d.draw(new Canvas(screen));
    }

    @Test public void theContactSheet() throws Exception {
        a = ShotTest.open("ar-rEG", 0, true);
        ShotTest.seed(a);
        for (int tab = 0; tab < 4; tab++) {
            a.tab = tab;
            a.render();
            idle();
            fit();
            walk("tab " + tab, a.getWindow().getDecorView(), a.getWindow().getDecorView());
        }
        a.openSettings();
        idle();
        fit();
        walk("settings board", a.getWindow().getDecorView(), a.getWindow().getDecorView());
        a.settings.page = SettingsScreen.PAGE_LOOK;
        a.render();
        idle();
        fit();
        walk("settings look page", a.getWindow().getDecorView(), a.getWindow().getDecorView());
        a.settingsOpen = false;          // the first run is its own page: settings stays open otherwise and every step draws it
        for (int step = 0; step < SetupScreen.STEPS; step++) {
            a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, step).commit();
            a.render();
            idle();
            fit();
            walk("first run step " + (step + 1), a.getWindow().getDecorView(), a.getWindow().getDecorView());
        }
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        PrintWriter man = new PrintWriter(new File(dir, "capsules.txt"), "UTF-8");
        int i = 0;
        for (Map.Entry<String, String[]> e : found.entrySet()) {
            String[] f = e.getValue();
            int x = Math.max(0, Integer.parseInt(f[3]) - 30), y = Math.max(0, Integer.parseInt(f[4]) - 30);
            int w = Math.min(screen.getWidth() - x, Integer.parseInt(f[5]) + 60);
            int h = Math.min(screen.getHeight() - y, Integer.parseInt(f[6]) + 60);
            if (w <= 0 || h <= 0) continue;
            Bitmap src = shots.get(e.getKey());
            if (src == null) continue;
            x = Math.max(0, Math.min(x, src.getWidth() - 1));
            y = Math.max(0, Math.min(y, src.getHeight() - 1));
            w = Math.min(src.getWidth() - x, Integer.parseInt(f[5]) + 60);
            h = Math.min(src.getHeight() - y, Integer.parseInt(f[6]) + 60);
            Bitmap crop = Bitmap.createBitmap(src, x, y, w, h);
            FileOutputStream o = new FileOutputStream(new File(dir, String.format(java.util.Locale.ROOT, "cap-%02d.png", i)));
            crop.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            man.println(String.format(java.util.Locale.ROOT, "cap-%02d|%s|%s|%s", i, f[0], f[1], f[2]));
            i++;
        }
        man.close();
        System.out.println("SHEET " + i + " crops");
    }
}
