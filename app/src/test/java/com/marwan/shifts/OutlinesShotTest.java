package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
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
 * The screens that used to draw their own hairlines, after the change: settings, the export sheet and the day sheet,
 * on the dark direction where a ring the theme never asked for was loudest (the beta4 work order, item 10).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class OutlinesShotTest {

    private static MainActivity open() {
        MainActivity a = PerHospitalShotTest.seeded("ar");
        UiKit.applyTheme(a, MainActivity.THEME_DARK);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        if (a.tabBar != null) a.tabBar.refresh();
        return a;
    }

    private static void save(View v, int w, int h, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        int vh = Math.max(v.getMeasuredHeight(), 200);
        v.layout(0, 0, w, vh);
        Bitmap b = Bitmap.createBitmap(w, vh, Bitmap.Config.ARGB_8888);
        b.eraseColor(UiKit.skin().bg);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    private static View lastDialog() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        Dialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = d;
        if (dlg == null) throw new AssertionError("the sheet did not open");
        return dlg.getWindow().getDecorView();
    }

    @Test public void settingsBoard() throws Exception {
        MainActivity a = open();
        a.openSettings();
        a.render();
        save(a.getWindow().getDecorView(), 1080, 2400, "outlines-settings-ar");
    }

    @Test public void exportSheet() throws Exception {
        MainActivity a = open();
        a.render();
        a.exportDialog();
        save(lastDialog(), 1080, 2000, "outlines-export-ar");
    }

    @Test public void daySheet() throws Exception {
        MainActivity a = open();
        a.render();
        a.dayDialog(a.periodStart());
        save(lastDialog(), 1080, 1600, "outlines-daysheet-ar");
    }
}
