package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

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
 * The new viewer in the states it changes: the two floating bars over the page, the same page with the bars put away
 * after one tap, and the small print after a double tap with the zoom figure showing. Each is written as a picture,
 * because the thing being judged is the picture.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PhotoViewerStatesShotTest {

    private static boolean rasterises() {
        Bitmap probe = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
        new Canvas(probe).drawColor(0xFFFF0000);
        return probe.getPixel(4, 4) != 0;
    }

    /** A sheet that reads like a roster: a title, a table, and the small print a camera would catch. */
    static Bitmap sampleSheet() {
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

    static ImageView photo(View v) {
        if (v instanceof ImageView && ((ImageView) v).getDrawable() != null) return (ImageView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ImageView r = photo(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    static void idle(long ms) {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    /** Lays the window out at a phone's size, so the views have a size before anything is dispatched to them. */
    static void layout(Dialog d) {
        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
    }

    static void tap(View v, long at) {
        long t = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 540, 900, 0);
        MotionEvent up = MotionEvent.obtain(t, t + 20, MotionEvent.ACTION_UP, 540, 900, 0);
        v.dispatchTouchEvent(down);
        v.dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
    }

    /** Measures the dialog's window at a phone's size and writes what it draws. */
    static void frame(Dialog d, String name) throws Exception {
        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap shot = Bitmap.createBitmap(Math.max(1, v.getMeasuredWidth()), Math.max(1, v.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(shot));
        File out = new File(DlgShotsTest.outDir(), name);
        try (FileOutputStream os = new FileOutputStream(out)) { shot.compress(Bitmap.CompressFormat.PNG, 100, os); }
        System.out.println("SHOT " + name + " " + shot.getWidth() + "x" + shot.getHeight());
    }

    /** Opens the viewer over a written roster photo and hands back the dialog. */
    static Dialog open(MainActivity a) throws Exception {
        String month = Sync.monthKey(a.periodStart());
        File f = RosterPhoto.file(a, 0, month);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) {
            sampleSheet().compress(Bitmap.CompressFormat.JPEG, 92, o);
        }
        PhotoViewer.show(a, 0, month, f);
        for (int i = 0; i < 120 && Dlg.lastShown() == null; i++) { Thread.sleep(50); idle(0); }
        Dialog d = Dlg.lastShown();
        assertNotNull("the viewer opened", d);
        return d;
    }

    /** The same view tree the dialog shows, laid out at a phone's size. */
    static PhotoViewer.Viewer build(MainActivity a) throws Exception {
        String month = Sync.monthKey(a.periodStart());
        File f = RosterPhoto.file(a, 0, month);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) {
            sampleSheet().compress(Bitmap.CompressFormat.JPEG, 92, o);
        }
        Bitmap bm = PhotoViewer.decodeForViewer(f, 1080);
        assertNotNull("the photo decodes", bm);
        PhotoViewer.Viewer vw = PhotoViewer.build(a, 0, month, f, bm, () -> { });
        vw.root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.EXACTLY));
        vw.root.layout(0, 0, vw.root.getMeasuredWidth(), vw.root.getMeasuredHeight());
        vw.gestures.fit();
        return vw;
    }

    static java.util.List<android.widget.TextView> texts(View v) {
        java.util.List<android.widget.TextView> out = new java.util.ArrayList<>();
        if (v instanceof android.widget.TextView) out.add((android.widget.TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(texts(g.getChildAt(i)));
        }
        return out;
    }

    static void write(View v, String name) throws Exception {
        // measure and lay out at one size, then draw at that same size: the earlier frames were drawn at the width the
        // view happened to carry while its children had been laid out wider, so the top bar was cut off at 788 of its
        // 1080 and its text fell outside the picture
        int w = 1080, h = 2000;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap shot = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(shot));
        File out = new File(DlgShotsTest.outDir(), name);
        try (FileOutputStream os = new FileOutputStream(out)) { shot.compress(Bitmap.CompressFormat.PNG, 100, os); }
        System.out.println("SHOT " + name + " " + shot.getWidth() + "x" + shot.getHeight());
    }

    @Test public void theViewerWithItsBars() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        org.junit.Assume.assumeTrue("this JVM draws nothing, so there is no frame to judge", rasterises());
        PhotoViewer.Viewer vw = build(a);
        // what the title's own view thinks it is
        for (android.widget.TextView t : texts(vw.top)) {
            System.out.println("TXT [" + t.getText() + "] l=" + t.getLeft() + " t=" + t.getTop() + " r=" + t.getRight()
                    + " b=" + t.getBottom() + " size=" + t.getTextSize() + " lines=" + t.getLineCount()
                    + " layout=" + (t.getLayout() == null ? "null" : "ok") + " alpha=" + t.getAlpha());
            Bitmap solo = Bitmap.createBitmap(Math.max(1, t.getWidth()), Math.max(1, t.getHeight()), Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(solo);
            c.drawColor(0xFF202020);
            t.draw(c);
            int ink = 0;
            for (int y = 0; y < solo.getHeight(); y++) for (int x = 0; x < solo.getWidth(); x++)
                if (solo.getPixel(x, y) != 0xFF202020) ink++;
            System.out.println("    ink pixels when drawn alone: " + ink);
        }
        write(vw.root, "viewer-1-bars.png");
    }

    @Test public void theViewerWithTheBarsPutAway() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        org.junit.Assume.assumeTrue("this JVM draws nothing, so there is no frame to judge", rasterises());
        PhotoViewer.Viewer vw = build(a);
        vw.toggleBars();          // what one tap does
        idle(400);                // the fade is 200ms
        write(vw.root, "viewer-2-bars-hidden.png");
    }

    @Test public void theViewerZoomedIntoTheSmallPrint() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        org.junit.Assume.assumeTrue("this JVM draws nothing, so there is no frame to judge", rasterises());
        PhotoViewer.Viewer vw = build(a);
        vw.gestures.doubleTap(540, 700);   // what a double tap does
        idle(400);                         // the zoom animation runs a quarter of a second
        System.out.println("ZOOM now " + vw.gestures.zoom());
        for (android.widget.TextView t : texts(vw.top)) {
            System.out.println("BADGE [" + t.getText() + "] w=" + t.getWidth() + " a=" + t.getAlpha());
        }
        write(vw.root, "viewer-3-zoomed.png");
    }
}
