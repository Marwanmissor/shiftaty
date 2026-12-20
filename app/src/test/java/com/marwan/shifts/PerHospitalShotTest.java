package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The shift-type counts as they are printed for a man with two hospitals and a month that holds a day shift, a night,
 * an A and a B at the first hospital and an X at the second. Used for the before-and-after picture of the per-hospital
 * lines; the assertions live in InsightsCardTest.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h2000dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PerHospitalShotTest {

    static MainActivity seeded(String lang) {
        // the activity is opened in the language under test from the start: opening an Arabic one first leaves the
        // static language state Arabic, and a picture of "English" then carries Arabic tab labels
        MainActivity a = ShotTest.open(lang, 1, false);
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12).putString("rate", "400")
                .putString("lang", lang).putInt("theme", 1).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        int[][] plan = {{0, 0}, {1, 0}, {5, 0}, {6, 0}, {2, 1}};
        for (int i = 0; i < plan.length; i++) {
            Calendar d = (Calendar) a.periodStart().clone();
            d.add(Calendar.DAY_OF_MONTH, 9 + i);
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(new int[][]{{plan[i][0], plan[i][1], 0, 0}})));
        }
        // the harness keeps the RTL layout direction it was built with whatever the language, so an English picture
        // has to say so: without this every English render here is really an Arabic layout with English words
        // set both ways: the flag is static, so a test that only ever turned it off would leave the next one LTR
        UiKit.RTL = !"en".equals(lang);
        a.getWindow().getDecorView().setLayoutDirection(UiKit.RTL
                ? android.view.View.LAYOUT_DIRECTION_RTL : android.view.View.LAYOUT_DIRECTION_LTR);
        a.tab = 2;
        return a;
    }

    static void scrollBottom(android.view.View v) {
        if (v instanceof android.widget.ScrollView) {
            android.widget.ScrollView sc = (android.widget.ScrollView) v;
            if (sc.getChildCount() > 0) sc.scrollTo(0, sc.getChildAt(0).getHeight());
            return;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) scrollBottom(g.getChildAt(i));
        }
    }

    /** The same capture as the other shot tests, scrolled to the foot: the type counts sit in the last card. */
    static void shotBottom(MainActivity a, String name) throws Exception {
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        android.view.View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        scrollBottom(v);
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        v.draw(new android.graphics.Canvas(b));
        java.io.File d = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(d, name + ".png"));
        b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    @Test public void arabic() throws Exception { shotBottom(seeded("ar"), "perhosp-ar"); }

    @Test public void english() throws Exception { shotBottom(seeded("en"), "perhosp-en"); }

    /** The calendar tab carries both controls he touches most: the segmented control at the top, the tab bar below. */
    static void calendar(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        a.tab = 1;
        EmptyStateShotTest.shot(a, name);
    }

    /** The same month with a second track under the first hospital, which is what the place totals have to add up. */
    static void withTrack(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        int t = a.addTrack(0);
        if (t > 0) {
            Calendar d = (Calendar) a.periodStart().clone();
            d.add(Calendar.DAY_OF_MONTH, 15);
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(new int[][]{{0, t, 0, 0}})));
        }
        a.tab = 2;
        shotBottom(a, name);
    }

    /** The same screen at the largest font Android offers, which is where a fixed width or a single line breaks. */
    static void bigFont(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        android.content.res.Configuration cfg = new android.content.res.Configuration(a.getResources().getConfiguration());
        cfg.fontScale = 1.3f;
        a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
        a.tab = 2;
        shotBottom(a, name);
    }

    @Test public void bigFontArabic() throws Exception { bigFont("ar", "big-ar"); }

    @Test public void bigFontEnglish() throws Exception { bigFont("en", "big-en"); }

    /** The Today screen with a two-track hospital: the row list the double listing showed up in. */
    static void todayTrack(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        int t = a.addTrack(0);
        if (t > 0) {
            Calendar d = (Calendar) a.periodStart().clone();
            d.add(Calendar.DAY_OF_MONTH, 15);
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(new int[][]{{0, t, 0, 0}})));
        }
        a.tab = 0;
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void todayTrackArabic() throws Exception { todayTrack("ar", "today-track-ar"); }

    @Test public void todayTrackEnglish() throws Exception { todayTrack("en", "today-track-en"); }

    @Test public void trackArabic() throws Exception { withTrack("ar", "track-ar"); }

    @Test public void trackEnglish() throws Exception { withTrack("en", "track-en"); }

    /** One day carrying a D and an X: they overlap, so the calendar marks the day and the Today row says why. */
    static void clash(String lang, String name, int tab) throws Exception {
        MainActivity a = seeded(lang);
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, 15);
        a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(
                new int[][]{{0, 0, 0, 0}, {2, 0, 0, 0}})));
        // and the same pair on today, for the Today row
        a.db().putRaw("d_" + a.key(a.today()), ShiftStore.encode(Arrays.asList(
                new int[][]{{0, 0, 0, 0}, {2, 0, 0, 0}})));
        a.tab = tab;
        EmptyStateShotTest.shot(a, name);
    }

    /** A cycle that holds three leave days and no shift: the card has to speak without a figure to head. */
    static void leaveCard(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        // the seeded roster is cleared first: a cycle that also holds worked shifts is not the picture being asked for
        Calendar clear = (Calendar) a.periodStart().clone();
        while (!clear.after(a.periodEnd())) { a.saveShifts(a.key(clear), new ArrayList<int[]>()); clear.add(Calendar.DAY_OF_MONTH, 1); }
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 3; i++) {
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(
                    new int[][]{{3, 0, ShiftStore.ST_LEAVE, 0}})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        a.tab = 2;
        shotBottom(a, name);
    }

    @Test public void leaveCardArabic() throws Exception { leaveCard("ar", "leave-card-ar"); }

    @Test public void leaveCardEnglish() throws Exception { leaveCard("en", "leave-card-en"); }

    @Test public void clashCalendarArabic() throws Exception { clash("ar", "clash-cal-ar", 1); }

    @Test public void clashCalendarEnglish() throws Exception { clash("en", "clash-cal-en", 1); }

    @Test public void clashTodayArabic() throws Exception { clash("ar", "clash-today-ar", 0); }

    @Test public void clashTodayEnglish() throws Exception { clash("en", "clash-today-en", 0); }

    @Test public void calendarArabic() throws Exception { calendar("ar", "dir-ar"); }

    @Test public void calendarEnglish() throws Exception { calendar("en", "dir-en"); }
}
