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
 * One look in one picture: Today above, the settings board below, so the bar, the cards, the chips, the rows and the
 * separators can be compared in a glance instead of argued about one surface at a time.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LookFramesTest {

    private Bitmap shot(View v, int w, int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    private void frame(int theme, String name) throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", theme, true);
        ShotTest.seed(a);
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        View decor = a.getWindow().getDecorView();
        int w = decor.getWidth() > 0 ? decor.getWidth() : 1080, h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
        Bitmap today = shot(decor, w, h);
        a.openSettings();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        View decor2 = a.getWindow().getDecorView();
        Bitmap board = shot(decor2, w, h);
        Bitmap both = Bitmap.createBitmap(w, h * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(both);
        c.drawBitmap(today, 0, 0, null);
        c.drawBitmap(board, 0, h, null);
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        both.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("LOOKFRAME " + name + " " + w + "x" + (h * 2) + " radius=" + UiKit.themeAt(theme).m.radius
                + " pill=" + UiKit.themeAt(theme).m.radiusPill + " rules=" + UiKit.themeAt(theme).m.rules
                + " bar=" + Glass.barCorner());
    }

    @Test public void sharp() throws Exception { frame(UiKit.THEME_INK, "look-sharp-ink"); }
    @Test public void soft() throws Exception { frame(UiKit.THEME_CLINICAL, "look-soft-clinical"); }
}
