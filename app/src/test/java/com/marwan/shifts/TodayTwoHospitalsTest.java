package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Reviewer item 7: a day that carries a shift at each of two hospitals must say so. The line under today's shift
 * names the first one and counts the rest; a day shown as one shift when it holds two is a day he counts wrong
 * against his roster.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodayTwoHospitalsTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", Selection.NIGHT, false);
        a.sp.edit().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الحياة").putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
    }

    static List<int[]> two() {
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{0, 0});
        l.add(new int[]{0, 1});
        return l;
    }

    static String lineOf(View v) {
        StringBuilder b = new StringBuilder();
        collect(v, b);
        return b.toString();
    }

    static void collect(View v, StringBuilder b) {
        if (v instanceof TextView) b.append(((TextView) v).getText()).append("|");
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), b);
        }
    }

    @Test public void aDayAtTwoHospitalsCountsTheSecond() {
        TodayScreen ts = new TodayScreen(a);
        String two = lineOf(ts.dayLine2(Loc.s(R.string.tc_tomorrow), two(), 15));
        assertTrue("the second shift is counted: " + two, two.contains("+" + MainActivity.ar(1)));
        List<int[]> one = new ArrayList<int[]>();
        one.add(new int[]{0, 0});
        String single = lineOf(ts.dayLine2(Loc.s(R.string.tc_tomorrow), one, 15));
        assertFalse("one shift carries no count: " + single, single.contains("+"));
    }

    @Test public void theLineOnTheScreenSaysItToo() throws Exception {
        // tomorrow at both hospitals, on the real screen
        Calendar tm = (Calendar) a.today().clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        String k = a.key(tm);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        List<int[]> l2 = a.shiftsOn(k);
        a.putShift(k, l2, 0, 1);
        a.saveShifts(k, l2);
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View decor = a.getWindow().getDecorView();
        String all = lineOf(decor);
        assertTrue("the screen counts the second shift: " + all, all.contains("+" + MainActivity.ar(1)));
        decor.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(2600, View.MeasureSpec.AT_MOST));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, decor.getMeasuredWidth()), Math.max(1, decor.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "today-two-hospitals.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }
}
