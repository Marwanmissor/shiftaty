package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;

/**
 * One frame per preset, all of them drawn from the same fixture at the same density, so the shapes can be compared
 * side by side. Written to -Dshots.dir (default /tmp/shots).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PresetFramesTest {

    static File dir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    static void shot(MainActivity a, String name) throws Exception {
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        try (FileOutputStream o = new FileOutputStream(new File(dir(), name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
        System.out.println("PRESET " + name + " " + w + "x" + h);
    }

    @Test public void everyPresetOnTodaysScreen() throws Exception {
        for (int i = 0; i < Presets.ALL.length; i++) {
            Presets.Preset p = Presets.ALL[i];
            // the palette is the activity's own family, chosen before it is built: re-theming a tree that already
            // exists leaves the cards on the first skin, which is what made the AMOLED frame read white on white
            MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
            ShotTest.seed(a);
            a.sp.edit().putBoolean("themeSel", true).putInt("themeFam", Selection.familyOf(p.theme))
                    .putInt("themeMode", Selection.DAY).commit();
            MainActivity b = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
            Presets.applyShape(b, p);
            b.tab = 0;
            b.render();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3));
            shot(b, "preset-" + (i + 1) + "-" + p.meter.name().toLowerCase());

        }
    }
}
