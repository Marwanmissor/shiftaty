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
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The update sheet in its two states, drawn from the real dialog: the release not downloaded («نزّل») and the file
 * already on the phone («سطّب»). Written to -Dshots.dir (default /tmp/shots).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class UpdateSheetFramesTest {

    static File dir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    static void shot(String name) throws Exception {
        android.app.AlertDialog d = null;
        for (android.app.Dialog x : ShadowDialog.getShownDialogs()) if (x instanceof android.app.AlertDialog) d = (android.app.AlertDialog) x;
        if (d == null || !d.isShowing()) throw new AssertionError("no sheet is showing");
        View v = d.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 1200;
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

    @Test public void theSheetOfferingTheDownload() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v9.9.9").commit();
        Dlg.dismissAll();   // a sheet the start of the app left open is not this question's business
        UpdateDialog.maybeShow(a);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        shot("update-sheet-download");
    }

    @Test public void theSheetWithTheFileAlreadyHere() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        File f = Sync.readyFile(a);
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[4096]); }
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v9.9.9")
                .putString(Sync.A_READY_TAG, "v9.9.9").commit();
        Dlg.dismissAll();
        UpdateDialog.maybeShow(a);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        shot("update-sheet-ready");
    }
}
