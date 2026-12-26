package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import java.util.Calendar;
import java.util.LinkedHashMap;

/**
 * The Tools page and the Today screen as they stand, plus a picture of one proposal: the Quran, the Azkar and the
 * counter beside the counter link that is already there. Pictures only; the proposal exists in this file, not in the
 * app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ToolsAndTodayShotTest {

    /** A month of prayer times for the days on screen, so the strip shows times instead of "none saved". */
    static void prayers(MainActivity a) {
        // the cache is keyed by month and the app asks for the month it is drawing, so the fixture files each day
        // under its own month: a literal "2026-12" made this test pass only while the real month was December 2026
        java.util.Map<String, LinkedHashMap<String, String[]>> byMonth = new java.util.LinkedHashMap<>();
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            String k = MainActivity.key(c);
            String[] v = new String[Prayer.KEY.length];
            // the five times in Prayer.KEY order (Fajr, Dhuhr, Asr, Maghrib, Isha): the fixture used to carry a
            // sunrise slot the app has no name for, so the widget printed «الظهر» against an AM sunrise time
            String[] clock = {"05:12", "12:04", "15:19", "17:57", "19:21"};
            for (int i = 0; i < v.length; i++) v[i] = clock[i % clock.length];
            String mk = Sync.monthKey(c);
            LinkedHashMap<String, String[]> m = byMonth.get(mk);
            if (m == null) { m = new LinkedHashMap<>(); byMonth.put(mk, m); }
            m.put(k, v);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        for (java.util.Map.Entry<String, LinkedHashMap<String, String[]>> e : byMonth.entrySet())
            PrayerCache.save(a.sp, e.getKey(), e.getValue());
        a.sp.edit().putString(PrayerCache.K_UPDATED,
                Sync.monthKey(a.periodStart()) + "-20 04:10").commit();
    }

    @Test public void tools() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = PerHospitalShotTest.seeded(lang);
            prayers(a);
            a.tab = 3;
            EmptyStateShotTest.shot(a, "tools-" + lang);
            MainActivity b = PerHospitalShotTest.seeded(lang);
            prayers(b);
            b.tab = 3;
            PerHospitalShotTest.shotBottom(b, "tools-bottom-" + lang);
        }
    }

    /**
     * The Tools page brought in the way the app brings it in: MainActivity.render() enters every direct child of the
     * page root, and the page enters some of its own children too. Drawn after the animations have finished, so a tile
     * that was left at zero shows up as the blank hole he photographed.
     */
    @Test public void toolsReveal() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = PerHospitalShotTest.seeded(lang);
            prayers(a);
            a.tab = 3;
            a.animNext = true;
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
            LinearLayout root = a.root;
            for (int i = 0; i < root.getChildCount(); i++) {
                View v = root.getChildAt(i);
                org.junit.Assert.assertEquals("page child " + i + " left invisible", 1f, v.getAlpha(), 0.01f);
            }
            PerHospitalShotTest.scrollBottom(a.getWindow().getDecorView());
            draw(a, "tools-reveal-" + lang);
        }
    }

    /** The window as it stands, drawn as it is: no re-render, which would throw the revealed state away. */
    static void draw(MainActivity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        int w = decor.getWidth() > 0 ? decor.getWidth() : 1080;
        int h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        decor.draw(new android.graphics.Canvas(b));
        java.io.File dir = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(dir, name + ".png"));
        b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    @Test public void todayWithPrayers() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = PerHospitalShotTest.seeded(lang);
            prayers(a);
            a.tab = 0;
            EmptyStateShotTest.shot(a, "today-prayer-" + lang);
        }
    }

    /**
     * A fresh install with no hospital at all: what Day and Calendar show before he adds his first one. Same activity
     * as every other render, with the hospital list emptied, which is the state a clean install now starts in.
     */
    @Test public void emptyDay() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = PerHospitalShotTest.seeded(lang);
            a.sp.edit().putString("hids", "").remove("h0").remove("h1").commit();
            a.hidsC = null;
            prayers(a);
            a.tab = 0;
            EmptyStateShotTest.shot(a, "empty-day-" + lang);
            MainActivity b = PerHospitalShotTest.seeded(lang);
            b.sp.edit().putString("hids", "").remove("h0").remove("h1").commit();
            b.hidsC = null;
            prayers(b);
            b.tab = 1;
            EmptyStateShotTest.shot(b, "empty-cal-" + lang);
        }
    }

    /** The proposal, drawn over the real screen: the same link the counter has, twice more beside it. */
    @Test public void proposal() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = PerHospitalShotTest.seeded(lang);
            prayers(a);
            a.tab = 0;
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            View decor = a.getWindow().getDecorView();
            int w = decor.getWidth() > 0 ? decor.getWidth() : 1080;
            int h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            String tasbih = Loc.s(R.string.track_tasbih);
            View btn = byDesc(decor, tasbih);
            if (btn == null) { System.out.println("PROPOSAL no tasbih button"); return; }
            ViewGroup parent = (ViewGroup) btn.getParent();
            int at = parent.indexOfChild(btn);
            parent.removeView(btn);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.addView(link(a, Glyphs.BOOK, Loc.s(R.string.tools_quran)));
            row.addView(link(a, Glyphs.DOC, Loc.s(R.string.tools_azkar)));
            row.addView(link(a, Glyphs.BEADS, tasbih));
            parent.addView(row, at);
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            // drawn here rather than through shot(): shot() re-renders the screen, which would throw the mock away
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            decor.draw(new android.graphics.Canvas(b));
            java.io.File dir = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
            dir.mkdirs();
            java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(dir, "proposal-" + lang + ".png"));
            b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT proposal-" + lang);
        }
    }

    /** One link in the same shape as the counter's own: a small cyan glyph and its word. */
    static View link(MainActivity a, int glyph, String word) {
        LinearLayout b = new LinearLayout(a);
        b.setGravity(android.view.Gravity.CENTER_VERTICAL);
        b.setPadding(a.dp(8), a.dp(4), a.dp(8), a.dp(4));
        b.addView(new Glyphs.Icon(a, glyph, UiKit.skin().cyan), new LinearLayout.LayoutParams(a.dp(16), a.dp(16)));
        TextView t = a.tv(word, 12, UiKit.skin().cyan, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginStart(a.dp(4));
        b.addView(t, lp);
        return b;
    }

    static View byDesc(View v, String desc) {
        if (desc.equals(String.valueOf(v.getContentDescription()))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byDesc(g.getChildAt(i), desc);
                if (r != null) return r;
            }
        }
        return null;
    }
}
