package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;

/** Frames for the defects: the December grid with today answered on time, and the day sheet with and without a clash. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GridShotTest {

    private static void save(View v, int w, String name) throws Exception {
        // an exact height: the grid is a weighted child, and under AT_MOST it measured to nothing and drew an
        // empty card - a frame that hides the thing it is meant to show is worse than no frame
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, v.getMeasuredWidth()), Math.max(1, v.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        v.draw(c);
        FileOutputStream o = new FileOutputStream(new File(DlgShotsTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    private MainActivity open() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1").putString("h0", "صيدناوي").putInt("htu_0", 12)
                .putString("h1", "الجوي").putInt("htu_1", 12)
                .putInt("travelgap", 45).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void theDecemberGridWithTodayAnswered() throws Exception {
        // the whole screen, rendered by the activity itself: the grid's cells only lay out inside the real page
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "صيدناوي").putInt("htu_0", 12)
                .putString("h1", "الجوي").putInt("htu_1", 12).commit();
        a.hidsC = null;
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.saveShifts(k, l);
        // «في الميعاد», through the same call the day screen's chip makes
        a.qk.clearStatus(a.today(), k, 1, 0);
        System.out.println("DIAGDB " + a.db().exportAll());
        System.out.println("DIAGREAD " + a.shiftsOn(k).size() + " answered=" + ShiftStore.answered(a.shiftsOn(k).isEmpty() ? null : a.shiftsOn(k).get(0)));
        a.tab = 1;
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
        FileOutputStream o = new FileOutputStream(new File(DlgShotsTest.outDir(), "grid-answered-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void theSheetWithTheTravelWarning() throws Exception {
        MainActivity a = open();
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.saveShifts(k, l);
        Calendar tom = (Calendar) today.clone();
        tom.add(Calendar.DAY_OF_MONTH, 1);
        String k2 = a.key(tom);
        List<int[]> l2 = a.shiftsOn(k2);
        a.putShift(k2, l2, 0, 1);
        a.saveShifts(k2, l2);
        a.dayDialog(tom);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.app.AlertDialog d = null;
        for (android.app.Dialog x : org.robolectric.shadows.ShadowDialog.getShownDialogs())
            if (x instanceof android.app.AlertDialog) d = (android.app.AlertDialog) x;
        if (d == null) throw new AssertionError("no sheet");
        save(d.getWindow().getDecorView(), 1080, "sheet-travel-warning-ar");
    }

    @Test public void theSheetWithNoClash() throws Exception {
        MainActivity a = open();
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.saveShifts(k, l);
        a.dayDialog(today);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.app.AlertDialog d = null;
        for (android.app.Dialog x : org.robolectric.shadows.ShadowDialog.getShownDialogs())
            if (x instanceof android.app.AlertDialog) d = (android.app.AlertDialog) x;
        if (d == null) throw new AssertionError("no sheet");
        save(d.getWindow().getDecorView(), 1080, "sheet-no-clash-ar");
    }
}
