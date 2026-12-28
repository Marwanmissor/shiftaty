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

/** The three sheets batch 3 changed, drawn for the eye: the day sheet, the short sheet, and the repeat sheet. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BatchThreeFramesTest {

    private static void draw(String name) throws Exception {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        Dialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = d;
        if (dlg == null) throw new AssertionError("no sheet for " + name);
        View v = dlg.getWindow().getDecorView();
        int w = 1080, h = 1200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        int vh = Math.max(v.getMeasuredHeight(), 200);
        v.layout(0, 0, w, vh);
        Bitmap b = Bitmap.createBitmap(w, vh, Bitmap.Config.ARGB_8888);
        b.eraseColor(0xFFFFFFFF);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + vh);
    }

    private static MainActivity open() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void theDaySheet() throws Exception {
        MainActivity a = open();
        Calendar d = (Calendar) a.periodStart().clone();
        String k = a.key(d);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.saveShifts(k, l);
        a.qk.toggleStatus(d, k, 1, 0, ShiftStore.ST_LATE);
        a.dayDialog(d);
        draw("b3-day-sheet");
    }

    @Test public void theShortSheetWithTwoTracks() throws Exception {
        MainActivity a = open();
        int t = a.addTrack(0);
        a.sp.edit().putString("tn" + t, "الخاص بيا").putInt("lasthosp", 0).apply();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        a.quickEntry(d);
        draw("b3-quick-two-tracks");
    }

    @Test public void theRepeatSheet() throws Exception {
        MainActivity a = open();
        Calendar d = (Calendar) a.periodStart().clone();
        a.repeatDialog(d, a.key(d), 1, 0);
        draw("b3-repeat-sheet");
    }
}
