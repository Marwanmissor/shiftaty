package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The four first-run screens, each rendered full size in both languages and both themes. The steps are reached the
 * way the app reaches them: the running marker and the step number in the preferences, then a render.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SetupShotTest {

    static MainActivity at(int step, String lang, int theme) throws Exception {
        MainActivity a = ShotTest.open(lang, theme, false);
        a.sp.edit().clear()
                .putString("lang", lang).putInt("theme", theme).putBoolean("themeIds", true)
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, step)
                .commit();
        if (step > 1) {
            // the hospital step one makes; the later steps read it
            a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور")
                    .putInt("htu_0", 12).putInt("hc_0", MainActivity.PALETTE[0])
                    .putInt("htl_0", 180).apply();
        }
        a.hidsC = null;
        if (step == 2) {
            // a roster he is part way through, so the days-set line and the pace line have something to say
            a.setTarget(0, TargetCount.parse("17"));
            java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
            for (int i = 0; i < 8; i++) {
                String k = a.key(c);
                java.util.List<int[]> l = a.shiftsOn(k);
                a.putShift(k, l, 0, 0);
                a.saveShifts(k, l);
                c.add(java.util.Calendar.DAY_OF_MONTH, 1);
            }
        }
        a.setupPage = null;
        a.tab = 0;
        UiKit.RTL = !"en".equals(lang);
        a.render();
        return a;
    }

    private void four(int step, String name) throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            for (int theme : new int[]{MainActivity.THEME_LIGHT, MainActivity.THEME_DARK}) {
                MainActivity a = at(step, lang, theme);
                ThemeShotsTest.shot(a, name + "-" + lang + "-" + (theme == MainActivity.THEME_LIGHT ? "light" : "dark"));
            }
        }
    }

    @Test public void step1Intro() throws Exception { four(0, "setup0"); }
    @Test public void step2Hospital() throws Exception { four(1, "setup1"); }
    @Test public void step3Roster() throws Exception { four(2, "setup2"); }

    /** The roster step scrolled to its end, where the days-set line and the pace line sit under the calendar. */
    @Test public void step3RosterBottom() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = at(2, lang, MainActivity.THEME_LIGHT);
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            android.view.View v = a.getWindow().getDecorView();
            int w = v.getWidth() > 0 ? v.getWidth() : 1080, h = v.getHeight() > 0 ? v.getHeight() : 2200;
            v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
            android.widget.ScrollView sv = find(v);
            if (sv != null) { sv.scrollTo(0, 100000); v.draw(new android.graphics.Canvas(android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888))); }
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            v.draw(new android.graphics.Canvas(b));
            java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(ThemeShotsTest.outDir(), "setup2-bottom-" + lang + ".png"));
            b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT setup2-bottom-" + lang);
        }
    }

    static android.widget.ScrollView find(android.view.View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView s = find(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }
    @Test public void step4Alerts() throws Exception { four(3, "setup3"); }
}
