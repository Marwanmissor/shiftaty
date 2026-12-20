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

/**
 * The pictures for the contrast change: the same screens in a dark theme (0), a light theme (1) and AMOLED (5),
 * in Arabic and English. Rendered here rather than by ShotTest because the full render suite cannot run on this
 * machine, and these are what he looks at to say whether the app still looks like his app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ThemeShotsTest {

    static File outDir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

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
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    static MainActivity open(int theme, String lang, int tab) {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().putInt("theme", theme).putString("lang", lang).putInt("tab", tab).apply();
        UiKit.applyTheme(a, theme);
        MainActivity b = Robolectric.buildActivity(MainActivity.class).setup().get();
        b.tab = tab;
        ShotTest.seed(b);
        return b;
    }

    @Test public void darkArabic() throws Exception { shot(open(0, "ar", 0), "contrast-dark-ar-today"); }
    @Test public void darkEnglish() throws Exception { shot(open(0, "en", 0), "contrast-dark-en-today"); }
    @Test public void lightArabic() throws Exception { shot(open(1, "ar", 0), "contrast-light-ar-today"); }
    @Test public void lightEnglish() throws Exception { shot(open(1, "en", 0), "contrast-light-en-today"); }
    @Test public void amoledArabic() throws Exception { shot(open(5, "ar", 0), "contrast-amoled-ar-today"); }
    @Test public void lightArabicInsights() throws Exception { shot(open(1, "ar", 2), "contrast-light-ar-insights"); }
    @Test public void lightEnglishInsights() throws Exception { shot(open(1, "en", 2), "contrast-light-en-insights"); }
    @Test public void darkArabicInsights() throws Exception { shot(open(0, "ar", 2), "contrast-dark-ar-insights"); }
    @Test public void lightArabicRoster() throws Exception { shot(open(1, "ar", 1), "contrast-light-ar-roster"); }
    @Test public void darkEnglishRoster() throws Exception { shot(open(0, "en", 1), "contrast-dark-en-roster"); }
}
