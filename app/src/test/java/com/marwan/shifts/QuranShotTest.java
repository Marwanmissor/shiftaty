package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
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

    /** The lock over the whole app, in both languages. */
    @Test public void rendersTheAppLock() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = ShotTest.open(loc, 1);
            a.sp.edit().putString(AppLock.PIN, AppLock.store("4821", AppLock.newSalt(), 50000))
                    .putInt(AppLock.LEN, 4).putBoolean(AppLock.ON, true).commit();
            a.lock = new AppLock(a);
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
