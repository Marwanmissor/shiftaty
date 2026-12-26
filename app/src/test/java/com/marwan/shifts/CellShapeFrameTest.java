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

/** The same month under two looks, so the cells' shape can be looked at rather than argued about. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CellShapeFrameTest {

    private void frame(int theme, String name) throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", theme, true);
        ShotTest.seed(a);
        a.tab = 1;
        a.selMode = false;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        View decor = a.getWindow().getDecorView();
        int w = decor.getWidth() > 0 ? decor.getWidth() : 1080, h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("CELLFRAME " + name + " " + w + "x" + h
                + " small=" + CalendarScreen.cellCorner() + " pill=" + CalendarScreen.cellPill());
    }

    @Test public void ink() throws Exception { frame(UiKit.THEME_INK, "cell-shape-ink"); }
    @Test public void clinical() throws Exception { frame(UiKit.THEME_CLINICAL, "cell-shape-clinical"); }
}
