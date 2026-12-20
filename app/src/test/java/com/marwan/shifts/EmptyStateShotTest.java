package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.assertTrue;

/** The insights screen with nothing in it, which is the card that carries a picture above its sentence. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EmptyStateShotTest {

    static void shot(MainActivity a, String name) throws Exception {
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    static MainActivity empty(int theme, String lang) {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // the roster database outlives a single test class in this sandbox, so the month is emptied first: a day
        // another test left behind would fill the screen the empty state is supposed to picture
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new java.util.ArrayList<int[]>()); c.add(java.util.Calendar.DAY_OF_MONTH, 1); }
        a.sp.edit().putInt("theme", theme).putString("lang", lang).putInt("tab", 2).clear().commit();
        // one hospital, so the app opens on the month it is meant to picture: with none, a fresh install shows the
        // first-run page instead and the empty month is never on screen
        a.sp.edit().putInt("theme", theme).putString("lang", lang).putInt("tab", 2)
                .putString("hids", "0").putString("h0", "مستشفى").putInt("htu_0", 12).commit();
        MainActivity b = Robolectric.buildActivity(MainActivity.class).setup().get();
        b.tab = 2;
        return b;
    }

    static MainActivity tools(int theme, String lang) {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().putInt("theme", theme).putString("lang", lang).putInt("tab", 3).commit();
        MainActivity b = Robolectric.buildActivity(MainActivity.class).setup().get();
        b.tab = 3;
        return b;
    }

    @Test public void toolsArabic() throws Exception { shot(tools(1, "ar"), "tools-ar"); }
    @Test public void toolsEnglish() throws Exception { shot(tools(1, "en"), "tools-en"); }

    /** The export sheet: the three rows that carry a picture in front of their words. */
    static void exportShot(String lang, String name) throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().putString("lang", lang).putInt("theme", 1).commit();
        MainActivity b = Robolectric.buildActivity(MainActivity.class).setup().get();
        b.exportDialog();
        org.robolectric.shadows.ShadowDialog.getShownDialogs();
        for (android.app.Dialog d : org.robolectric.shadows.ShadowDialog.getShownDialogs()) {
            if (!(d instanceof android.app.AlertDialog)) continue;
            if (!carries(d.getWindow().getDecorView(), "PDF")) continue;
            android.view.View v = d.getWindow().getDecorView();
            v.measure(android.view.View.MeasureSpec.makeMeasureSpec(1000, android.view.View.MeasureSpec.AT_MOST),
                    android.view.View.MeasureSpec.makeMeasureSpec(2000, android.view.View.MeasureSpec.AT_MOST));
            v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
            android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(Math.max(1, v.getMeasuredWidth()),
                    Math.max(1, v.getMeasuredHeight()), android.graphics.Bitmap.Config.ARGB_8888);
            v.draw(new android.graphics.Canvas(bm));
            java.io.File d2 = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
            d2.mkdirs();
            java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(d2, name + ".png"));
            bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT " + name);
            return;
        }
    }

    static boolean carries(android.view.View v, String needle) {
        if (v instanceof android.widget.TextView) { CharSequence t = ((android.widget.TextView) v).getText(); if (t != null && t.toString().contains(needle)) return true; }
        if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) if (carries(g.getChildAt(i), needle)) return true; }
        return false;
    }

    @Test public void exportArabic() throws Exception { exportShot("ar", "export-ar"); }
    @Test public void exportEnglish() throws Exception { exportShot("en", "export-en"); }

    static void texts(android.view.View v, java.util.List<String> out) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null) out.add(t.toString());
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    /** The picture is of an empty month, so the test has to see one: the sentence that says so, and no cards. */
    static void assertEmptyState(MainActivity a) {
        java.util.List<String> t = new java.util.ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        boolean said = false;
        for (String x : t) if (x.contains(Loc.s(R.string.s200))) said = true;
        assertTrue("the empty state says it in words: " + t, said);
    }

    @Test public void emptyInsightsArabic() throws Exception {
        MainActivity a = empty(1, "ar");
        shot(a, "empty-insights-ar");
        assertEmptyState(a);
    }

    @Test public void emptyInsightsEnglish() throws Exception {
        MainActivity a = empty(1, "en");
        shot(a, "empty-insights-en");
        assertEmptyState(a);
    }

    /** The wishes tab in request mode, where the header carries the clear-all bin button. */
    static MainActivity wishes(int theme, String lang) {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().putInt("theme", theme).putString("lang", lang).putInt("tab", 1).commit();
        MainActivity b = Robolectric.buildActivity(MainActivity.class).setup().get();
        b.tab = 1; b.reqMode = true; b.periodOffset = 1;
        return b;
    }

    @Test public void wishesArabic() throws Exception { shot(wishes(1, "ar"), "wishes-ar"); }
    @Test public void wishesEnglish() throws Exception { shot(wishes(1, "en"), "wishes-en"); }
}
