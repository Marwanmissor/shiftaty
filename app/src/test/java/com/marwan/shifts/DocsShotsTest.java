package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The screenshots the README carries, rendered from the current code so they cannot drift from it again. Not a test
 * of behaviour: it writes the images and fails only if a screen cannot be drawn at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DocsShotsTest {

    /** The family numbers and the file names their pictures take. */
    private static final String[] LOOKS = {"glass", "ink", "emerald", "sand", "amoled", "contrast"};

    @org.junit.Before public void aDayInTheMiddleOfAMonth() {
        // the pictures show one fixed morning, so they change only when a screen does
        TestClock.pin(TestClock.local(2026, java.util.Calendar.MAY, 18, 10, 30));
    }

    @org.junit.After public void real() { TestClock.real(); }

    private static MainActivity look(String loc, int family, int mode) {
        MainActivity a = ShotTest.openLook(loc, family, mode);
        month(a);
        return a;
    }

    /** The default look, screen by screen, in both languages. */
    @Test public void theScreens() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = look(loc, 4, 2);
            for (int t = 0; t < 4; t++) {
                a.tab = t;
                ShotTest.shot(a, "docs-" + new String[]{"day", "calendar", "stats", "tools"}[t] + "-" + lang);
            }
            a.tab = 1;
            a.render();
            java.util.Calendar free = (java.util.Calendar) a.today().clone();
            free.add(java.util.Calendar.DAY_OF_MONTH, 4);
            a.quickEntry(free);
            sheet(a, "docs-add-" + lang);
        }
    }

    /** The six themes: the same morning and the same month, so what differs is the theme. */
    @Test public void theThemes() throws Exception {
        for (int f = 0; f < LOOKS.length; f++) {
            MainActivity a = look("ar-rEG", f, f == 4 || f == 2 ? 2 : 1);
            a.tab = 0;
            ShotTest.shot(a, "docs-theme-" + LOOKS[f] + "-day");
            a.tab = 1;
            ShotTest.shot(a, "docs-theme-" + LOOKS[f] + "-calendar");
        }
    }

    @Test public void theFaithPagesAndTheLock() throws Exception {
        MainActivity a = look("ar-rEG", 4, 2);
        new QuranReader(a).open();
        sheet(a, "docs-quran-ar");
        MainActivity b = look("ar-rEG", 4, 2);
        AzkarReader r = new AzkarReader(b);
        b.sp.edit().putString(Azkar.POS_KEY, Azkar.store(1, 0)).commit();
        r.open();
        sheet(b, "docs-azkar-ar");
        MainActivity c = look("ar-rEG", 4, 2);
        java.lang.reflect.Method gate = AppLock.class.getDeclaredMethod("buildGate");
        gate.setAccessible(true);
        gate.invoke(c.lock);
        sheetless(c, "docs-lock-ar");
    }

    /** A month as a nurse keeps it: two hospitals, free days ahead, one late arrival and one leave behind him. */
    static void month(MainActivity a) {
        ShotTest.seedPrev(a);
        ShotTest.seedPrayer(a);
        ShotTest.seedTargets(a);
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        // the kind and the hospital of each day from the first: D0 is a day shift at the first hospital
        String[] m = {"D0", "N1", "", "D0", "D0", "N1", "", "D0", "N0", "", "D1", "D0", "N1", "", "D0", "D1", "",
                "D0", "N1", "", "D0", "", "N0", "", "D1", "D0", "", "N1", "", "D0", ""};
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        for (int i = 0; i < m.length && !c.after(a.periodEnd()); i++, c.add(java.util.Calendar.DAY_OF_MONTH, 1)) {
            if (m[i].isEmpty()) continue;
            int st = i == 4 ? ShiftStore.ST_LATE : i == 10 ? ShiftStore.ST_LEAVE : 0;
            java.util.List<int[]> l = new java.util.ArrayList<>();
            l.add(new int[]{m[i].charAt(0) == 'D' ? 0 : 1, m[i].charAt(1) - '0', st});
            a.saveShifts(MainActivity.key(c), l);
        }
    }

    private static void sheetless(MainActivity a, String name) throws Exception {
        View v = a.getWindow().getDecorView();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        save(b, name);
    }

    /** A sheet where the phone puts it: over the screen it was opened from, resting on the bottom edge. */
    private static void sheet(MainActivity a, String name) throws Exception {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View s = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        s.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        s.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        s.draw(c);
        c.drawColor(0xA0000000);
        View d = org.robolectric.shadows.ShadowDialog.getLatestDialog().getWindow().getDecorView();
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        d.layout(0, 0, w, d.getMeasuredHeight());
        c.translate(0, h - d.getMeasuredHeight());
        d.draw(c);
        save(b, name);
    }

    private static void save(Bitmap b, String name) throws Exception {
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(ShotTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }
}
