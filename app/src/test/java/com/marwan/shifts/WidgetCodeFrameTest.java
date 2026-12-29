package com.marwan.shifts;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * The frames for the widget's text details, for his look. Three rows a launcher would draw at four cells:
 * a working day with its letter, the same day Off with the letter gone, the locked card, and the one-line row at the
 * width it really has against the same row fitted to the smallest cell's 88dp.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetCodeFrameTest {

    static final String HOSP = "مستشفى القوات الجوية";

    static MainActivity open() {
        MainActivity a = HospitalsMatrixTest.open(1, "ar", 0);
        a.sp.edit().putString("h0", HOSP).commit();
        a.hidsC = null;
        return a;
    }

    static void put(MainActivity a, int shift) {
        String today = a.key(a.today());
        List<int[]> l = new ArrayList<int[]>();
        l.add(new int[]{shift, 0, 0, 0});
        a.db().putRaw("d_" + today, ShiftStore.encode(l));
    }

    static void shoot(MainActivity a, RemoteViews rv, int layout, int wDp, int hDp, String name) throws Exception {
        FrameLayout host = new FrameLayout(a);
        View v = rv.apply(a, host);
        host.addView(v, new FrameLayout.LayoutParams(a.dp(wDp), a.dp(hDp)));
        a.setContentView(host);
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(a.dp(wDp), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(hDp), View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, a.dp(wDp), a.dp(hDp));
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(a.dp(wDp), a.dp(hDp),
                android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(b);
        c.drawColor(0xFFE8EBF2);
        decor.draw(c);
        FileOutputStream o = new FileOutputStream(new File(ThemeShotsTest.outDir(), name + ".png"));
        b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    @Test public void theFrames() throws Exception {
        MainActivity a = open();
        put(a, 0);
        shoot(a, ShiftWidget.render(a, ShiftWidget.load(a), R.layout.widget, 250), R.layout.widget, 250, 110,
                "b4-widget-work");
        put(a, 3);
        shoot(a, ShiftWidget.render(a, ShiftWidget.load(a), R.layout.widget, 250), R.layout.widget, 250, 110,
                "b4-widget-off");
        a.sp.edit().putBoolean(AppLock.ON, true).commit();
        shoot(a, ShiftWidget.render(a, ShiftWidget.load(a), R.layout.widget, 250), R.layout.widget, 250, 110,
                "b4-widget-locked");
        a.sp.edit().putBoolean(AppLock.ON, false).commit();
        put(a, 0);
        shoot(a, ShiftWidget.render(a, ShiftWidget.load(a), R.layout.widget, 250), R.layout.widget, 250, 110,
                "b4-widget-line");
        // the same row on a taller cell: the type grows with the widget instead of staying at one size
        shoot(a, ShiftWidget.render(a, ShiftWidget.load(a), R.layout.widget_l), R.layout.widget_l, 320, 250,
                "b4-widget-large");
    }
}
