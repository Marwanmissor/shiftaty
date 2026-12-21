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

/**
 * What the gate looks like when the phone will not open its unlock screen. The line has to be readable, in the
 * language the app is in, and clear of the button above it: a lock that cannot ask is the one screen that must not
 * look broken.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LockNoticeShotTest {

    private static void shot(MainActivity a, String name) throws Exception {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }

    @Test public void theGateSaysItCannotAsk() throws Exception {
        MainActivity a = AppLockApiTest.lockedApp();
        AppLockApiTest.TestLock lock = new AppLockApiTest.TestLock(a, true);
        a.lock = lock;
        lock.show();
        shot(a, "lock-notice-ar");
    }

    @Test public void theGateAsItLooksWhileItWaits() throws Exception {
        MainActivity a = AppLockApiTest.lockedApp();
        AppLockApiTest.TestLock lock = new AppLockApiTest.TestLock(a, false);
        a.lock = lock;
        lock.show();
        shot(a, "lock-gate-ar");
    }
}
