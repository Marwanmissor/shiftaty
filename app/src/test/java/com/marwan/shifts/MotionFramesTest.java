package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
 * Frames of the motion layer, taken from the real screens: the entrance partway in and settled, a control under the
 * finger, a tab switch on its way, and the download bar at 42 percent. Written to -Dshots.dir (default /tmp/shots).
 *
 * These are stills of an animation caught mid-flight, not a recording: the clock is advanced by hand between the draw
 * and the frame, so each one is a real frame of the real view tree at that moment rather than a posed screenshot.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MotionFramesTest {

    static File dir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    /** Draws the window now, without idling: whatever state the animations are in is the frame. */
    static void frame(MainActivity a, String name) throws Exception {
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
        System.out.println("FRAME " + name + " " + w + "x" + h);
    }

    static void idle(int ms) { Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms)); }

    @Test public void theEntrancePartwayInAndSettled() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.tab = 0;
        a.render();
        // what the animator has actually done by now, so a frame that claims to be mid-flight can be checked
        android.view.View probe = a.sv != null && a.sv.getChildCount() > 0 ? a.sv.getChildAt(0) : null;
        System.out.println("PROBE at0 alpha=" + (probe == null ? "?" : probe.getAlpha()) + " ty=" + (probe == null ? "?" : probe.getTranslationY()));
        idle(140);
        System.out.println("PROBE at140 alpha=" + (probe == null ? "?" : probe.getAlpha()) + " ty=" + (probe == null ? "?" : probe.getTranslationY()));
        frame(a, "motion-1-today-entrance-140ms");
        idle(3000);
        frame(a, "motion-2-today-settled");
    }

    @Test public void aControlUnderTheFinger() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.tab = 0;
        a.render();
        idle(3000);
        View target = clickable(a.getWindow().getDecorView());
        if (target == null) throw new AssertionError("no control on the screen to press");
        MotionFx.press(target);
        long now = android.os.SystemClock.uptimeMillis();
        target.dispatchTouchEvent(MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 10f, 10f, 0));
        idle(90);
        frame(a, "motion-3-press-90ms");
        target.dispatchTouchEvent(MotionEvent.obtain(now, now + 120, MotionEvent.ACTION_UP, 10f, 10f, 0));
        idle(600);
        frame(a, "motion-4-press-released");
    }

    @Test public void aTabSwitchOnItsWay() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.tab = 0;
        a.render();
        idle(3000);
        a.goTab(1);
        idle(150);
        frame(a, "motion-5-tab-switch-150ms");
        idle(3000);
        frame(a, "motion-6-calendar-settled");
    }

    @Test public void theDownloadBarFilling() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v99.0.0")
                .putLong(Sync.A_AT, System.currentTimeMillis()).commit();
        a.openSettings();
        idle(2000);
        a.updDownloading = true;
        Sync.UPD_PCT = 42;
        a.render();
        // the card is at the bottom of the board: the same call the announced notification makes, so the frame shows
        // what he sees when he taps that note
        a.showUpdateCard();
        idle(400);
        frame(a, "motion-7-download-bar-42");
        a.updDownloading = false;
        Sync.UPD_PCT = -1;
    }

    static View clickable(View v) {
        if (v instanceof TextView && v.isClickable() && v.getVisibility() == View.VISIBLE) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View x = clickable(g.getChildAt(i));
                if (x != null) return x;
            }
        }
        return null;
    }
}
