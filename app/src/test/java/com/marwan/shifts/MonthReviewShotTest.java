package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;

/** The end-of-month review sheet, drawn. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MonthReviewShotTest {

    @Test public void theReview() throws Exception {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar first = (Calendar) a.periodStart().clone();
        int[] statuses = {0, ShiftStore.ST_DEDUCT, ShiftStore.ST_EARLY};
        for (int i = 0; i < statuses.length; i++) {
            Calendar d = (Calendar) first.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            String k = a.key(d);
            a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, 0);
            for (int j = 0; j < l.size(); j++) {
                int[] x = l.get(j);
                if (x[0] == 0) l.set(j, new int[]{0, 0, statuses[i], -1, 0});
            }
            a.saveShifts(k, l);
        }
        a.monthReview();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        Dialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = d;
        if (dlg == null) throw new AssertionError("no sheet");
        View v = dlg.getWindow().getDecorView();
        int w = 1080, h = 1000;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        int vh = Math.max(v.getMeasuredHeight(), 200);
        v.layout(0, 0, w, vh);
        Bitmap b = Bitmap.createBitmap(w, vh, Bitmap.Config.ARGB_8888);
        b.eraseColor(0xFFFFFFFF);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "month-review-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT month-review-ar " + w + "x" + vh);
    }
}
