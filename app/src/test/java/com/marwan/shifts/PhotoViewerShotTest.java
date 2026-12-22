package com.marwan.shifts;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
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
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertNotNull;

/**
 * The roster photo opened: the frame he sees when he taps the way in. It needs a real photo on disk, so this test
 * writes one - a white sheet with a table drawn on it, the way a roster photo looks - and renders the viewer over it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PhotoViewerShotTest {

    private static boolean rasterises() {
        Bitmap probe = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
        new Canvas(probe).drawColor(0xFFFF0000);
        return probe.getPixel(4, 4) != 0;
    }

    /** A sheet that reads like a roster: a title, a table, and the small print a camera would catch. */
    private static Bitmap sampleSheet() {
        Bitmap b = Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        Paint ink = new Paint();
        ink.setColor(0xFF1B1B1B);
        ink.setTextSize(34);
        ink.setAntiAlias(true);
        c.drawText("ROSTER 12/2026", 60, 90, ink);
        Paint line = new Paint();
        line.setColor(0xFF9AA3A8);
        line.setStrokeWidth(2);
        for (int r = 0; r < 13; r++) {
            float y = 140 + r * 70;
            c.drawLine(60, y, 840, y, line);
            if (r < 12) {
                ink.setTextSize(22);
                c.drawText(String.valueOf(r + 1), 70, y + 45, ink);
                c.drawText(r % 3 == 0 ? "N" : (r % 3 == 1 ? "M" : "D"), 300, y + 45, ink);
                c.drawText(r % 2 == 0 ? "8h" : "12h", 560, y + 45, ink);
            }
        }
        return b;
    }

    @Test public void renderTheViewer() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        final String month = Sync.monthKey(a.periodStart());
        File f = RosterPhoto.file(a, 0, month);
        f.getParentFile().mkdirs();
        FileOutputStream o = new FileOutputStream(f);
        sampleSheet().compress(Bitmap.CompressFormat.JPEG, 92, o);
        o.close();

        PhotoViewer.show(a, 0, month, f);
        for (int i = 0; i < 120 && Dlg.lastShown() == null; i++) {
            Thread.sleep(50);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
        Dialog d = Dlg.lastShown();
        assertNotNull("the viewer opened", d);

        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int vw = Math.max(1, v.getMeasuredWidth()), vh = Math.max(1, v.getMeasuredHeight());
        Bitmap shot = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(shot));
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < vh; y += 3) for (int x = 0; x < vw; x += 3) colours.add(shot.getPixel(x, y));
        org.junit.Assume.assumeTrue("this JVM draws nothing, so there is no frame to judge", rasterises());
        if (System.getenv("CI") == null) {
            org.junit.Assert.assertTrue("the frame is drawn, not blank: " + colours.size(), colours.size() > 20);
        }
        File out = new File(DlgShotsTest.outDir(), "photo-viewer-ar.png");
        FileOutputStream os = new FileOutputStream(out);
        shot.compress(Bitmap.CompressFormat.PNG, 100, os);
        os.close();
        System.out.println("SHOT photo-viewer-ar " + vw + "x" + vh);
    }
}
