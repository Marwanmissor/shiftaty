package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The merged default theme: AMOLED and Monet as one look, with a day side and a night side, chosen by the system
 * until the app overrides it. Four pictures on the same fixture as the control languages - the add-hospital sheet and
 * Today, Arabic, default scale - one pair on the light side and one pair on true black.
 *
 * It also measures the night side instead of trusting it: a ground that is really #000000, a card that lifts off it,
 * a hairline that is a line on black, and an accent and an ink that read there. A shadow does none of that on black,
 * so none of it is asked of a shadow.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MergedThemeShotTest {

    static File outDir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    /** The app on his own two hospitals, on the merged theme, on the side asked for. */
    static MainActivity open(int mode) {
        RuntimeEnvironment.setQualifiers("ar-w411dp-h891dp-xxhdpi");
        Sync.OFF = true;
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE).edit().clear()
                // the merged look was folded into the app's own family with the six families and cannot be selected
                // any more, so the night side that has to hold up on true black is AMOLED's own
                .putBoolean("themeSel", true).putBoolean("themeFam6", true).putInt("themeFam", 4).putInt("themeMode", mode)
                .putBoolean("sbg", true).putBoolean("themeIds", true)
                .putString("hids", "0,1")
                .putString("h0", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0635\u064a\u062f\u0646\u0627\u0648\u064a").putString("he0", "")
                .putString("h1", "\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u062c\u0648\u064a \u0627\u0644\u062a\u062e\u0635\u0635\u064a").putString("he1", "")
                .putInt("htu_0", 12).putInt("htu_1", 18)
                .commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        return a;
    }

    static void save(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(2600, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, v.getMeasuredWidth()), Math.max(1, v.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + b.getWidth() + "x" + b.getHeight());
    }

    static void run(int mode, String tag) throws Exception {
        MainActivity a = open(mode);
        ShotTest.seed(a);
        ShotTest.workToday(a);
        a.setTarget(0, TargetCount.parse("17"));
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        save(a.getWindow().getDecorView(), "merge-" + tag + "-today-ar");

        if (a.settings == null) a.openSettings();
        AlertDialog d = a.settings.editHospital(0);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        save(d.getWindow().getDecorView(), "merge-" + tag + "-sheet-ar");
        d.dismiss();
    }

    @Test public void dark() throws Exception { run(Selection.NIGHT, "dark"); }
    @Test public void light() throws Exception { run(Selection.DAY, "light"); }

    /** True black, a card that lifts off it, a hairline that is visible on it, an ink and an accent that read there. */
    @Test public void theNightSideHoldsUpOnTrueBlack() {
        MainActivity a = open(Selection.NIGHT);
        org.junit.Assert.assertTrue("the app is on the true-black night side",
                UiKit.themeAt(UiKit.CUR).amoled && !UiKit.LIGHT);
        int bg = UiKit.skin().bg, card = UiKit.skin().card, line = UiKit.skin().line;
        System.out.println("NIGHT bg=" + Integer.toHexString(bg) + " card=" + Integer.toHexString(card)
                + " line=" + Integer.toHexString(line) + " acc=" + Integer.toHexString(UiKit.skin().acc));
        org.junit.Assert.assertEquals("the ground is true black", 0xFF000000, bg);
        org.junit.Assert.assertTrue("a card lifts off black", UiKit.contrast(card, bg) > 1.02);
        org.junit.Assert.assertTrue("the hairline is a line on black", UiKit.contrast(line, bg) >= 1.6);
        org.junit.Assert.assertTrue("the body ink reads on black", UiKit.contrast(UiKit.skin().txt, bg) >= 12);
        org.junit.Assert.assertTrue("the wallpaper accent reads on black", UiKit.contrast(UiKit.skin().acc, bg) >= 4.5);
        org.junit.Assert.assertTrue("the muted ink reads on black", UiKit.contrast(UiKit.skin().muted, bg) >= 4.5);
    }
}
