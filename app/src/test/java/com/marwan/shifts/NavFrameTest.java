package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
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

/** The bar he looks at on every screen, in both languages, over real content: no card, no glass, no capsule. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NavFrameTest {

    private Bitmap shot(String locale) {
        MainActivity a = ShotTest.open(locale, 0, true);
        ShotTest.seed(a);
        a.tab = 0;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        d.draw(new Canvas(b));
        return b;
    }

    @Test public void theBarInBothLanguages() throws Exception {
        Bitmap ar = shot("ar-rEG");
        Bitmap en = shot("en-rEG");
        int band = ar.getHeight() / 5;
        Bitmap out = Bitmap.createBitmap(ar.getWidth(), band * 2 + 8, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawColor(0xFF000000);
        c.drawBitmap(ar, new android.graphics.Rect(0, ar.getHeight() - band, ar.getWidth(), ar.getHeight()),
                new android.graphics.Rect(0, 0, ar.getWidth(), band), null);
        c.drawBitmap(en, new android.graphics.Rect(0, en.getHeight() - band, en.getWidth(), en.getHeight()),
                new android.graphics.Rect(0, band + 8, en.getWidth(), band * 2 + 8), null);
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "nav-both.png"));
        out.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("NAVFRAME " + out.getWidth() + "x" + out.getHeight());
    }
}
