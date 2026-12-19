package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Draws the Quran reader, the About sheet and the Tools page off-device so they can be looked at. Test-only, like
 * ShotTest and ExportShotTest; writes into -Dshots.dir.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuranShotTest {

    /** The sheet is 94% of the screen wide, which is what these dialogs are laid out at. */
    static void sheet(LinearLayout v, String name, boolean dark) throws Exception {
        int w = (int) (411 * 3 * 0.94f);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        v.layout(0, 0, w, v.getMeasuredHeight());
        Bitmap bm = Bitmap.createBitmap(w, Math.max(1, v.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        c.drawColor(dark ? Color.BLACK : Color.WHITE);
        v.draw(c);
        ExportShotTest.png(bm, name);
    }

    @Test public void rendersTheSurahListAndAnAyahPage() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = ShotTest.open(loc, 0, true);
            a.sp.edit().remove(Quran.POS_KEY).commit();
            sheet(new QuranReader(a).build(), "quran-list-" + lang + ".png", true);

            // the last place he was: Al-Baqarah, the Ayat al-Kursi
            a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 255)).commit();
            sheet(new QuranReader(a).build(), "quran-ayah-" + lang + ".png", true);

            // the end of the longest surah: the same case, on the other reader
            a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 286)).commit();
            sheet(new QuranReader(a).build(), "quran-end-" + lang + ".png", true);

            sheet(new SettingsScreen(a).aboutView(), "quran-about-" + lang + ".png", true);
        }
    }

    @Test public void rendersTheAzkarReader() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = ShotTest.open(loc, 0, true);
            a.sp.edit().remove(Azkar.POS_KEY).commit();
            sheet(new AzkarReader(a).build(), "azkar-list-" + lang + ".png", true);

            // the first chapter, from its first dhikr, as the book prints it
            a.sp.edit().putString(Azkar.POS_KEY, Azkar.store(1, 0)).commit();
            sheet(new AzkarReader(a).build(), "azkar-dhikr-" + lang + ".png", true);

            // the end of a long chapter, where the last line has to come to rest clear of the credit:
            // this is the case that used to run under the footer and be cut in half
            a.sp.edit().putString(Azkar.POS_KEY, Azkar.store(28, 12)).commit();
            sheet(new AzkarReader(a).build(), "azkar-end-" + lang + ".png", true);

            sheet(new SettingsScreen(a).aboutView(), "azkar-about-" + lang + ".png", true);
        }
    }

    /**
     * The phone with its text turned up: the calendar cells, the tab bar and the day screen at 1.3x and 2x, which
     * is where a fixed height clips. Robolectric takes the scale through the configuration, then the activity is
     * rebuilt the way the phone rebuilds it.
     */
    @Test public void rendersWithLargeText() throws Exception {
        for (float fs : new float[]{1.3f, 2.0f}) {
            MainActivity a = ShotTest.open("ar", 1);
            ShotTest.seed(a);
            android.content.res.Resources res = RuntimeEnvironment.getApplication().getResources();
            android.content.res.Configuration c = new android.content.res.Configuration(res.getConfiguration());
            c.fontScale = fs;
            res.updateConfiguration(c, res.getDisplayMetrics());
            a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            a.tab = 0;
            ShotTest.shot(a, "font" + (int) (fs * 10) + "-today");
            a.tab = 1;
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            ShotTest.shot(a, "font" + (int) (fs * 10) + "-calendar");
            // the cell has to be tall enough for every line it holds: at 2x the hospital's number line was the
            // one that fell outside the cell and showed as a cut sliver at its edge
            int rows = 0, cells = 0, worst = 0;
            for (android.view.ViewGroup row : rowsOf(a.getWindow().getDecorView())) {
                rows++;
                for (int i = 0; i < row.getChildCount(); i++) {
                    android.view.View cell = row.getChildAt(i);
                    if (!(cell instanceof android.view.ViewGroup) || ((android.view.ViewGroup) cell).getChildCount() == 0) continue;
                    cells++;
                    int need = cell.getPaddingTop() + cell.getPaddingBottom();
                    for (int k = 0; k < ((android.view.ViewGroup) cell).getChildCount(); k++) {
                        android.view.View kid = ((android.view.ViewGroup) cell).getChildAt(k);
                        if (kid.getVisibility() != android.view.View.VISIBLE) continue;
                        // what the line needs against the room it was given: a TextView laid out shorter than its
                        // own text is the cut sliver, and its height alone would not show it
                        int ws = android.view.View.MeasureSpec.makeMeasureSpec(Math.max(1, kid.getWidth()), android.view.View.MeasureSpec.EXACTLY);
                        kid.measure(ws, android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED));
                        worst = Math.max(worst, kid.getMeasuredHeight() - kid.getHeight());
                        need += kid.getHeight();
                    }
                    worst = Math.max(worst, need - cell.getHeight());
                }
            }
            System.out.println("FONT " + fs + " rows=" + rows + " cells=" + cells + " overflowPx=" + worst);
            org.junit.Assert.assertTrue("a day cell is shorter than the lines it holds at fontScale " + fs + " (overflow " + worst + " px)", worst <= 2); // a pixel of rounding is not a cut line: anything more is
        }
    }

    /** Every LinearLayout in the tree that holds a week of days, found by shape rather than by id. */
    static java.util.List<android.view.ViewGroup> rowsOf(android.view.View v) {
        java.util.List<android.view.ViewGroup> out = new java.util.ArrayList<>();
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            if (g.getChildCount() == 7) {
                boolean week = true;
                for (int i = 0; i < 7; i++) if (!(g.getChildAt(i) instanceof android.view.ViewGroup)) { week = false; break; }
                if (week) out.add(g);
            }
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(rowsOf(g.getChildAt(i)));
        }
        return out;
    }

    /** The lock over the whole app, in both languages. */
    @Test public void rendersTheAppLock() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = ShotTest.open(loc, 1);
            // the cover over the app while it is locked. The fingerprint sheet itself is the phone's own window
            // and no render of the app can contain it, so what this shows is the gate underneath it
            a.sp.edit().putBoolean(AppLock.ON, true).commit();
            a.lock = new AppLock(a) { @Override boolean canAuthenticate() { return true; } };
            a.lock.show();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            ShotTest.shot(a, "lock-" + lang);
        }
    }

    /** The new Worship module at the foot of Tools, where the reader is reachable from. */
    @Test public void rendersTheToolsTile() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = ShotTest.open(loc, 1);
            ShotTest.seed(a);
            a.tab = 3;
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            a.sv.scrollTo(0, 100000);
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            ShotTest.shot(a, "quran-tools-" + lang);
        }
    }
}
