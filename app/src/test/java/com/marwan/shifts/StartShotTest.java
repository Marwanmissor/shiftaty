package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The start page a fresh install opens on, in both languages, drawn through the real render path: no hospital, no
 * seeded data, nothing mocked. Pictures only, for him to judge.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StartShotTest {

    @Test public void startPage() throws Exception {
        for (String lang : new String[]{"en", "ar"}) {
            MainActivity a = PerHospitalShotTest.seeded(lang);
            a.sp.edit().putString("hids", "").remove("h0").remove("h1").commit();
            a.hidsC = null;
            a.tab = 0;
            EmptyStateShotTest.shot(a, "start-" + lang);
        }
    }

    /** The first-hospital step the start page opens: the name, the unit and the work type in one sheet. */
    @Test public void firstHospitalStep() throws Exception {
        for (String lang : new String[]{"en", "ar"}) {
            MainActivity a = PerHospitalShotTest.seeded(lang);
            a.sp.edit().putString("hids", "").remove("h0").remove("h1").commit();
            a.hidsC = null;
            a.tab = 0;
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            android.app.AlertDialog d = a.addHospital();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            // the sheet is its own window, so it is drawn on its own rather than over the page behind it
            android.view.View v = d.getWindow().getDecorView();
            int w = 1080, h = 2200;
            v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.AT_MOST));
            v.layout(0, 0, w, v.getMeasuredHeight());
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, Math.max(1, v.getMeasuredHeight()),
                    android.graphics.Bitmap.Config.ARGB_8888);
            b.eraseColor(UiKit.skin().bg);
            v.draw(new android.graphics.Canvas(b));
            java.io.File dir = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
            dir.mkdirs();
            java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(dir, "start-step-" + lang + ".png"));
            b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
            o.close();
        }
    }
}
