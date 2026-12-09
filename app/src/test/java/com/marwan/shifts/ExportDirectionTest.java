package com.marwan.shifts;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import org.junit.Test;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import static org.junit.Assert.*;

/**
 * Which way the exported page runs, when the app's own language setting says English while the phone is Arabic.
 * The language choice lives in the "shifts" prefs ("lang": device / ar / en) and wraps the base context, so this
 * is the app's real English, not English strings pushed under the drawing code by the harness.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportDirectionTest {

    @Test public void englishChosenInTheAppOnAnArabicPhone() throws Exception {
        RuntimeEnvironment.setQualifiers("ar-w411dp-h891dp-xxhdpi");
        Sync.OFF = true;
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .putString("lang", "en")
                .putInt("theme", 1).putBoolean("sbg", true).putBoolean("themeIds", true)
                .commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        ShotTest.seed(a);
        System.out.println("DIR en=" + Loc.en + " rtl=" + Loc.rtl + " UiKit.RTL=" + UiKit.RTL
                + " locale=" + Loc.res.getConfiguration().getLocales().get(0));
        Bitmap r = Bitmap.createBitmap(1080, 1500, Bitmap.Config.ARGB_8888);
        a.drawRoster(new Canvas(r), 1080, 1500);
        // the point of the file: the app's own English has to be in force and the page has to run left to right,
        // and it has to have actually drawn something - this test asserted nothing at all before
        assertTrue("the app's own English is in force", Loc.en);
        assertFalse("and the page runs left to right", UiKit.RTL);
        assertTrue("the exported page has content on it", colours(r) > 3);
        ExportLabelTest.write(r, "export-applang-en");
    }

    /** The other direction, so the two together prove the switch is the language and not the phone. */
    @Test public void arabicChosenInTheAppOnAnArabicPhone() {
        RuntimeEnvironment.setQualifiers("ar-w411dp-h891dp-xxhdpi");
        Sync.OFF = true;
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .putString("lang", "ar")
                .putInt("theme", 1).putBoolean("sbg", true).putBoolean("themeIds", true)
                .commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        ShotTest.seed(a);
        Bitmap r = Bitmap.createBitmap(1080, 1500, Bitmap.Config.ARGB_8888);
        a.drawRoster(new Canvas(r), 1080, 1500);
        assertFalse("Arabic is in force", Loc.en);
        assertTrue("and the page runs right to left", UiKit.RTL);
        assertTrue("the exported page has content on it", colours(r) > 3);
    }

    /** How many distinct colours a sampled grid of the page holds: a blank page has one. */
    static int colours(Bitmap b) {
        java.util.HashSet<Integer> set = new java.util.HashSet<>();
        for (int x = 0; x < b.getWidth(); x += 40)
            for (int y = 0; y < b.getHeight(); y += 40) set.add(b.getPixel(x, y));
        return set.size();
    }
}
