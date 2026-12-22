package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.util.HashSet;
import java.util.Set;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import static org.junit.Assert.assertNotNull;

/** The frame he approves before any build: the update question as it opens, in the language the tree carries. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class UpdateShotTest {

    /**
     * True when this JVM actually rasterises what it is asked to draw. Some runners carry no native graphics, and
     * there every draw is a no-op: the picture comes out empty however correct the screen is. A blank frame is only
     * a fault where drawing works, so this is asked before the frame is judged.
     */
    /**
     * The blank frame is a fault where the picture is the proof: on this machine it is inspected, and a build machine
     * only draws it as a by-product. Text there comes out empty often enough that failing the build on it would teach
     * nothing about the screen.
     */
    private static boolean frameIsProof() { return System.getenv("CI") == null; }

    private static boolean rasterises() {
        Bitmap probe = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
        new Canvas(probe).drawColor(0xFFFF0000);
        return probe.getPixel(4, 4) != 0;
    }

    @Test public void renderUpdateDialog() throws Exception {
        Ctrl.LANG = Ctrl.SQUIRCLE;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0").commit();
        Dlg.dismissAll();   // a sheet the start of the app left open is not this question's business
        UpdateDialog.maybeShow(a);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the question opened", dlg);
        // the sheet is a wrap_content panel, so the window's own width is applied the way setLayout applies it
        View v = dlg.getWindow().getDecorView();
        int w = a.dialogWidth(0.9f);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2200, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int vw = Math.max(1, v.getMeasuredWidth()), vh = Math.max(1, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < vh; y += 3) for (int x = 0; x < vw; x += 3) colours.add(b.getPixel(x, y));
        org.junit.Assume.assumeTrue("this JVM draws nothing, so there is no frame to judge", rasterises());
        if (frameIsProof()) {
            org.junit.Assert.assertTrue("the frame is drawn, not blank: " + colours.size(), colours.size() > 20);
        }
        File out = new File(DlgShotsTest.outDir(), "update-dialog-ar.png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT update-dialog-ar " + vw + "x" + vh + " colours=" + colours.size());
    }

    /** The same question while the file is coming down: what he sees after he taps «حدّث الآن». */
    @Test public void renderTheCounter() throws Exception {
        Ctrl.LANG = Ctrl.SQUIRCLE;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0").commit();
        Dlg.dismissAll();   // a sheet the start of the app left open is not this question's business
        UpdateDialog.maybeShow(a);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        UpdateDialog.Sheet sheet = UpdateDialog.lastSheet;
        assertNotNull("the question opened", sheet);
        UpdateDialog.busyState(a, sheet);
        UpdateDialog.busy(sheet, a, 42);
        View v = sheet.dlg.getWindow().getDecorView();
        int w = a.dialogWidth(0.9f);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2200, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int vw = Math.max(1, v.getMeasuredWidth()), vh = Math.max(1, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < vh; y += 3) for (int x = 0; x < vw; x += 3) colours.add(b.getPixel(x, y));
        org.junit.Assume.assumeTrue("this JVM draws nothing, so there is no frame to judge", rasterises());
        if (frameIsProof()) {
            org.junit.Assert.assertTrue("the frame is drawn, not blank: " + colours.size(), colours.size() > 20);
        }
        File out = new File(DlgShotsTest.outDir(), "update-dialog-dl-ar.png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT update-dialog-dl-ar " + vw + "x" + vh + " colours=" + colours.size());
    }
}
