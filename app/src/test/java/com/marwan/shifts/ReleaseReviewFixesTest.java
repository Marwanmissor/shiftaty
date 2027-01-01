package com.marwan.shifts;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.view.View;
import android.widget.ImageView;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** One test for each fault the release review fixed outside the alarm. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReleaseReviewFixesTest {
    private static SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    @Test public void aFreshInstallKeepsTheEveningReminderOn() {
        sp().edit().clear().commit();
        Robolectric.buildActivity(MainActivity.class).setup();
        assertTrue("on is what the install writes, and nothing may turn it off after", sp().getBoolean("remind", false));
    }

    @Test public void theSwipeFollowsTheReadingDirection() {
        assertEquals("Arabic: a pull to the right brings what comes next", 1, MainActivity.swipeStep(200, true));
        assertEquals(-1, MainActivity.swipeStep(-200, true));
        assertEquals("English: a pull to the left does", 1, MainActivity.swipeStep(-200, false));
        assertEquals(-1, MainActivity.swipeStep(200, false));
    }

    @Test public void aBatchAndASingleEditDoNotWaitForEachOther() throws Exception {
        final RosterDb db = RosterDb.get(RuntimeEnvironment.getApplication());
        final CountDownLatch done = new CountDownLatch(2), open = new CountDownLatch(1);
        Thread batch = new Thread(() -> {
            db.begin();
            open.countDown();
            try { Thread.sleep(200); } catch (InterruptedException ignored) {}
            db.putDay("d", "2027-01-02", ShiftStore.encode(Arrays.asList(new int[]{0, 0, 0, -1})));
            db.end(true);
            done.countDown();
        });
        Thread single = new Thread(() -> {
            try { open.await(); } catch (InterruptedException ignored) {}
            db.editDay("d", "2027-01-03", raw -> ShiftStore.encode(Arrays.asList(new int[]{1, 0, 0, -1})));
            done.countDown();
        });
        batch.setDaemon(true); single.setDaemon(true);
        batch.start(); single.start();
        assertTrue("both finished", done.await(8, TimeUnit.SECONDS));
        assertTrue(db.getDay("d", "2027-01-02").length() > 0);
        assertTrue(db.getDay("d", "2027-01-03").length() > 0);
    }

    @Test public void aThrownPageKeepsGoingTheWayItWasThrown() {
        android.app.Activity c = Robolectric.buildActivity(android.app.Activity.class).setup().get();
        ImageView v = new ImageView(c);
        c.setContentView(v, new android.view.ViewGroup.LayoutParams(400, 400));   // attached, so its frames run
        v.setScaleType(ImageView.ScaleType.MATRIX);
        v.layout(0, 0, 400, 400);
        Bitmap bm = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888);
        v.setImageBitmap(bm);
        PhotoGestures g = new PhotoGestures(v, bm, new PhotoGestures.Host() {
            @Override public void onTap() {}
            @Override public void onSwipe(float dy) {}
            @Override public void onDismiss() {}
            @Override public void onZoom(float z) {}
        });
        g.fit();
        g.doubleTap(200, 200);
        org.robolectric.shadows.ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS);
        float before = x(v);
        g.fling(3000, 0);
        org.robolectric.shadows.ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS);
        assertTrue("thrown to the right, it moves to the right: " + before + " then " + x(v), x(v) > before);
    }

    private static float x(ImageView v) {
        float[] f = new float[9];
        v.getImageMatrix().getValues(f);
        return f[Matrix.MTRANS_X];
    }
}
