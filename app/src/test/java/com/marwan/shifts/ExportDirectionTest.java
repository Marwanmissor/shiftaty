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
        ExportLabelTest.write(r, "export-applang-en");
    }
}
