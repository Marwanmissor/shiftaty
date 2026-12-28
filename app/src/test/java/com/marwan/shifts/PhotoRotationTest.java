package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;

/**
 * A rotation must not close the photo he is looking at.
 *
 * The viewer is a window of the activity, and rotating the phone recreates the activity: the window went with it and
 * he landed back on the roster with the photo gone. The photo now lives in a retained fragment, which puts the same
 * photo, at the same zoom, back up in the new activity.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PhotoRotationTest {

    static void idle(long ms) { Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms)); }

    static MainActivity open(ActivityController<MainActivity> c) throws Exception {
        MainActivity a = c.get();
        String month = Sync.monthKey(a.periodStart());
        File f = RosterPhoto.file(a, 0, month);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) {
            PhotoViewerStatesShotTest.sampleSheet().compress(Bitmap.CompressFormat.JPEG, 92, o);
        }
        PhotoFragment holder = PhotoFragment.of(a);
        PhotoViewer.show(a, 0, month, f);
        // wait on this viewer, not on the last dialog shown: a dialog left over from an earlier test is not this one
        for (int i = 0; i < 120 && holder.live == null; i++) { Thread.sleep(50); idle(0); }
        assertNotNull("the viewer opened", holder.live);
        return a;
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

    /** The photo the viewer is showing now, or null when no viewer is up. */
    static Bitmap showing(Dialog d) {
        if (d == null || !d.isShowing()) return null;
        ImageView iv = photo(d.getWindow().getDecorView());
        if (iv == null || !(iv.getDrawable() instanceof android.graphics.drawable.BitmapDrawable)) return null;
        return ((android.graphics.drawable.BitmapDrawable) iv.getDrawable()).getBitmap();
    }

    @Test public void theViewerComesBackAfterARotationAtTheSameZoom() throws Exception {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = open(c);
        PhotoFragment first = PhotoFragment.of(a);
        Bitmap bm = showing(first.dlg);
        assertNotNull("the first viewer shows the photo", bm);

        // he zooms into the small print, then turns the phone
        PhotoFragment holder = first;
        holder.live.gestures.doubleTap(540, 700);
        idle(400);
        float zoom = holder.live.gestures.zoom();
        assertTrue("he is zoomed in before the rotation: " + zoom, zoom > 1.5f);

        RuntimeEnvironment.setQualifiers("+land");
        c.recreate();
        MainActivity b = c.get();
        idle(50);

        PhotoFragment after = PhotoFragment.of(b);
        Dialog second = after.dlg;
        assertNotNull("the viewer is up again after the rotation", second);
        assertTrue("and it is showing", second.isShowing());
        assertSame("the same photo, not a second decode", bm, showing(second));
        assertSame("the retained fragment is the same one", holder, after);
        assertEquals("and the zoom he was at came back", zoom, after.live.gestures.zoom(), 0.02f);
    }

    @Test public void closingItMeansItDoesNotComeBack() throws Exception {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = open(c);
        PhotoFragment holder = PhotoFragment.of(a);
        Bitmap bm = holder.bm;
        holder.close();
        idle(50);
        assertTrue("closing frees the pixels", bm == null || bm.isRecycled());

        RuntimeEnvironment.setQualifiers("+land");
        c.recreate();
        MainActivity b = c.get();
        idle(50);
        PhotoFragment after = PhotoFragment.of(b);
        assertTrue("a closed viewer stays closed", showing(after.dlg) == null);
        assertTrue("and the fragment holds nothing", after.bm == null);
    }

    /** Lays the viewer out at a size and writes what it draws, the same way the other frames were written. */
    static void frame(View v, int w, int h, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap shot = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(shot));
        File out = new File(DlgShotsTest.outDir(), name);
        try (FileOutputStream os = new FileOutputStream(out)) { shot.compress(Bitmap.CompressFormat.PNG, 100, os); }
        System.out.println("SHOT " + name + " " + shot.getWidth() + "x" + shot.getHeight());
    }

    /**
     * The picture of the claim: the viewer before the rotation and the same viewer after it, laid out in the window
     * the rotation left. A test can say the window came back; only the frame says it looks like the viewer.
     */
    @Test public void aFrameBeforeAndAfterTheRotation() throws Exception {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = open(c);
        PhotoFragment holder = PhotoFragment.of(a);
        holder.live.gestures.doubleTap(540, 700);   // zoomed, so the rotation has something to carry over
        idle(400);
        android.util.DisplayMetrics dm0 = a.getResources().getDisplayMetrics();
        System.out.println("METRICS before " + dm0.widthPixels + "x" + dm0.heightPixels);
        frame(holder.live.root, dm0.widthPixels, dm0.heightPixels, "rotation-1-before-portrait.png");

        RuntimeEnvironment.setQualifiers("+land");
        c.recreate();
        MainActivity b = c.get();
        idle(50);
        PhotoFragment after = PhotoFragment.of(b);
        assertNotNull("the viewer is up in the rotated activity", after.live);
        System.out.println("ZOOM after rotation " + after.live.gestures.zoom());
        android.util.DisplayMetrics dm = b.getResources().getDisplayMetrics();
        System.out.println("METRICS after " + dm.widthPixels + "x" + dm.heightPixels
                + " root=" + after.live.root.getWidth() + "x" + after.live.root.getHeight()
                + " top=" + after.live.top.getWidth() + " photo=" + after.live.photo.getWidth());
        for (android.widget.TextView t : PhotoViewerStatesShotTest.texts(after.live.top))
            System.out.println("BADGE [" + t.getText() + "] alpha=" + t.getAlpha() + " w=" + t.getWidth());
        frame(after.live.root, dm.widthPixels, dm.heightPixels, "rotation-2-after-landscape.png");
    }
}
