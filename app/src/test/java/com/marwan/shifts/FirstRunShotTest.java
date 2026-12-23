package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The first-run flow as he walks it on a clean install: the start page, then the three steps, and the roster step in
 * the state he was unhappy about - an empty month, where the warning and the way past it appear together.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FirstRunShotTest {

    private void shot(MainActivity a, String name) throws Exception {
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080, h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        v.draw(c);
        FileOutputStream o = new FileOutputStream(new File(DlgShotsTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    /** A step on a clean install: nothing typed, nothing seeded, the way the flow really arrives. */
    private MainActivity clean(int step) {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear()
                .putString("lang", "ar").putInt("theme", MainActivity.THEME_LIGHT).putBoolean("themeIds", true)
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, step)
                .commit();
        // the clean-install branch of the migration, which is what a phone that has just installed the app has run:
        // without it the frame shows the upgrade answer (an hour) rather than the one he would really see
        a.migrate();
        if (step > 1) {
            // step one makes this hospital; the later steps read it
            a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور")
                    .putInt("htu_0", 12).putInt("hc_0", MainActivity.PALETTE[0]).apply();
        }
        a.hidsC = null;
        a.setupPage = null;
        a.tab = 0;
        UiKit.RTL = true;
        return a;
    }

    @Test public void theFlow() throws Exception {
        shot(clean(0), "firstrun-1-start-ar");
        shot(clean(1), "firstrun-2-hospital-ar");
        // an empty month: the warning and «تخطي» appear together, and skipping lands on the alerts step
        shot(clean(2), "firstrun-3-roster-empty-ar");
        // and the same step with a month he has painted: the count appears on its own, with no message either way
        MainActivity filled = clean(2);
        java.util.Calendar c = (java.util.Calendar) filled.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            filled.saveShifts(filled.key(c), new java.util.ArrayList<>(
                    java.util.Arrays.asList(new int[]{0, 0, 0, -1})), false);
            c.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        shot(filled, "firstrun-3-roster-filled-ar");
        shot(clean(3), "firstrun-4-alerts-ar");
    }
}
