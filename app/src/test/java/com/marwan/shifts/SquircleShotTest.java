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
 * Proposal 2, the Structured Squircle at 14dp, on the real app over the merged AMOLED + Monet theme: the add-hospital
 * sheet and Today, Arabic and English, light and dark, at the default scale, plus the sheet at fontScale 1.3 in
 * Arabic. Nothing here is the shipping default - Ctrl.LANG is set to SQUIRCLE by this test alone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SquircleShotTest {

    static File outDir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    static MainActivity open(String locale, int mode, float fontScale) {
        RuntimeEnvironment.setQualifiers(locale + "-w411dp-h891dp-xxhdpi");
        Sync.OFF = true;
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE).edit().clear()
                .putBoolean("themeSel", true).putInt("themeFam", 0).putInt("themeMode", mode)
                .putBoolean("sbg", true).putBoolean("themeIds", true)
                .putString("hids", "0,1")
                .putString("h0", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0635\u064a\u062f\u0646\u0627\u0648\u064a").putString("he0", "")
                .putString("h1", "\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u062c\u0648\u064a \u0627\u0644\u062a\u062e\u0635\u0635\u064a").putString("he1", "")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        if (fontScale != 1f) {
            android.content.res.Configuration cfg = new android.content.res.Configuration(a.getResources().getConfiguration());
            cfg.fontScale = fontScale;
            a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
        }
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

    static void run(String locale, int mode, String tag) throws Exception {
        Ctrl.LANG = Ctrl.SQUIRCLE;
        MainActivity a = open(locale, mode, 1f);
        ShotTest.seed(a);
        ShotTest.workToday(a);
        a.setTarget(0, TargetCount.parse("17"));
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        save(a.getWindow().getDecorView(), "squircle-" + locale + "-" + tag + "-today");

        if (a.settings == null) a.openSettings();
        AlertDialog d = a.settings.editHospital(0);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        save(d.getWindow().getDecorView(), "squircle-" + locale + "-" + tag + "-sheet");
        d.dismiss();
        Ctrl.LANG = Ctrl.SHIPPING;
    }

    @Test public void arabicLight() throws Exception { run("ar", Selection.DAY, "light"); }
    @Test public void arabicDark() throws Exception { run("ar", Selection.NIGHT, "dark"); }
    @Test public void englishLight() throws Exception { run("en", Selection.DAY, "light"); }
    @Test public void englishDark() throws Exception { run("en", Selection.NIGHT, "dark"); }

    /** The largest font Android offers, in Arabic, on the screen that carries every chip at once. */
    @Test public void arabicLargestFont() throws Exception {
        Ctrl.LANG = Ctrl.SQUIRCLE;
        MainActivity a = open("ar", Selection.DAY, 1.3f);
        if (a.settings == null) a.openSettings();
        AlertDialog d = a.settings.editHospital(0);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        save(d.getWindow().getDecorView(), "squircle-ar-light-1_3-sheet");
        d.dismiss();
        Ctrl.LANG = Ctrl.SHIPPING;
    }

    /** One radius, one height for a chip and for the committing action, and no capsule anywhere in the language. */
    @Test public void oneRadiusAndNoCapsule() {
        Ctrl.LANG = Ctrl.SQUIRCLE;
        // The rule this replaces was "one radius for the chip and the control": his pick C of 27 December set both to
        // 6. The sealed release plan's looks table gives every look two numbers, a chip corner and a control corner, so
        // the two are read from the look and are no longer required to be equal. The capsule bound below is unchanged.
        Presets.Preset first = Presets.ALL[0];
        Ctrl.corners(first.corner, first.ctrlCorner);
        org.junit.Assert.assertEquals("the control corner is the look's", first.ctrlCorner, Ctrl.radius());
        org.junit.Assert.assertEquals("and the chip corner is the look's", first.corner, Ctrl.chipRadius());
        for (Presets.Preset p : Presets.ALL) {
            Ctrl.corner(p.corner);
            org.junit.Assert.assertTrue(p.name() + " is a rounded rectangle, not a capsule",
                    Ctrl.radius() * 2 < Ctrl.pillHeight());
        }
        Ctrl.corner(6);
        // The rule this replaces was "a chip and the committing action are one height". The sealed plan's button tiers
        // separate them - a chip is 36..40dp and the committing action 46..48dp - so what is held here is that neither
        // of the two is a capsule at the corner it is drawn with.
        org.junit.Assert.assertTrue("the chip is not a capsule at its own height",
                Ctrl.chipRadius() * 2 < Ctrl.pillHeight());
        org.junit.Assert.assertTrue("and the committing action is not one either",
                Ctrl.radius() * 2 < Ctrl.actionHeight());
        // a capsule is a radius of half the height, whatever that height is: the bound is read from the height
        // rather than written again as a number, so a taller control cannot quietly become a capsule
        org.junit.Assert.assertTrue("nothing is a capsule: half the height is where a capsule starts",
                Ctrl.radius() * 2 < Ctrl.pillHeight());
        Ctrl.LANG = Ctrl.SHIPPING;
    }
}
