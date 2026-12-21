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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** The day sheet with a named warning on it, so the line can be read as it will be on his phone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ClashShotTest {

    @Test public void theDaySheetNamesTheWarning() throws Exception {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        Calendar day = (Calendar) a.periodStart().clone();
        String k = a.key(day);
        a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
        a.saveShifts(k, new ArrayList<int[]>());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 2, 0);   // X at صيدناوي, 08:00 to 08:00 the next morning
        a.saveShifts(k, l);
        List<int[]> l2 = a.shiftsOn(k);
        a.putShift(k, l2, 5, 1);  // A at الجوي, 08:00 to 14:00
        a.saveShifts(k, l2);
        a.render();
        a.dayDialog(day);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        Dialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = d;
        if (dlg == null) throw new AssertionError("the day sheet did not open");
        View v = dlg.getWindow().getDecorView();
        int w = 1080, h = 1400;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        int vh = Math.max(v.getMeasuredHeight(), 200);
        v.layout(0, 0, w, vh);
        Bitmap b = Bitmap.createBitmap(w, vh, Bitmap.Config.ARGB_8888);
        b.eraseColor(0xFFFFFFFF);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "clash-sheet-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT clash-sheet-ar " + w + "x" + vh);
    }
}
