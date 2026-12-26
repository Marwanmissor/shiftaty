package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.text.Layout;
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
 * Today at two ladders, everything else the same: the one the app has now, and the PANEL row of the work order.
 * Written to -Dshots.dir (default /tmp/shots). The measurement printed beside each frame is what decides the question:
 * a line the ladder clipped, and how close the last thing on the page comes to the floating bar.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodayLadderFramesTest {

    static File dir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    static void ladder(int display, int title, int body, int small, int micro, int hero) {
        UiKit.T_DISPLAY = display; UiKit.T_TITLE = title; UiKit.T_BODY = body;
        UiKit.T_SMALL = small; UiKit.T_MICRO = micro;
        TodayScreen.F_HERO = hero; TodayScreen.F_TITLE = title; TodayScreen.F_BODY = body; TodayScreen.F_MICRO = micro;
    }

    /** Text the ladder cut off: a layout taller than the box it was given. */
    static int clipped(View v) {
        int n = 0;
        if (v instanceof TextView) {
            Layout l = ((TextView) v).getLayout();
            if (l != null && l.getHeight() > v.getHeight() + 1) n++;
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) n += clipped(((ViewGroup) v).getChildAt(i));
        return n;
    }

    static void shot(MainActivity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        int w = decor.getWidth() > 0 ? decor.getWidth() : 1080;
        int h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        try (FileOutputStream o = new FileOutputStream(new File(dir(), name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
        // what the picture has to be judged by, printed so the numbers travel with the frame
        int content = a.sv != null && a.sv.getChildCount() > 0 ? a.sv.getChildAt(0).getHeight() : -1;
        System.out.println("LADDER " + name + " " + w + "x" + h
                + " clipped=" + clipped(decor)
                + " content=" + content + " viewport=" + (a.sv == null ? -1 : a.sv.getHeight())
                + " barSpace=" + a.barSpace()
                + " needsScroll=" + (a.sv != null && content > a.sv.getHeight()));
    }

    static MainActivity today() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.tab = 0;
        return a;
    }

    @Test public void atTodaysLadder() throws Exception {
        MainActivity a = today();
        ladder(20, 15, 12, 11, 10, 24);
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3));
        shot(a, "today-ladder-20");
    }

    @Test public void atTheWorkOrdersPanelRow() throws Exception {
        MainActivity a = today();
        ladder(25, 17, 14, 12, 10, 25);
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(3));
        shot(a, "today-ladder-25");
    }
}
